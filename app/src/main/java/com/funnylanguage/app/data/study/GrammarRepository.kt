package com.funnylanguage.app.data.study

import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.db.GrammarPatternEntity
import com.funnylanguage.app.data.db.GrammarQuestionEntity
import com.funnylanguage.app.data.db.ItemStatus
import com.funnylanguage.app.data.db.ToeicQuestionEntity
import com.funnylanguage.app.data.db.ToeicTopicEntity
import com.funnylanguage.app.data.progress.ProgressRepository
import com.funnylanguage.app.data.settings.SettingsRepository
import com.funnylanguage.app.domain.ActivityKind
import com.funnylanguage.app.domain.AnswerContext
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.ContentType
import com.funnylanguage.app.domain.GrammarPlan
import com.funnylanguage.app.domain.GrammarPlans
import com.funnylanguage.app.domain.QuotaRules
import java.time.Clock
import java.time.LocalDate
import kotlin.random.Random
import kotlinx.coroutines.flow.first

data class N2Content(
    val patterns: Map<String, GrammarPatternEntity>,
    val questions: Map<String, GrammarQuestionEntity>,
)

data class ToeicContent(
    val topics: Map<String, ToeicTopicEntity>,
    val questions: Map<String, ToeicQuestionEntity>,
)

data class TopicStat(val topic: ToeicTopicEntity, val correct: Int, val wrong: Int) {
    val accuracy: Int get() = if (correct + wrong == 0) 0 else correct * 100 / (correct + wrong)
}

data class ToeicOverview(
    val quota: Int,
    val answeredToday: Int,
    /** Số câu còn phải làm hôm nay, đã tính số câu hiện có. */
    val remaining: Int,
    val doneToday: Boolean,
    /** Có thể "Học thêm". */
    val hasMore: Boolean,
    val total: Int,
    val stats: List<TopicStat>,
) {
    val weak: List<TopicStat> get() = stats.filter { it.wrong > 0 }.sortedBy { it.accuracy }.take(5)
}

