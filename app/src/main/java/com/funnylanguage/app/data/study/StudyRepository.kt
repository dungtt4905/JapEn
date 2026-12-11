package com.funnylanguage.app.data.study

import com.funnylanguage.app.domain.StudyPart
import com.funnylanguage.app.domain.ActivityKind
import com.funnylanguage.app.data.content.GrammarGuideRepository
import com.funnylanguage.app.data.db.ActivityLogEntity
import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.db.Example
import com.funnylanguage.app.data.db.IssueReportEntity
import com.funnylanguage.app.data.db.ItemStatus
import com.funnylanguage.app.data.db.MeaningOverrideEntity
import com.funnylanguage.app.data.progress.ProgressRepository
import com.funnylanguage.app.data.settings.SettingsRepository
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.Challenge
import com.funnylanguage.app.domain.ContentType
import com.funnylanguage.app.domain.DailyQuota
import com.funnylanguage.app.domain.Furigana
import com.funnylanguage.app.domain.JlptLevel
import com.funnylanguage.app.domain.QuotaRules
import com.funnylanguage.app.domain.SrsRules
import com.funnylanguage.app.domain.WeakCandidate
import com.funnylanguage.app.domain.Word
import com.funnylanguage.app.domain.WordExample
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.first

data class SessionPlan(val newIds: List<String>, val reviewIds: List<String>) {
    val isEmpty: Boolean get() = newIds.isEmpty() && reviewIds.isEmpty()
}

data class WrongWord(val word: Word, val wrongCount: Int)

data class ReportedItem(val itemId: String, val title: String, val note: String, val reportedAt: Long)

data class AreaOverview(
    val quota: DailyQuota,
    val total: Int,
    val learning: Int,
    val mastered: Int,
    val known: Int,
    val notStarted: Int,
    val dueNow: Int,
    val newToday: Int,
    val doneToday: Boolean,
    /** Số mục đến hạn của từng ngày, từ ngày mai đến 7 ngày tới. */
    val upcoming: List<Pair<LocalDate, Int>>,
    val frequentWrong: List<WrongWord>,
    val reported: List<ReportedItem>,
    val finishDate: LocalDate?,
    /** Cấp độ đang học của khu Nhật; null với khu Anh. */
    val level: JlptLevel? = null,
    /** Nhãn cấp để hiện trên màn hình: "N2", "HSK 1"... Null với khu không chia cấp. */
    val levelLabel: String? = null,
    /** Từ chưa học còn khóa vì chưa đọc bài của từ (chỉ khu BJT). */
    val locked: Int = 0,
)

