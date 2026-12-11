package com.funnylanguage.app.data.study

import androidx.room3.withWriteTransaction
import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.db.CustomQuestionEntity
import com.funnylanguage.app.data.db.CustomTopicEntity
import com.funnylanguage.app.data.db.CustomWordEntity
import com.funnylanguage.app.data.db.Example
import com.funnylanguage.app.data.db.ItemProgressEntity
import com.funnylanguage.app.data.db.ItemStatus
import com.funnylanguage.app.data.imports.QuestionDraft
import com.funnylanguage.app.data.imports.VocabDraft
import com.funnylanguage.app.domain.AnswerContext
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.Challenge
import com.funnylanguage.app.domain.ContentType
import com.funnylanguage.app.domain.CustomAmount
import com.funnylanguage.app.domain.DueItem
import com.funnylanguage.app.domain.Furigana
import com.funnylanguage.app.domain.GrammarPlan
import com.funnylanguage.app.domain.GrammarTask
import com.funnylanguage.app.domain.QuotaRules
import com.funnylanguage.app.domain.ReviewQueue
import com.funnylanguage.app.domain.SrsRules
import com.funnylanguage.app.domain.StudyLevel
import com.funnylanguage.app.domain.VocabFormat
import com.funnylanguage.app.domain.WeakCandidate
import com.funnylanguage.app.domain.Word
import com.funnylanguage.app.domain.WordExample
import java.time.Clock
import java.time.LocalDate
import java.util.UUID

/** Tên chủ đề không dùng được; [message] hiện cho người dùng. */
class TopicException(message: String) : Exception(message)

/** Số mục sẽ được thêm mới và cập nhật khi nhập. */
data class ImportCount(val added: Int, val updated: Int)

/** Tình trạng một phần (từ vựng hoặc quiz) của chủ đề. */
data class DeckProgress(
    val total: Int,
    val learning: Int,
    val mastered: Int,
    val known: Int,
    /** Số mục đến hạn ôn hôm nay. */
    val due: Int,
    /** Số mục mới còn trong chỉ tiêu hôm nay. */
    val newToday: Int,
) {
    val notStarted: Int get() = total - learning - mastered - known

    /** Còn mục chưa học hoặc đến hạn, nên "Học thêm" có việc để làm. */
    val hasMore: Boolean get() = due > 0 || notStarted > 0
}

data class TopicOverview(val topic: CustomTopicEntity, val words: DeckProgress, val questions: DeckProgress)

/** Chủ đề tự import: quản lý, nhập dữ liệu và lập kế hoạch học. Không tính vào chuỗi ngày hay thói quen. */
class CustomRepository(private val db: AppDatabase, private val clock: Clock) {
    private val dao = db.customDao()
    private val progressDao = db.progressDao()

    private fun today() = LocalDate.now(clock)

    suspend fun topics(): List<CustomTopicEntity> = dao.topics()

    suspend fun topic(id: String): CustomTopicEntity? = dao.topic(id)

    suspend fun createTopic(name: String): CustomTopicEntity = db.withWriteTransaction {
        val topic = CustomTopicEntity(
            id = UUID.randomUUID().toString(),
            name = checkedName(name, except = null),
            newWordsPerDay = DEFAULT_PER_DAY,
            newQuestionsPerDay = DEFAULT_PER_DAY,
            vocabFormat = null,
            createdAt = clock.millis(),
        )
        dao.upsert(topic)
        topic
    }

    suspend fun rename(id: String, name: String) = db.withWriteTransaction {
        val topic = dao.topic(id) ?: return@withWriteTransaction
        dao.upsert(topic.copy(name = checkedName(name, except = id)))
    }

    private suspend fun checkedName(name: String, except: String?): String {
        val clean = name.trim()
        if (clean.isEmpty()) throw TopicException("Hãy nhập tên chủ đề.")
        if (clean.length > MAX_NAME) throw TopicException("Tên chủ đề dài quá $MAX_NAME ký tự.")
        if (dao.topics().any { it.id != except && it.name.equals(clean, ignoreCase = true) }) {
            throw TopicException("Đã có chủ đề tên \"$clean\".")
        }
        return clean
    }