class GrammarRepository(
    private val db: AppDatabase,
    private val progress: ProgressRepository,
    private val settings: SettingsRepository,
    private val habits: HabitRepository,
    private val study: StudyRepository,
    private val clock: Clock,
) {
    private val content = db.contentDao()
    private val dao = db.progressDao()

    private fun today() = LocalDate.now(clock).toEpochDay()

    suspend fun n2Content() = N2Content(
        content.patterns().associateBy { it.id },
        content.grammarQuestions().associateBy { it.id },
    )

    suspend fun toeicContent() = ToeicContent(
        content.toeicTopics().associateBy { it.id },
        content.toeicQuestions().associateBy { it.id },
    )

    suspend fun n2Plan(random: Random): GrammarPlan {
        // Mẫu mới lấy theo cấp đang học; mẫu đến hạn và mẫu luyện lại gồm mọi cấp đã học.
        val level = settings.settings.first().studyLevel
        val all = content.patterns()
        val patterns = all.map { it.id }
        val current = all.filter { it.level == level }.map { it.id }
        val questions = content.grammarQuestions().groupBy({ it.patternId }, { it.id })
        val rows = dao.allProgress(ContentType.N2_PATTERN).associateBy { it.itemId }
        val newLeft = QuotaRules.remainingNew(GrammarPlans.N2_NEW, progress.introducedToday(ContentType.N2_PATTERN))
        return GrammarPlans.n2(
            newIds = current.filter { it !in rows && it in questions }.take(newLeft),
            dueIds = progress.dueReviews(ContentType.N2_PATTERN, GrammarPlans.N2_DUE)
                .map { it.id }.filter { it in questions },
            learnedIds = patterns.filter { rows[it]?.status == ItemStatus.LEARNING && it in questions },
            questions = questions,
            answerCounts = dao.logsOfType(ContentType.N2_PATTERN)
                .filter { it.context != AnswerContext.RETRY }
                .groupingBy { it.itemId }.eachCount(),
            random = random,
        )
    }

    private suspend fun toeicQuota(): Int {
        val chosen = settings.settings.first().area(Area.EN)
        return QuotaRules.quota(Area.EN, chosen.level, chosen.custom).grammarQuestions
    }

    private suspend fun answeredToeicToday() = dao.scheduledAnswersOn(ContentType.TOEIC_QUESTION, today())

    /** [extra] là "Học thêm": thêm một lượt đúng bằng chỉ tiêu. */
    suspend fun toeicPlan(extra: Boolean): GrammarPlan {
        val quota = toeicQuota()
        val remaining = if (extra) quota else QuotaRules.remainingNew(quota, answeredToeicToday())
        // Lấy hết câu đến hạn; [GrammarPlans.toeic] chia chỗ giữa câu sao, câu thường và câu mới.
        val due = progress.dueReviews(ContentType.TOEIC_QUESTION, Int.MAX_VALUE).map { it.id }
        val starred = dao.markedIds(ContentType.TOEIC_QUESTION).toSet()
        val started = dao.allProgress(ContentType.TOEIC_QUESTION).mapTo(HashSet()) { it.itemId }
        val fresh = content.toeicQuestions().map { it.id }.filter { it !in started }
        return GrammarPlans.toeic(remaining, due, fresh, starred)
    }

    suspend fun completeToeic() {
        habits.logToday(ActivityKind.TOEIC_GRAMMAR)
        settleEnglish()
    }

    suspend fun completeVocab(area: Area) {
        study.completeVocabSession(area)
        if (area == Area.EN) settleEnglish()
    }

    /**
     * Thói quen TOEIC cần cả từ vựng lẫn ngữ pháp. Khi một phần đã xong mà phần kia không còn gì
     * để học hôm nay (chỉ tiêu 0 hoặc hết nội dung) thì ghi luôn phần kia.
     */
    suspend fun settleEnglish() {
        val vocab = habits.doneToday(ActivityKind.EN_VOCAB)
        val grammar = habits.doneToday(ActivityKind.TOEIC_GRAMMAR)
        if (vocab && !grammar && toeicPlan(extra = false).isEmpty) habits.logToday(ActivityKind.TOEIC_GRAMMAR)
        if (grammar && !vocab) {
            val plan = study.plan(Area.EN, extra = false)
            if (plan.newIds.isEmpty() && plan.reviewIds.isEmpty()) habits.logToday(ActivityKind.EN_VOCAB)
        }
    }

    suspend fun toeicOverview(): ToeicOverview {
        val toeic = toeicContent()
        val quota = toeicQuota()
        val answered = answeredToeicToday()
        val remaining = toeicPlan(extra = false).tasks.size
        val logs = dao.logsOfType(ContentType.TOEIC_QUESTION).filter { it.context != AnswerContext.RETRY }
        val byTopic = logs.mapNotNull { log -> toeic.questions[log.itemId]?.let { it.topicId to log.correct } }
            .groupBy({ it.first }, { it.second })
        return ToeicOverview(
            quota = quota,
            answeredToday = answered,
            remaining = remaining,
            doneToday = habits.doneToday(ActivityKind.TOEIC_GRAMMAR),
            hasMore = toeicPlan(extra = true).tasks.isNotEmpty(),
            total = toeic.questions.size,
            stats = toeic.topics.values.mapNotNull { topic ->
                byTopic[topic.id]?.let { results ->
                    TopicStat(topic, results.count { it }, results.count { !it })
                }
            },
        )
    }

    /** Mẫu ngữ pháp tiếng Nhật sai từ 2 lần trở lên, sai nhiều nhất trước. */
    suspend fun weakPatterns(): List<Pair<GrammarPatternEntity, Int>> {
        val patterns = content.patterns().associateBy { it.id }
        return dao.allProgress(ContentType.N2_PATTERN)
            .filter { it.wrongCount >= 2 }
            .sortedByDescending { it.wrongCount }
            .mapNotNull { row -> patterns[row.itemId]?.let { it to row.wrongCount } }
    }
}
