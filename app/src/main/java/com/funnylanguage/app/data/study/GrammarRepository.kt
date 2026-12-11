package com.funnylanguage.app.data.study

import com.funnylanguage.app.data.content.GrammarGuideRepository
import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.db.GrammarPatternEntity
import com.funnylanguage.app.data.db.GrammarQuestionEntity
import com.funnylanguage.app.data.db.ItemStatus
import com.funnylanguage.app.data.db.ToeicQuestionEntity
import com.funnylanguage.app.data.db.ToeicTopicEntity
import com.funnylanguage.app.data.progress.ProgressRepository
import com.funnylanguage.app.data.settings.SettingsRepository
import com.funnylanguage.app.domain.StudyPart
import com.funnylanguage.app.domain.ActivityKind
import com.funnylanguage.app.domain.AnswerContext
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.ContentType
import com.funnylanguage.app.domain.GrammarPlan
import com.funnylanguage.app.domain.GrammarPlans
import com.funnylanguage.app.domain.GrammarTask
import com.funnylanguage.app.domain.GuidePlan
import com.funnylanguage.app.domain.GuideQuiz
import com.funnylanguage.app.domain.GuideReview
import com.funnylanguage.app.domain.QuestionBank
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
    /** Câu chưa mở vì chưa đọc bài của câu (khu học theo sổ tay). */
    val locked: Int = 0,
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
    /** Sổ tay: câu luyện của khu học theo sổ tay chỉ mở khi đã đọc bài của câu. Null thì không khóa câu nào. */
    private val guides: GrammarGuideRepository? = null,
) {
    private val content = db.contentDao()
    private val dao = db.progressDao()

    private fun today() = LocalDate.now(clock).toEpochDay()

    suspend fun n2Content() = N2Content(
        content.patterns().associateBy { it.id },
        content.grammarQuestions().associateBy { it.id },
    )

    suspend fun toeicContent(bank: QuestionBank = QuestionBank.TOEIC) = when (bank) {
        QuestionBank.TOEIC -> ToeicContent(
            content.toeicTopics().associateBy { it.id },
            content.toeicQuestions().associateBy { it.id },
        )
        QuestionBank.BJT -> ToeicContent(
            content.bjtTopics().associateBy { it.id },
            content.bjtQuestions().associateBy { it.id },
        )
        QuestionBank.LOGI -> ToeicContent(
            content.logiTopics().associateBy { it.id },
            content.logiQuestions().associateBy { it.id },
        )
        QuestionBank.ZH -> ToeicContent(
            content.zhTopics().associateBy { it.id },
            content.zhQuestions().associateBy { it.id },
        )
    }

    private suspend fun reviewQuestions(area: Area) = when (area) {
        Area.BJT -> content.bjtReviewQuestions()
        Area.ZH -> content.zhReviewQuestions()
        else -> content.logiReviewQuestions()
    }

    private fun reviewType(area: Area) = requireNotNull(ContentType.review(area)) { "Khu $area không có quiz bài đọc" }

    /** Câu quiz cuối bài của khu học theo sổ tay (BJT, Logistics, tiếng Trung), kèm chủ điểm để hiện tên. */
    suspend fun guideQuizContent(area: Area = Area.LOGI) = ToeicContent(
        when (area) {
            Area.BJT -> content.bjtTopics()
            Area.ZH -> content.zhTopics()
            else -> content.logiTopics()
        }.associateBy { it.id },
        reviewQuestions(area).associateBy { it.id },
    )

    /**
     * Quiz một bài: câu làm lần đầu bắt đầu lịch ôn (như từ mới); làm lại quiz của bài đã học
     * chỉ để luyện, không đổi lịch. Ôn: các câu quiz đến hạn.
     */
    suspend fun guideQuizPlan(quiz: GuideQuiz, lessonQuestions: List<String>, area: Area = Area.LOGI): GrammarPlan {
        val type = reviewType(area)
        val tasks = when (quiz) {
            is GuideQuiz.Lesson -> {
                val started = dao.allProgress(type).mapTo(HashSet()) { it.itemId }
                lessonQuestions.map {
                    GrammarTask(it, it, if (it in started) AnswerContext.PRACTICE else AnswerContext.SCHEDULED)
                }
            }
            GuideQuiz.Review -> {
                val exists = reviewQuestions(area).mapTo(HashSet()) { it.id }
                progress.dueReviews(type, Int.MAX_VALUE).map { it.id }.filter { it in exists }
                    .take(GuidePlan.REVIEW_LIMIT)
                    .map { GrammarTask(it, it, AnswerContext.SCHEDULED) }
            }
        }
        return GrammarPlan(emptyList(), tasks)
    }

    /** Việc ôn quiz bài đọc hôm nay. Câu làm lần đầu trong ngày (quiz cuối bài) không tính là ôn. */
    suspend fun guideReview(area: Area = Area.LOGI): GuideReview {
        val today = today()
        val type = reviewType(area)
        val due = progress.dueReviews(type, Int.MAX_VALUE).size
        val rows = dao.allProgress(type).associateBy { it.itemId }
        val reviewed = dao.logsOfType(type).filter {
            it.day == today && it.context == AnswerContext.SCHEDULED && (rows[it.itemId]?.firstSeenDay ?: today) < today
        }.mapTo(HashSet()) { it.itemId }.size
        return GuideReview(due, reviewed)
    }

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

    private suspend fun toeicQuota(bank: QuestionBank): Int {
        val chosen = settings.settings.first().area(bank.area)
        return QuotaRules.quota(bank.area, chosen.level, chosen.custom).grammarQuestions
    }

    private suspend fun answeredToeicToday(bank: QuestionBank) = dao.scheduledAnswersOn(bank.type, today())

    /**
     * Câu luyện đã mở theo bài đọc: câu gắn với một bài đã đánh dấu đọc. Null khi bộ câu không khóa theo bài
     * (TOEIC, hoặc không có sổ tay).
     */
    private suspend fun unlocked(bank: QuestionBank): Set<String>? {
        if (!bank.area.guided || !settings.settings.first().parts.has(bank.area, StudyPart.LESSON)) return null
        val guide = guides?.guide(bank.area) ?: return null
        val read = settings.guideRead(bank.area).first().keys
        return guide.mappedQuestions().filter { (question, lesson) ->
            lesson in read && question.startsWith(bank.type.prefix)
        }.keys
    }

    /** Câu mới chưa làm, theo thứ tự; câu chưa mở theo bài đọc bị bỏ qua. */
    private suspend fun freshQuestions(bank: QuestionBank, questions: Collection<ToeicQuestionEntity>): Pair<List<String>, Int> {
        val started = dao.allProgress(bank.type).mapTo(HashSet()) { it.itemId }
        val fresh = questions.sortedBy { it.sortOrder }.map { it.id }.filter { it !in started }
        val open = unlocked(bank) ?: return fresh to 0
        val (available, locked) = fresh.partition { it in open }
        return available to locked.size
    }

    /** [extra] là "Học thêm": thêm một lượt đúng bằng chỉ tiêu. */
    suspend fun toeicPlan(extra: Boolean, bank: QuestionBank = QuestionBank.TOEIC): GrammarPlan {
        val quota = toeicQuota(bank)
        val remaining = if (extra) quota else QuotaRules.remainingNew(quota, answeredToeicToday(bank))
        val questions = toeicContent(bank).questions
        // Lấy hết câu đến hạn (bỏ câu đã gỡ khỏi bộ câu); [GrammarPlans.toeic] chia chỗ giữa câu sao, câu thường và câu mới.
        val due = progress.dueReviews(bank.type, Int.MAX_VALUE).map { it.id }.filter { it in questions }
        val starred = dao.markedIds(bank.type).toSet()
        val (fresh, _) = freshQuestions(bank, questions.values)
        return GrammarPlans.toeic(remaining, due, fresh, starred)
    }

    suspend fun completeToeic(bank: QuestionBank = QuestionBank.TOEIC) {
        habits.logToday(bank.practice)
        settle(bank)
    }

    suspend fun completeVocab(area: Area) {
        study.completeVocabSession(area)
        QuestionBank.of(area)?.let { settle(it) }
    }

    suspend fun settleEnglish() = settle(QuestionBank.TOEIC)

    /**
     * Thói quen TOEIC và BJT cần cả từ vựng lẫn câu luyện. Khi một phần đã xong mà phần kia không còn gì
     * để học hôm nay (chỉ tiêu 0 hoặc hết nội dung) thì ghi luôn phần kia.
     */
    suspend fun settle(bank: QuestionBank) {
        // Một phần đã tắt thì thói quen chỉ đòi phần còn lại, không cần ghi hộ.
        val parts = settings.settings.first().parts
        if (!parts.has(bank.area, StudyPart.VOCAB) || !parts.has(bank.area, StudyPart.PRACTICE)) return
        val vocab = habits.doneToday(bank.vocab)
        val grammar = habits.doneToday(bank.practice)
        if (vocab && !grammar && toeicPlan(extra = false, bank).isEmpty) habits.logToday(bank.practice)
        if (grammar && !vocab) {
            val plan = study.plan(bank.area, extra = false)
            if (plan.newIds.isEmpty() && plan.reviewIds.isEmpty()) habits.logToday(bank.vocab)
        }
    }

    suspend fun toeicOverview(bank: QuestionBank = QuestionBank.TOEIC): ToeicOverview {
        val toeic = toeicContent(bank)
        val quota = toeicQuota(bank)
        val answered = answeredToeicToday(bank)
        val remaining = toeicPlan(extra = false, bank).tasks.size
        val logs = dao.logsOfType(bank.type).filter { it.context != AnswerContext.RETRY }
        val byTopic = logs.mapNotNull { log -> toeic.questions[log.itemId]?.let { it.topicId to log.correct } }
            .groupBy({ it.first }, { it.second })
        return ToeicOverview(
            quota = quota,
            answeredToday = answered,
            remaining = remaining,
            doneToday = habits.doneToday(bank.practice),
            hasMore = toeicPlan(extra = true, bank).tasks.isNotEmpty(),
            total = toeic.questions.size,
            locked = freshQuestions(bank, toeic.questions.values).second,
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