    suspend fun setPerDay(id: String, newWords: Int, newQuestions: Int) = db.withWriteTransaction {
        val topic = dao.topic(id) ?: return@withWriteTransaction
        dao.upsert(
            topic.copy(
                newWordsPerDay = newWords.coerceIn(0, QuotaRules.MAX_CUSTOM),
                newQuestionsPerDay = newQuestions.coerceIn(0, QuotaRules.MAX_CUSTOM),
            )
        )
    }

    suspend fun setVocabFormat(id: String, format: VocabFormat) = db.withWriteTransaction {
        val topic = dao.topic(id) ?: return@withWriteTransaction
        dao.upsert(topic.copy(vocabFormat = format))
    }

    /** Xóa chủ đề cùng toàn bộ từ, câu hỏi và tiến độ của nó. */
    suspend fun delete(id: String) = db.withWriteTransaction {
        dao.deleteProgress(id)
        dao.deleteReviews(id)
        dao.deleteOverrides(id)
        dao.deleteReports(id)
        dao.deleteMarks(id)
        dao.deleteWords(id)
        dao.deleteQuestions(id)
        dao.deleteTopic(id)
    }

    /** Đếm trước khi nhập, không ghi gì. */
    suspend fun previewVocab(topicId: String, drafts: List<VocabDraft>): ImportCount =
        count(dao.words(topicId).mapTo(HashSet()) { it.itemKey }, drafts.map { it.key })

    suspend fun previewQuiz(topicId: String, drafts: List<QuestionDraft>): ImportCount =
        count(dao.questions(topicId).mapTo(HashSet()) { it.itemKey }, drafts.map { it.key })

    private fun count(existing: Set<String>, keys: List<String>): ImportCount {
        val updated = keys.count { it in existing }
        return ImportCount(keys.size - updated, updated)
    }

    /**
     * Nhập từ vựng. Từ đã có (cùng khóa) được cập nhật và giữ nguyên ID nên tiến độ còn nguyên;
     * từ mới thêm vào cuối; từ không còn trong file được giữ lại.
     */
    suspend fun importVocab(topicId: String, format: VocabFormat, drafts: List<VocabDraft>): ImportCount =
        db.withWriteTransaction {
            val topic = dao.topic(topicId) ?: throw TopicException("Chủ đề này không còn.")
            val existing = dao.words(topicId)
            val byKey = existing.associateBy { it.itemKey }
            var order = existing.maxOfOrNull { it.sortOrder } ?: -1
            var added = 0
            val rows = drafts.map { draft ->
                val old = byKey[draft.key]
                if (old == null) added++
                CustomWordEntity(
                    id = old?.id ?: newId(ContentType.CUSTOM_WORD),
                    topicId = topicId,
                    itemKey = draft.key,
                    format = format,
                    word = draft.word,
                    meaningVi = draft.meaningVi,
                    reading = draft.reading,
                    hanViet = draft.hanViet,
                    phonetic = draft.phonetic,
                    pos = draft.pos,
                    meaningEn = draft.meaningEn,
                    examples = if (draft.example.isEmpty()) emptyList() else listOf(
                        Example(draft.example, draft.exampleTranslation, draft.exampleTarget)
                    ),
                    synonyms = draft.synonyms,
                    collocations = draft.collocations,
                    wordFamily = draft.wordFamily,
                    sortOrder = old?.sortOrder ?: ++order,
                )
            }
            dao.upsertWords(rows)
            dao.upsert(topic.copy(vocabFormat = format))
            ImportCount(added, rows.size - added)
        }

