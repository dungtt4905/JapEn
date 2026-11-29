package com.funnylanguage.app.data.study

import com.funnylanguage.app.domain.ActivityKind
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
import com.funnylanguage.app.domain.QuotaRules
import com.funnylanguage.app.domain.SrsRules
import com.funnylanguage.app.domain.WeakCandidate
import com.funnylanguage.app.domain.Word
import com.funnylanguage.app.domain.WordExample
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.first

data class SessionPlan(val newIds: List<String>, val reviewIds: List<String>)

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
)

class StudyRepository(
    private val db: AppDatabase,
    private val progress: ProgressRepository,
    private val settings: SettingsRepository,
    private val clock: Clock,
) {
    private val content = db.contentDao()
    private val dao = db.progressDao()

    private fun type(area: Area) = if (area == Area.JA) ContentType.JA_WORD else ContentType.EN_WORD
    private fun vocabKind(area: Area) = if (area == Area.JA) ActivityKind.JA_VOCAB else ActivityKind.EN_VOCAB
    private fun today() = LocalDate.now(clock)

    /** Các từ đang có trong nội dung, theo thứ tự học, đã áp nghĩa người dùng sửa. */
    suspend fun words(area: Area): List<Word> {
        val overrides = dao.overrides(type(area).prefix).associateBy { it.itemId }
        val words = if (area == Area.JA) {
            content.jaWords().map {
                Word(
                    it.id, it.word, it.kana, it.pos, it.hanViet, it.meaningVi, it.meaningEn,
                    it.examples.map(::example),
                )
            }
        } else {
            content.enWords().map {
                Word(
                    it.id, it.word, null, it.pos, null, it.meaningVi, it.meaningEn,
                    it.examples.map(::example), it.collocations, it.synonyms, it.wordFamily,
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

    private suspend fun quota(area: Area): DailyQuota {
        val chosen = settings.settings.first().area(area)
        return QuotaRules.quota(area, chosen.level, chosen.custom)
    }

    private suspend fun unstarted(area: Area, words: List<Word>): List<Word> {
        val started = dao.allProgress(type(area)).mapTo(HashSet()) { it.itemId }
        return words.filter { it.id !in started }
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
        val rows = dao.allProgress(type(area)).filter { it.itemId in byId }
        val learningRows = rows.filter { it.status == ItemStatus.LEARNING }
        val mastered = learningRows.count { SrsRules.isMastered(it.level) }
        val quota = quota(area)
        val notStarted = words.size - rows.size
        val introduced = progress.introducedToday(type(area))
        return AreaOverview(
            quota = quota,
            total = words.size,
            learning = learningRows.size - mastered,
            mastered = mastered,
            known = rows.size - learningRows.size,
            notStarted = notStarted,
            dueNow = learningRows.count { it.dueDay <= today.toEpochDay() },
            newToday = minOf(QuotaRules.remainingNew(quota.newWords, introduced), notStarted),
            doneToday = vocabDoneToday(area),
            upcoming = (1L..7L).map { offset ->
                val date = today.plusDays(offset)
                date to learningRows.count { it.dueDay == date.toEpochDay() }
            },
            frequentWrong = learningRows.filter { it.wrongCount >= FREQUENT_WRONG }
                .sortedByDescending { it.wrongCount }
                .take(20)
                .map { WrongWord(byId.getValue(it.itemId), it.wrongCount) },
            reported = reportedItems(area, byId),
            finishDate = QuotaRules.finishDate(notStarted, quota.newWords, introduced, today),
        )
    }

    private suspend fun reportedItems(area: Area, words: Map<String, Word>): List<ReportedItem> {
        val reports = dao.reports(area)
        if (reports.isEmpty()) return emptyList()
        val titles = HashMap<String, String>()
        words.values.forEach { titles[it.id] = "${it.headword} — ${it.meaningVi}" }
        if (area == Area.JA) {
            content.patterns().forEach { titles[it.id] = Furigana.plain(it.pattern) }
            content.grammarQuestions().forEach {
                titles[it.id] = "Câu hỏi ngữ pháp: ${Furigana.plain(it.prompt)}"
            }
        } else {
            content.toeicQuestions().forEach { titles[it.id] = "Câu TOEIC: ${it.prompt}" }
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