class StudyRepository(
    private val db: AppDatabase,
    private val progress: ProgressRepository,
    private val settings: SettingsRepository,
    private val clock: Clock,
    /** Sổ tay: từ mới khu BJT chỉ mở khi đã đọc bài của từ. Null thì không khóa từ nào. */
    private val guides: GrammarGuideRepository? = null,
) {
    private val content = db.contentDao()
    private val dao = db.progressDao()

    private fun type(area: Area) = when (area) {
        Area.JA -> ContentType.JA_WORD
        Area.BJT -> ContentType.BJT_WORD
        Area.LOGI -> ContentType.LOGI_WORD
        Area.ZH -> ContentType.ZH_WORD
        Area.EN, Area.CUSTOM -> ContentType.EN_WORD
    }
    private fun vocabKind(area: Area) = when (area) {
        Area.JA -> ActivityKind.JA_VOCAB
        Area.BJT -> ActivityKind.BJT_VOCAB
        Area.LOGI -> ActivityKind.LOGI_VOCAB
        Area.ZH -> ActivityKind.ZH_VOCAB
        Area.EN, Area.CUSTOM -> ActivityKind.EN_VOCAB
    }
    private fun today() = LocalDate.now(clock)

    /** Các từ đang có trong nội dung, theo thứ tự học, đã áp nghĩa người dùng sửa. */
    suspend fun words(area: Area): List<Word> {
        val overrides = dao.overrides(type(area).prefix).associateBy { it.itemId }
        // Từ tiếng Trung nằm ở bảng ja_word: cột kana chứa pinyin.
        val words = if (area.ruby) {
            val rows = when (area) {
                Area.BJT -> content.bjtWords()
                Area.ZH -> content.zhWords()
                else -> content.jaWords()
            }
            rows.map {
                Word(
                    it.id, it.word, it.kana, it.pos, it.hanViet, it.meaningVi, it.meaningEn,
                    it.examples.map(::example), it.collocations, it.synonyms,
                    level = it.level.takeIf { area == Area.JA || area == Area.ZH },
                )
            }
        } else {
            (if (area == Area.LOGI) content.logiWords() else content.enWords()).map {
                Word(
                    it.id, it.word, null, it.pos, null, it.meaningVi, it.meaningEn,
                    it.examples.map(::example), it.collocations, it.synonyms, it.wordFamily, phonetic = it.ipa,
                )
            }
        }
        return words.map { word ->
            val override = overrides[word.id] ?: return@map word
            word.copy(
                meaningVi = override.meaningVi ?: word.meaningVi,
                meaningEn = override.meaningEn ?: word.meaningEn,
            )
        }
    }

    private fun example(e: Example) = WordExample(e.text, e.translation, e.target)

    /** Cấp độ đang học của khu; null với khu Anh. */
    private suspend fun level(area: Area): JlptLevel? = when (area) {
        Area.JA -> settings.settings.first().studyLevel
        Area.ZH -> settings.settings.first().studyHskLevel.stored
        else -> null
    }

    private suspend fun levelLabel(area: Area): String? = when (area) {
        Area.JA -> settings.settings.first().studyLevel.name
        Area.ZH -> settings.settings.first().studyHskLevel.label
        else -> null
    }

    /** Các từ thuộc cấp đang học (khu Anh: mọi từ). Từ mới và số liệu tiến độ tính trên danh sách này. */
    private suspend fun studying(area: Area, words: List<Word>): List<Word> {
        val level = level(area) ?: return words
        return words.filter { it.level == level }
    }

    private suspend fun quota(area: Area): DailyQuota {
        val chosen = settings.settings.first().area(area)
        return QuotaRules.quota(area, chosen.level, chosen.custom)
    }

    /**
     * Flashcard khu BJT đi theo sổ tay: chỉ lấy từ của bài đã đọc, bài đọc gần nhất đứng trước.
     * Khu khác trả nguyên danh sách.
     */
    private suspend fun opened(area: Area, words: List<Word>): List<Word> {
        // Tắt đọc bài thì từ không còn khóa theo sổ tay.
        if (area != Area.BJT || !settings.settings.first().parts.has(area, StudyPart.LESSON)) return words
        val guide = guides?.guide(area) ?: return words
        val readOn = settings.guideRead(area).first()
        val byId = words.associateBy { it.id }
        // Sắp xếp ổn định: các bài đọc cùng ngày giữ thứ tự sổ tay.
        return guide.order.filter { it in readOn }
            .sortedByDescending { readOn.getValue(it) }
            .flatMap { guide.lesson(it)?.words.orEmpty() }
            .mapNotNull(byId::get)
    }

    private suspend fun unstarted(area: Area, words: List<Word>): List<Word> {
        val started = dao.allProgress(type(area)).mapTo(HashSet()) { it.itemId }
        return opened(area, studying(area, words)).filter { it.id !in started }
    }

    /** [extra] là "Học thêm": lấy thêm một lượt từ mới đúng bằng chỉ tiêu. */
    suspend fun plan(area: Area, extra: Boolean): SessionPlan {
        val quota = quota(area)
        val newCount = if (extra) quota.newWords
        else QuotaRules.remainingNew(quota.newWords, progress.introducedToday(type(area)))
        return SessionPlan(
            newIds = unstarted(area, words(area)).take(newCount).map { it.id },
            reviewIds = progress.dueReviews(type(area), quota.reviewLimit).map { it.id },
        )
    }

    /** Từ thế chỗ khi người dùng bấm "Biết rồi"; bỏ qua các từ đã nằm trong phiên. */
    suspend fun replacement(area: Area, inSession: Collection<String>): String? =
        unstarted(area, words(area)).firstOrNull { it.id !in inSession }?.id

    /** Ghi nhận đã học xong phiên từ vựng của ngày. Gọi nhiều lần chỉ ghi một lần mỗi ngày. */
    suspend fun completeVocabSession(area: Area) {
        val day = today().toEpochDay()
        val kind = vocabKind(area)
        dao.logActivity(
            ActivityLogEntity(
                sessionKey = "${kind.name}:$day",
                kind = kind,
                area = area,
                day = day,
                completedAt = clock.millis(),
                minutes = 0,
            )
        )
    }

    suspend fun vocabDoneToday(area: Area): Boolean =
        dao.activityCount(vocabKind(area), today().toEpochDay()) > 0

    suspend fun answeredToday(area: Area): Boolean = dao.answersOn(type(area), today().toEpochDay()) > 0

    /** Từ đã gặp, làm đáp án nhiễu được: 0 là học hoặc ôn trong 7 ngày qua, 1 là lâu hơn. */
    suspend fun familiarity(area: Area): Map<String, Int> {
        val since = today().toEpochDay() - 7
        return dao.allProgress(type(area)).associate { it.itemId to if (it.lastAnsweredDay >= since) 0 else 1 }
    }

    suspend fun challengeWords(area: Area): List<String> {
        val active = words(area).mapTo(HashSet()) { it.id }
        return Challenge.pick(
            dao.allProgress(type(area))
                .filter { it.status == ItemStatus.LEARNING && it.itemId in active }
                .map { WeakCandidate(it.itemId, it.wrongCount, it.level) }
        )
    }

    suspend fun overview(area: Area): AreaOverview {
        val today = today()
        val words = words(area)
        val byId = words.associateBy { it.id }
        // Lịch ôn và từ hay sai gồm mọi cấp; tiến độ chỉ tính cấp đang học.
        val allRows = dao.allProgress(type(area)).filter { it.itemId in byId }
        val allLearning = allRows.filter { it.status == ItemStatus.LEARNING }
        val current = studying(area, words)
        val currentIds = current.mapTo(HashSet()) { it.id }
        val rows = allRows.filter { it.itemId in currentIds }
        val learningRows = rows.filter { it.status == ItemStatus.LEARNING }
        val mastered = learningRows.count { SrsRules.isMastered(it.level) }
        val quota = quota(area)
        val notStarted = current.size - rows.size
        val introduced = progress.introducedToday(type(area))
        val available = unstarted(area, words).size
        return AreaOverview(
            quota = quota,
            total = current.size,
            learning = learningRows.size - mastered,
            mastered = mastered,
            known = rows.size - learningRows.size,
            notStarted = notStarted,
            dueNow = allLearning.count { it.dueDay <= today.toEpochDay() },
            newToday = minOf(QuotaRules.remainingNew(quota.newWords, introduced), available),
            locked = notStarted - available,
            doneToday = vocabDoneToday(area),
            upcoming = (1L..7L).map { offset ->
                val date = today.plusDays(offset)
                date to allLearning.count { it.dueDay == date.toEpochDay() }
            },
            frequentWrong = allLearning.filter { it.wrongCount >= FREQUENT_WRONG }
                .sortedByDescending { it.wrongCount }
                .take(20)
                .map { WrongWord(byId.getValue(it.itemId), it.wrongCount) },
            reported = reportedItems(area, byId),
            finishDate = QuotaRules.finishDate(notStarted, quota.newWords, introduced, today),
            level = level(area),
            levelLabel = levelLabel(area),
        )
    }

    /** Mục đánh dấu sao của khu tiếng Nhật hoặc tiếng Anh, mới đánh dấu nhất trước. */
    suspend fun starred(area: Area): List<StarredItem> {
        val marks = dao.marks(area)
        if (marks.isEmpty()) return emptyList()
        val titles = HashMap<String, String>()
        words(area).forEach { titles[it.id] = "${it.headword} — ${it.meaningVi}" }
        when (area) {
            Area.JA -> {
                content.patterns().forEach {
                    titles[it.id] = "${Furigana.plain(it.pattern)} — ${Furigana.plain(it.meaningVi)}"
                }
                content.kanji().forEach { titles[it.id] = "${it.kanji} — ${it.hanViet} · ${it.meaning}" }
            }
            Area.BJT -> (content.bjtQuestions() + content.bjtReviewQuestions()).forEach { titles[it.id] = Furigana.plain(it.prompt) }
            Area.LOGI -> (content.logiQuestions() + content.logiReviewQuestions()).forEach { titles[it.id] = it.prompt }
            Area.ZH -> (content.zhQuestions() + content.zhReviewQuestions()).forEach { titles[it.id] = Furigana.plain(it.prompt) }
            Area.EN, Area.CUSTOM -> content.toeicQuestions().forEach { titles[it.id] = it.prompt }
        }
        return starredItems(marks, titles, dao)
    }

    private suspend fun reportedItems(area: Area, words: Map<String, Word>): List<ReportedItem> {
        val reports = dao.reports(area)
        if (reports.isEmpty()) return emptyList()
        val titles = HashMap<String, String>()
        words.values.forEach { titles[it.id] = "${it.headword} — ${it.meaningVi}" }
        when (area) {
            Area.JA -> {
                content.patterns().forEach { titles[it.id] = Furigana.plain(it.pattern) }
                content.grammarQuestions().forEach {
                    titles[it.id] = "Câu hỏi ngữ pháp: ${Furigana.plain(it.prompt)}"
                }
                content.kanji().forEach { titles[it.id] = "Chữ Hán ${it.kanji} — ${it.hanViet}" }
            }
            Area.BJT -> {
                content.bjtQuestions().forEach { titles[it.id] = "Câu BJT: ${Furigana.plain(it.prompt)}" }
                content.bjtReviewQuestions().forEach { titles[it.id] = "Quiz bài đọc: ${Furigana.plain(it.prompt)}" }
            }
            Area.LOGI -> {
                content.logiQuestions().forEach { titles[it.id] = "Câu Logistics: ${it.prompt}" }
                content.logiReviewQuestions().forEach { titles[it.id] = "Quiz bài đọc: ${it.prompt}" }
            }
            Area.ZH -> {
                content.zhQuestions().forEach { titles[it.id] = "Câu tiếng Trung: ${Furigana.plain(it.prompt)}" }
                content.zhReviewQuestions().forEach { titles[it.id] = "Quiz bài học: ${Furigana.plain(it.prompt)}" }
            }
            Area.EN, Area.CUSTOM -> content.toeicQuestions().forEach { titles[it.id] = "Câu TOEIC: ${it.prompt}" }
        }
        return reports.mapNotNull { report ->
            titles[report.itemId]?.let { ReportedItem(report.itemId, it, report.note, report.reportedAt) }
        }
    }

    /** Nghĩa tiếng Việt của mẫu ngữ pháp người dùng đã sửa. */
    suspend fun patternMeanings(): Map<String, String> =
        dao.overrides(ContentType.N2_PATTERN.prefix)
            .mapNotNull { o -> o.meaningVi?.let { o.itemId to it } }.toMap()

    /** Nghĩa trùng bản gốc hoặc để trống thì bỏ phần sửa. */
    suspend fun editMeaning(itemId: String, meaningVi: String, meaningEn: String) {
        val original = when (ContentType.fromId(itemId)) {
            ContentType.JA_WORD -> content.jaWords().first { it.id == itemId }.let { it.meaningVi to it.meaningEn }
            ContentType.EN_WORD -> content.enWords().first { it.id == itemId }.let { it.meaningVi to it.meaningEn }
            ContentType.N2_PATTERN -> content.patterns().first { it.id == itemId }.meaningVi to ""
            ContentType.TOEIC_QUESTION -> error("Câu TOEIC không có nghĩa để sửa")
            ContentType.CUSTOM_WORD -> db.customDao().word(itemId)!!.let { it.meaningVi to it.meaningEn }
            ContentType.CUSTOM_QUESTION -> error("Câu quiz không có nghĩa để sửa")
            ContentType.BJT_WORD -> content.bjtWords().first { it.id == itemId }.let { it.meaningVi to it.meaningEn }
            ContentType.BJT_QUESTION, ContentType.BJT_REVIEW -> error("Câu BJT không có nghĩa để sửa")
            ContentType.LOGI_WORD -> content.logiWords().first { it.id == itemId }.let { it.meaningVi to it.meaningEn }
            ContentType.LOGI_QUESTION, ContentType.LOGI_REVIEW -> error("Câu Logistics không có nghĩa để sửa")
            ContentType.ZH_WORD -> content.zhWords().first { it.id == itemId }.let { it.meaningVi to it.meaningEn }
            ContentType.ZH_QUESTION, ContentType.ZH_REVIEW -> error("Câu tiếng Trung không có nghĩa để sửa")
            ContentType.KANJI -> error("Chữ Hán giữ nguyên theo tài liệu, không sửa nghĩa")
        }
        val vi = meaningVi.trim().takeIf { it.isNotEmpty() && it != original.first }
        val en = meaningEn.trim().takeIf { it.isNotEmpty() && it != original.second }
        if (vi == null && en == null) dao.deleteOverride(itemId)
        else dao.upsert(MeaningOverrideEntity(itemId, vi, en, clock.millis()))
    }

    suspend fun reportNote(itemId: String): String? =
        dao.reports(ContentType.fromId(itemId).area).firstOrNull { it.itemId == itemId }?.note

    suspend fun report(itemId: String, note: String) {
        dao.upsert(IssueReportEntity(itemId, ContentType.fromId(itemId).area, note.trim(), clock.millis()))
    }

    suspend fun removeReport(itemId: String) = dao.deleteReport(itemId)

    private companion object {
        const val FREQUENT_WRONG = 2
    }
}