    suspend fun importQuiz(topicId: String, drafts: List<QuestionDraft>): ImportCount = db.withWriteTransaction {
        dao.topic(topicId) ?: throw TopicException("Chủ đề này không còn.")
        val existing = dao.questions(topicId)
        val byKey = existing.associateBy { it.itemKey }
        var order = existing.maxOfOrNull { it.sortOrder } ?: -1
        var added = 0
        val rows = drafts.map { draft ->
            val old = byKey[draft.key]
            if (old == null) added++
            CustomQuestionEntity(
                id = old?.id ?: newId(ContentType.CUSTOM_QUESTION),
                topicId = topicId,
                itemKey = draft.key,
                context = draft.context,
                prompt = draft.prompt,
                options = draft.options,
                answerIndex = draft.answerIndex,
                explanation = draft.explanation,
                note = draft.note,
                structure = draft.structure,
                sortOrder = old?.sortOrder ?: ++order,
            )
        }
        dao.upsertQuestions(rows)
        ImportCount(added, rows.size - added)
    }

    private fun newId(type: ContentType) = type.prefix + UUID.randomUUID()

    /** Từ của chủ đề theo thứ tự trong file, đã áp nghĩa người dùng sửa. */
    suspend fun words(topicId: String): List<Word> {
        val overrides = progressDao.overrides(ContentType.CUSTOM_WORD.prefix).associateBy { it.itemId }
        return dao.words(topicId).map { row ->
            Word(
                id = row.id,
                headword = row.word,
                kana = row.reading,
                pos = row.pos,
                hanViet = row.hanViet,
                meaningVi = overrides[row.id]?.meaningVi ?: row.meaningVi,
                meaningEn = overrides[row.id]?.meaningEn ?: row.meaningEn,
                examples = row.examples.map { WordExample(it.text, it.translation, it.target) },
                collocations = row.collocations,
                synonyms = row.synonyms,
                family = row.wordFamily,
                phonetic = row.phonetic,
                format = row.format,
            )
        }
    }

    suspend fun questions(topicId: String): List<CustomQuestionEntity> = dao.questions(topicId)

    private suspend fun progressOf(type: ContentType, ids: List<String>): Map<String, ItemProgressEntity> {
        val wanted = ids.toHashSet()
        return progressDao.allProgress(type).filter { it.itemId in wanted }.associateBy { it.itemId }
    }

    private fun due(
        rows: Collection<ItemProgressEntity>,
        limit: Int,
        starred: Set<String> = emptySet(),
    ): List<String> = ReviewQueue.select(
        rows.filter { it.status == ItemStatus.LEARNING }
            .map { DueItem(it.itemId, LocalDate.ofEpochDay(it.dueDay)) },
        today(), limit, starred,
    ).map { it.id }

    private fun introducedToday(rows: Collection<ItemProgressEntity>): Int =
        rows.count { it.status == ItemStatus.LEARNING && it.firstSeenDay == today().toEpochDay() }

    private fun reviewLimit(topic: CustomTopicEntity): Int = QuotaRules.quota(
        Area.EN, StudyLevel.CUSTOM, CustomAmount(topic.newWordsPerDay, topic.newQuestionsPerDay),
    ).reviewLimit

    /** [extra] là "Học thêm": lấy thêm một lượt mục mới đúng bằng chỉ tiêu. */
    private suspend fun picks(
        type: ContentType,
        ids: List<String>,
        perDay: Int,
        limit: Int,
        extra: Boolean,
    ): Pair<List<String>, List<String>> {
        val rows = progressOf(type, ids)
        val count = if (extra) perDay else QuotaRules.remainingNew(perDay, introducedToday(rows.values))
        val starred = progressDao.markedIds(type).toSet()
        return ids.filter { it !in rows }.take(count) to due(rows.values, limit, starred)
    }

    /** Từ tự import đã gặp: 0 là học hoặc ôn trong 7 ngày qua, 1 là lâu hơn. */
    suspend fun familiarity(): Map<String, Int> {
        val since = today().toEpochDay() - 7
        return progressDao.allProgress(ContentType.CUSTOM_WORD)
            .associate { it.itemId to if (it.lastAnsweredDay >= since) 0 else 1 }
    }

    suspend fun vocabPlan(topicId: String, extra: Boolean): SessionPlan {
        val topic = dao.topic(topicId) ?: return SessionPlan(emptyList(), emptyList())
        val (new, review) = picks(
            ContentType.CUSTOM_WORD, dao.words(topicId).map { it.id }, topic.newWordsPerDay, reviewLimit(topic), extra,
        )
        return SessionPlan(new, review)
    }

