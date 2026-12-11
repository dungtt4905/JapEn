package com.funnylanguage.app.ui.session

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.funnylanguage.app.data.db.GrammarPatternEntity
import com.funnylanguage.app.data.db.ItemProgressEntity
import com.funnylanguage.app.data.db.ToeicQuestionEntity
import com.funnylanguage.app.data.progress.ProgressRepository
import com.funnylanguage.app.data.study.GrammarRepository
import com.funnylanguage.app.data.study.N2Content
import com.funnylanguage.app.data.study.SkillRepository
import com.funnylanguage.app.data.study.StudyRepository
import com.funnylanguage.app.data.study.ToeicContent
import com.funnylanguage.app.domain.AnswerContext
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.GrammarSession
import com.funnylanguage.app.domain.GrammarStep
import com.funnylanguage.app.domain.GrammarTask
import com.funnylanguage.app.domain.GuideQuiz
import com.funnylanguage.app.domain.Question
import com.funnylanguage.app.domain.QuestionBank
import com.funnylanguage.app.domain.QuestionKind
import com.funnylanguage.app.domain.retryQuestionId
import kotlin.random.Random
import kotlinx.coroutines.launch

sealed interface GrammarScreenState {
    data object Loading : GrammarScreenState

    data class Lesson(val pattern: GrammarPatternEntity, val position: Int, val total: Int) : GrammarScreenState

    /** [pattern] là mẫu của câu N2; [toeic] là câu TOEIC (để hiện cấu trúc và lưu ý). */
    data class Ask(
        val question: Question,
        val selected: Int?,
        val position: Int,
        val total: Int,
        val context: AnswerContext,
        val explanation: String,
        val pattern: GrammarPatternEntity? = null,
        val toeic: ToeicQuestionEntity? = null,
        val topicName: String? = null,
        /** Đã bấm "Mình đoán thôi". */
        val guessed: Boolean = false,
    ) : GrammarScreenState

    data class Summary(val correct: Int, val wrong: Int, val nothingToStudy: Boolean) : GrammarScreenState
}

