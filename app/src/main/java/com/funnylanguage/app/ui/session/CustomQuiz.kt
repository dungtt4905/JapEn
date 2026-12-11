package com.funnylanguage.app.ui.session

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.db.CustomQuestionEntity
import com.funnylanguage.app.data.db.ItemProgressEntity
import com.funnylanguage.app.data.progress.ProgressRepository
import com.funnylanguage.app.data.settings.Settings
import com.funnylanguage.app.data.study.CustomRepository
import com.funnylanguage.app.domain.AnswerContext
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.CopyText
import com.funnylanguage.app.domain.GrammarSession
import com.funnylanguage.app.domain.GrammarStep
import com.funnylanguage.app.domain.GrammarTask
import com.funnylanguage.app.domain.Question
import com.funnylanguage.app.domain.QuestionKind
import com.funnylanguage.app.ui.AppCard
import com.funnylanguage.app.ui.FuriganaToggle
import com.funnylanguage.app.ui.LoadingBird
import com.funnylanguage.app.ui.RubyText
import com.funnylanguage.app.ui.StarButton
import com.funnylanguage.app.ui.UnstarPrompt
import com.funnylanguage.app.ui.StudyingEffect
import com.funnylanguage.app.ui.scene
import kotlin.random.Random
import kotlinx.coroutines.launch

sealed interface CustomQuizState {
    data object Loading : CustomQuizState

    data class Ask(
        val question: Question,
        val source: CustomQuestionEntity,
        val selected: Int?,
        val position: Int,
        val total: Int,
        val context: AnswerContext,
        /** Đã bấm "Mình đoán thôi". */
        val guessed: Boolean = false,
    ) : CustomQuizState

    data class Summary(val correct: Int, val wrong: Int, val nothingToStudy: Boolean) : CustomQuizState
}