    /** Từ thế chỗ khi bấm "Biết rồi". */
    suspend fun replacement(topicId: String, inSession: Collection<String>): String? {
        val ids = dao.words(topicId).map { it.id }
        val rows = progressOf(ContentType.CUSTOM_WORD, ids)
        return ids.firstOrNull { it !in rows && it !in inSession }
    }

    suspend fun challengeWords(topicId: String): List<String> {
        val rows = progressOf(ContentType.CUSTOM_WORD, dao.words(topicId).map { it.id })
        return Challenge.pick(
            rows.values.filter { it.status == ItemStatus.LEARNING }
                .map { WeakCandidate(it.itemId, it.wrongCount, it.level) }
        )
    }

    /** Buổi quiz: câu đến hạn và câu mới trong chỉ tiêu, trộn ngẫu nhiên khi hỏi. */
    suspend fun quizPlan(topicId: String, extra: Boolean): GrammarPlan {
        val topic = dao.topic(topicId) ?: return GrammarPlan(emptyList(), emptyList())
        val (new, review) = picks(
            ContentType.CUSTOM_QUESTION, dao.questions(topicId).map { it.id }, topic.newQuestionsPerDay,
            reviewLimit(topic), extra,
        )
        return GrammarPlan(emptyList(), (review + new).map { GrammarTask(it, it, AnswerContext.SCHEDULED) })
    }

    suspend fun overview(topicId: String): TopicOverview? {
        val topic = dao.topic(topicId) ?: return null
        return TopicOverview(
            topic,
            deck(ContentType.CUSTOM_WORD, dao.words(topicId).map { it.id }, topic.newWordsPerDay),
            deck(ContentType.CUSTOM_QUESTION, dao.questions(topicId).map { it.id }, topic.newQuestionsPerDay),
        )
    }

    suspend fun overviews(): List<TopicOverview> = dao.topics().mapNotNull { overview(it.id) }

    private suspend fun deck(type: ContentType, ids: List<String>, perDay: Int): DeckProgress {
        val rows = progressOf(type, ids).values
        val learning = rows.filter { it.status == ItemStatus.LEARNING }
        val mastered = learning.count { SrsRules.isMastered(it.level) }
        return DeckProgress(
            total = ids.size,
            learning = learning.size - mastered,
            mastered = mastered,
            known = rows.size - learning.size,
            due = due(rows, Int.MAX_VALUE).size,
            newToday = minOf(QuotaRules.remainingNew(perDay, introducedToday(rows)), ids.size - rows.size),
        )
    }

    /** Mục đánh dấu sao của một chủ đề, mới đánh dấu nhất trước. */
    suspend fun starred(topicId: String): List<StarredItem> {
        val marks = progressDao.marks(Area.CUSTOM)
        if (marks.isEmpty()) return emptyList()
        val titles = HashMap<String, String>()
        words(topicId).forEach { titles[it.id] = "${it.headword} — ${it.meaningVi}" }
        dao.questions(topicId).forEach { titles[it.id] = Furigana.plain(it.prompt) }
        return starredItems(marks, titles, progressDao)
    }

    /** Mục đã báo nghi sai, của một chủ đề hoặc (khi [topicId] null) của mọi chủ đề. */
    suspend fun reported(topicId: String? = null): List<ReportedItem> {
        val reports = progressDao.reports(Area.CUSTOM)
        if (reports.isEmpty()) return emptyList()
        val titles = HashMap<String, String>()
        val topics = dao.topics().filter { topicId == null || it.id == topicId }
        for (topic in topics) {
            words(topic.id).forEach { titles[it.id] = "${it.headword} — ${it.meaningVi}" }
            dao.questions(topic.id).forEach { titles[it.id] = "Câu hỏi: ${Furigana.plain(it.prompt)}" }
        }
        return reports.mapNotNull { report ->
            titles[report.itemId]?.let { ReportedItem(report.itemId, it, report.note, report.reportedAt) }
        }
    }

    companion object {
        const val DEFAULT_PER_DAY = 10
        const val MAX_NAME = 40
    }
}