/** Buổi ngữ pháp N2 (khu Nhật) hoặc bộ câu luyện theo chủ điểm (TOEIC ở khu Anh, BJT ở khu thương mại). */
class GrammarSessionViewModel(
    private val grammar: GrammarRepository,
    private val progress: ProgressRepository,
    private val study: StudyRepository,
    private val skills: SkillRepository,
    private val area: Area,
    private val extra: Boolean,
    private val random: Random = Random.Default,
    /** Quiz của Sổ tay Logistics thay cho buổi câu luyện thường. */
    private val quiz: GuideQuiz? = null,
    /** Câu quiz của một bài, theo mã bài. */
    private val lessonQuestions: suspend (String) -> List<String> = { emptyList() },
) : ViewModel() {
    /** Bước hiện tại của buổi; [state] có thể đang là một bước cũ được lùi lại xem. */
    private var live by mutableStateOf<GrammarScreenState>(GrammarScreenState.Loading)
    private val trail = Trail<GrammarScreenState>()

    val state: GrammarScreenState get() = trail.viewing ?: live

    /** Đang xem lại một mẫu hoặc câu đã qua. */
    val reviewing: Boolean get() = trail.viewing != null
    val canGoBack: Boolean get() = trail.canGoBack
    val finished: Boolean get() = live is GrammarScreenState.Summary

    fun back() = trail.back()

    fun forward() = trail.forward()

    private var n2: N2Content? = null
    private var toeic: ToeicContent? = null
    private val bank = QuestionBank.of(area) ?: QuestionBank.TOEIC
    private var meanings = emptyMap<String, String>()
    private lateinit var session: GrammarSession

    /** Câu vừa trả lời, đủ để tính lại nếu người học nhận là đoán. */
    private var answered: Pair<GrammarTask, ItemProgressEntity?>? = null
    private var empty = false
    private var planned = emptySet<String>()
    private var busy = false

    init {
        launch {
            val plan = if (quiz != null) {
                toeic = grammar.guideQuizContent(area)
                val ids = (quiz as? GuideQuiz.Lesson)?.let { lessonQuestions(it.lessonId) }.orEmpty()
                grammar.guideQuizPlan(quiz, ids, area)
            } else if (area == Area.JA) {
                n2 = grammar.n2Content()
                meanings = study.patternMeanings()
                grammar.n2Plan(random)
            } else {
                toeic = grammar.toeicContent(bank)
                grammar.toeicPlan(extra, bank)
            }
            empty = plan.isEmpty
            planned = plan.tasks.mapTo(HashSet()) { it.questionId }
            session = GrammarSession(plan, ::retryQuestion)
            showCurrent()
        }
    }

    private fun launch(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                block()
            } finally {
                busy = false
            }
        }
    }

    /** Mẫu N2 làm lại bằng câu khác của cùng mẫu; câu TOEIC hỏi lại chính nó. */
    private fun retryQuestion(task: GrammarTask): String {
        val content = n2 ?: return task.questionId
        val ids = content.questions.values.filter { it.patternId == task.itemId }.map { it.id }.sorted()
        return retryQuestionId(ids, task.questionId, planned)
    }

    private fun pattern(id: String): GrammarPatternEntity {
        val pattern = n2!!.patterns.getValue(id)
        return meanings[id]?.let { pattern.copy(meaningVi = it) } ?: pattern
    }

    private suspend fun showCurrent() {
        val next = when (val step = session.current()) {
            is GrammarStep.Lesson -> GrammarScreenState.Lesson(pattern(step.itemId), step.position, step.total)
            is GrammarStep.Ask -> ask(step)
            GrammarStep.Done -> finish()
        }
        val old = live
        if (old !is GrammarScreenState.Loading && old !is GrammarScreenState.Summary) trail.add(old)
        live = next
    }

    private fun ask(step: GrammarStep.Ask): GrammarScreenState.Ask {
        val id = step.task.questionId
        val n2Content = n2
        if (n2Content != null) {
            val q = n2Content.questions.getValue(id)
            return GrammarScreenState.Ask(
                shuffled(id, QuestionKind.JA_GRAMMAR, q.prompt, q.context, q.options, q.answerIndex),
                null, step.position, step.total, step.task.context, q.explanation,
                pattern = pattern(q.patternId),
            )
        }
        val q = toeic!!.questions.getValue(id)
        return GrammarScreenState.Ask(
            shuffled(id, bank.kind, q.prompt, q.context, q.options, q.answerIndex).copy(listening = q.listening),
            null, step.position, step.total, step.task.context, q.explanation,
            toeic = q, topicName = toeic!!.topics[q.topicId]?.name,
        )
    }

    private fun shuffled(
        id: String,
        kind: QuestionKind,
        prompt: String,
        context: String?,
        options: List<String>,
        answerIndex: Int,
    ): Question {
        val order = options.indices.shuffled(random)
        return Question(id, kind, prompt, order.map { options[it] }, order.indexOf(answerIndex), context = context)
    }

    private suspend fun finish(): GrammarScreenState.Summary {
        if (quiz != null) {
            // Quiz bài đọc không tính vào thói quen hay chỉ tiêu câu luyện.
        } else if (area == Area.JA) {
            if (!empty) skills.completeGrammar()
        } else if (!empty || grammar.toeicOverview(bank).answeredToday > 0) {
            grammar.completeToeic(bank)
        }
        return GrammarScreenState.Summary(session.correctCount, session.wrongCount, empty)
    }

    fun nextLesson() {
        if (reviewing || live !is GrammarScreenState.Lesson) return
        launch {
            session.nextLesson()
            showCurrent()
        }
    }

    fun choose(index: Int) {
        if (reviewing) return
        val s = live as? GrammarScreenState.Ask ?: return
        if (s.selected != null) return
        launch {
            val correct = index == s.question.answerIndex
            val task = session.answer(correct)
            answered = task to progress.recordAnswer(task.itemId, correct, task.context)
            live = s.copy(selected = index)
        }
    }

    /** "Mình đoán thôi" sau khi trả lời đúng. */
    fun guess() {
        if (reviewing) return
        val s = live as? GrammarScreenState.Ask ?: return
        val (task, before) = answered ?: return
        if (s.selected != s.question.answerIndex || s.guessed) return
        launch {
            session.guessed(task)
            progress.recordGuess(task.itemId, before)
            live = s.copy(guessed = true)
        }
    }

    fun next() {
        if (reviewing) return
        val s = live as? GrammarScreenState.Ask ?: return
        if (s.selected == null) return
        launch { showCurrent() }
    }

    fun editMeaning(pattern: GrammarPatternEntity, meaningVi: String) {
        launch {
            study.editMeaning(pattern.id, meaningVi, "")
            meanings = study.patternMeanings()
            n2 = grammar.n2Content()
            val updated = pattern(pattern.id)
            val refresh = { s: GrammarScreenState ->
                when {
                    s is GrammarScreenState.Lesson && s.pattern.id == updated.id -> s.copy(pattern = updated)
                    s is GrammarScreenState.Ask && s.pattern?.id == updated.id -> s.copy(pattern = updated)
                    else -> s
                }
            }
            trail.updateAll(refresh)
            live = refresh(live)
        }
    }
}