/** Buổi quiz của một chủ đề tự import: câu hỏi → làm lại câu sai một lượt. */
class CustomQuizViewModel(
    private val custom: CustomRepository,
    private val progress: ProgressRepository,
    private val topicId: String,
    private val extra: Boolean,
    private val random: Random = Random.Default,
) : ViewModel() {
    /** Câu hiện tại của buổi; [state] có thể đang là một câu cũ được lùi lại xem. */
    private var live by mutableStateOf<CustomQuizState>(CustomQuizState.Loading)
    private val trail = Trail<CustomQuizState>()

    val state: CustomQuizState get() = trail.viewing ?: live

    /** Đang xem lại một câu đã qua. */
    val reviewing: Boolean get() = trail.viewing != null
    val canGoBack: Boolean get() = trail.canGoBack
    val finished: Boolean get() = live is CustomQuizState.Summary

    fun back() = trail.back()

    fun forward() = trail.forward()

    /** Chủ đề có câu dùng furigana thì mới hiện nút bật tắt. */
    var hasFurigana by mutableStateOf(false)
        private set

    private lateinit var questions: Map<String, CustomQuestionEntity>
    private lateinit var session: GrammarSession
    private var answered: Pair<GrammarTask, ItemProgressEntity?>? = null
    private var empty = false
    private var busy = false

    init {
        run {
            val all = custom.questions(topicId)
            questions = all.associateBy { it.id }
            hasFurigana = all.any { q -> (q.options + q.prompt + q.context.orEmpty()).any { '{' in it } }
            val plan = custom.quizPlan(topicId, extra)
            val shuffled = plan.copy(tasks = plan.tasks.shuffled(random))
            empty = shuffled.isEmpty
            session = GrammarSession(shuffled) { it.questionId }
            showCurrent()
        }
    }

    private fun run(block: suspend () -> Unit) {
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

    private fun showCurrent() {
        val next = when (val step = session.current()) {
            is GrammarStep.Ask -> {
                val source = questions.getValue(step.task.questionId)
                // Đảo thứ tự đáp án để không nhớ theo vị trí trong file.
                val order = source.options.indices.shuffled(random)
                val question = Question(
                    source.id, QuestionKind.CUSTOM, source.prompt, order.map { source.options[it] },
                    order.indexOf(source.answerIndex), context = source.context,
                )
                CustomQuizState.Ask(question, source, null, step.position, step.total, step.task.context)
            }

            // Buổi quiz không có bài học.
            is GrammarStep.Lesson, GrammarStep.Done ->
                CustomQuizState.Summary(session.correctCount, session.wrongCount, empty)
        }
        val old = live
        if (old is CustomQuizState.Ask) trail.add(old)
        live = next
    }

    fun choose(index: Int) {
        if (reviewing) return
        val s = live as? CustomQuizState.Ask ?: return
        if (s.selected != null) return
        run {
            val correct = index == s.question.answerIndex
            val task = session.answer(correct)
            answered = task to progress.recordAnswer(task.itemId, correct, task.context)
            live = s.copy(selected = index)
        }
    }

    /** "Mình đoán thôi" sau khi trả lời đúng. */
    fun guess() {
        if (reviewing) return
        val s = live as? CustomQuizState.Ask ?: return
        val (task, before) = answered ?: return
        if (s.selected != s.question.answerIndex || s.guessed) return
        run {
            session.guessed(task)
            progress.recordGuess(task.itemId, before)
            live = s.copy(guessed = true)
        }
    }

    fun next() {
        if (reviewing) return
        val s = live as? CustomQuizState.Ask ?: return
        if (s.selected == null) return
        run { showCurrent() }
    }
}

@Composable
fun CustomQuizRoute(container: AppContainer, topicId: String, extra: Boolean, onClose: () -> Unit) {
    val model: CustomQuizViewModel = viewModel(
        factory = viewModelFactory {
            initializer { CustomQuizViewModel(container.custom, container.progress, topicId, extra) }
        }
    )
    val settings by container.settings.settings.collectAsState(Settings())
    val furigana = settings.showFurigana
    val scope = rememberCoroutineScope()
    val state = model.state

    val step = when (state) {
        is CustomQuizState.Ask -> "a${state.position}"
        is CustomQuizState.Summary -> "s"
        CustomQuizState.Loading -> "w"
    }
    StudyingEffect(container, active = state !is CustomQuizState.Summary)
    SessionScaffold(
        step = step,
        finished = model.finished,
        onClose = onClose,
        onBack = model::back.takeIf { model.canGoBack },
        scene = Area.CUSTOM.scene,
        topEnd = {
            if (model.hasFurigana) {
                FuriganaToggle(furigana) { scope.launch { container.settings.setShowFurigana(it) } }
            }
        },
        bottom = when {
            model.reviewing -> {
                { Primary("Tiếp theo", model::forward) }
            }

            state is CustomQuizState.Ask && state.selected != null -> {
                { Primary("Tiếp theo", model::next) }
            }

            else -> null
        },
        star = (state as? CustomQuizState.Ask)?.question?.itemId?.let { id ->
            { alone -> StarButton(id, container.progress, alone) }
        },
    ) { copy ->
        when (state) {
            CustomQuizState.Loading -> LoadingBird(Modifier.fillMaxWidth())

            is CustomQuizState.Ask -> {
                val title = if (state.context == AnswerContext.RETRY) "Làm lại" else "Câu hỏi"
                Header(title, state.position, state.total)
                QuestionBody(state.question, state.selected, furigana, onChoose = model::choose)
                val selected = state.selected
                if (selected != null) {
                    Verdict(selected == state.question.answerIndex, state.guessed, model::guess.takeUnless { model.reviewing })
                }
                UnstarPrompt(state.question.itemId, container.progress)
                CopyButton { copy(CopyText.build(state.question, state.selected)) }
                if (selected != null) {
                    val details = listOf(
                        "Giải thích" to state.source.explanation,
                        "Cấu trúc" to state.source.structure,
                        "Lưu ý" to state.source.note,
                    ).filter { it.second.isNotBlank() }
                    if (details.isNotEmpty()) {
                        AppCard(tree = 4) {
                            details.forEach { (label, text) ->
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                RubyText(text, furigana, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
                ReportButton(state.question.itemId, "Báo nghi sai câu hỏi này", container.study)
            }

            is CustomQuizState.Summary -> {
                SummaryCard(
                    if (state.nothingToStudy) "Không còn câu nào cho buổi này" else "Hoàn thành",
                    if (state.nothingToStudy) null else state.correct,
                    state.wrong,
                )
                OutlinedButton(
                    onClose,
                    Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = MaterialTheme.shapes.medium,
                ) { Text("Xong") }
            }
        }
    }
}
