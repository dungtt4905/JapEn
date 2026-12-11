package com.funnylanguage.app.ui.session

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.db.ItemProgressEntity
import com.funnylanguage.app.data.progress.ProgressRepository
import com.funnylanguage.app.data.study.KanjiRepository
import com.funnylanguage.app.data.study.StudyRepository
import com.funnylanguage.app.domain.AnswerContext
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.CopyText
import com.funnylanguage.app.domain.Kanji
import com.funnylanguage.app.domain.KanjiQuiz
import com.funnylanguage.app.domain.Question
import com.funnylanguage.app.domain.QuestionKind
import com.funnylanguage.app.domain.SessionStep
import com.funnylanguage.app.domain.SessionTask
import com.funnylanguage.app.domain.TaskMode
import com.funnylanguage.app.domain.VocabSession
import com.funnylanguage.app.domain.Word
import com.funnylanguage.app.ui.KanjiDetail
import com.funnylanguage.app.ui.LoadingBird
import com.funnylanguage.app.ui.StarButton
import com.funnylanguage.app.ui.StudyingEffect
import com.funnylanguage.app.ui.UnstarPrompt
import com.funnylanguage.app.ui.accent
import com.funnylanguage.app.ui.japaneseStyle
import com.funnylanguage.app.ui.scene
import com.funnylanguage.app.ui.wordsWith
import kotlin.random.Random
import kotlinx.coroutines.launch

sealed interface KanjiScreenState {
    data object Loading : KanjiScreenState

    /** Flashcard: chữ mới ([review] sai) hoặc chữ ôn, người học tự chấm. */
    data class Card(
        val kanji: Kanji,
        val review: Boolean,
        val position: Int,
        val total: Int,
        val revealed: Boolean,
    ) : KanjiScreenState

    data class Quiz(
        val kanji: Kanji,
        val question: Question,
        val selected: Int?,
        val position: Int,
        val total: Int,
        val context: AnswerContext,
        /** Đã bấm "Mình đoán thôi". */
        val guessed: Boolean = false,
    ) : KanjiScreenState

    data class Summary(val correct: Int, val wrong: Int, val nothingToStudy: Boolean) : KanjiScreenState
}

/** Phiên chiết tự: cùng trình tự với phiên từ vựng ([VocabSession]), không có Thử thách. */
class KanjiViewModel(
    private val repository: KanjiRepository,
    private val study: StudyRepository,
    private val progress: ProgressRepository,
    private val extra: Boolean,
    private val random: Random = Random.Default,
) : ViewModel() {
    private var live by mutableStateOf<KanjiScreenState>(KanjiScreenState.Loading)
    private val trail = Trail<KanjiScreenState>()

    val state: KanjiScreenState get() = trail.viewing ?: live
    val reviewing: Boolean get() = trail.viewing != null
    val canGoBack: Boolean get() = trail.canGoBack
    val finished: Boolean get() = live is KanjiScreenState.Summary

    /** Từ vựng tiếng Nhật, để hiện các từ có chữ đang học. */
    var words by mutableStateOf<List<Word>>(emptyList())
        private set

    private var all = emptyMap<String, Kanji>()
    private lateinit var session: VocabSession
    private val familiar = HashMap<String, Int>()
    private val usedKinds = mutableMapOf<QuestionKind, Int>()
    private var nothingToStudy = false

    /** Câu vừa trả lời, đủ để tính lại nếu người học nhận là đoán. */
    private var answered: Pair<SessionTask, ItemProgressEntity?>? = null

    /** Chặn bấm đúp trong lúc đang ghi database. */
    private var busy = false

    init {
        run {
            all = repository.all().associateBy { it.id }
            words = study.words(Area.JA)
            val plan = repository.plan(extra)
            session = VocabSession(plan.newIds, plan.reviewIds, random)
            familiar.putAll(repository.familiarity())
            (plan.newIds + plan.reviewIds).forEach { familiar[it] = 0 }
            nothingToStudy = plan.newIds.isEmpty() && plan.reviewIds.isEmpty()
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

    private fun move(next: KanjiScreenState) {
        val old = live
        if (old !is KanjiScreenState.Loading && old !is KanjiScreenState.Summary) trail.add(old)
        live = next
    }

    private suspend fun showCurrent() {
        val next = when (val step = session.current()) {
            is SessionStep.Preview ->
                KanjiScreenState.Card(all.getValue(step.itemId), false, step.position, step.total, false)

            is SessionStep.Task -> {
                val kanji = all.getValue(step.task.itemId)
                val question = if (step.task.mode == TaskMode.QUIZ) newQuestion(kanji) else null
                if (question == null) {
                    KanjiScreenState.Card(kanji, true, step.position, step.total, false)
                } else {
                    KanjiScreenState.Quiz(kanji, question, null, step.position, step.total, step.task.context)
                }
            }

            SessionStep.Done -> {
                // Phiên rỗng chỉ tính là hoàn thành nếu hôm nay đã thật sự trả lời, như phiên từ vựng.
                if (!nothingToStudy || repository.answeredToday()) repository.completeSession()
                KanjiScreenState.Summary(session.correctCount, session.wrongCount, nothingToStudy)
            }
        }
        move(next)
    }

    private fun newQuestion(kanji: Kanji): Question? =
        KanjiQuiz.generate(kanji, all.values.filter { it.level == kanji.level }, random, usedKinds, familiar)?.also {
            usedKinds.merge(it.kind, 1, Int::plus)
        }

    fun back() = trail.back()

    fun forward() = trail.forward()

    fun flip() {
        val s = state as? KanjiScreenState.Card ?: return
        val turned = s.copy(revealed = !s.revealed)
        if (reviewing) trail.amend(turned) else live = turned
    }

    fun nextPreview() {
        if (reviewing || (live as? KanjiScreenState.Card)?.review != false) return
        run {
            session.nextPreview()
            showCurrent()
        }
    }

    fun markKnown() {
        if (reviewing) return
        val s = live as? KanjiScreenState.Card ?: return
        if (s.review) return
        run {
            progress.markKnown(s.kanji.id)
            val replacement = repository.replacement(session.newItemIds)
            replacement?.let { familiar[it] = 0 }
            session.replaceKnown(replacement)
            showCurrent()
        }
    }

    /** Tự chấm flashcard ôn. */
    fun rate(remembered: Boolean) {
        if (reviewing) return
        val s = live as? KanjiScreenState.Card ?: return
        if (!s.review || !s.revealed) return
        run {
            val task = session.answer(remembered)
            progress.recordAnswer(task.itemId, remembered, task.context)
            showCurrent()
        }
    }

    fun choose(index: Int) {
        if (reviewing) return
        val s = live as? KanjiScreenState.Quiz ?: return
        if (s.selected != null) return
        run {
            val correct = index == s.question.answerIndex
            val task = session.answer(correct)
            answered = task to progress.recordAnswer(s.kanji.id, correct, s.context)
            live = s.copy(selected = index)
        }
    }

    /** "Mình đoán thôi" sau khi trả lời đúng. */
    fun guess() {
        if (reviewing) return
        val s = live as? KanjiScreenState.Quiz ?: return
        val (task, before) = answered ?: return
        if (s.selected != s.question.answerIndex || s.guessed) return
        run {
            session.guessed(task)
            progress.recordGuess(s.kanji.id, before)
            live = s.copy(guessed = true)
        }
    }

    fun next() {
        if (reviewing) return
        val s = live as? KanjiScreenState.Quiz ?: return
        if (s.selected == null) return
        run { showCurrent() }
    }
}

@Composable
fun KanjiRoute(container: AppContainer, extra: Boolean, onClose: () -> Unit) {
    val model: KanjiViewModel = viewModel(
        factory = viewModelFactory {
            initializer { KanjiViewModel(container.kanji, container.study, container.progress, extra) }
        }
    )
    val state = model.state
    val step = when (state) {
        is KanjiScreenState.Card -> "c${state.review}${state.kanji.id}"
        is KanjiScreenState.Quiz -> "q${state.context}${state.position}"
        is KanjiScreenState.Summary -> "s"
        KanjiScreenState.Loading -> "l"
    }
    StudyingEffect(container, active = state !is KanjiScreenState.Summary)

    SessionScaffold(
        step = step,
        finished = model.finished,
        onClose = onClose,
        scene = Area.JA.scene,
        onBack = model::back.takeIf { model.canGoBack },
        topEnd = {},
        bottom = bottomActions(state, model),
        star = when (state) {
            is KanjiScreenState.Card -> state.kanji.id
            is KanjiScreenState.Quiz -> state.kanji.id
            KanjiScreenState.Loading, is KanjiScreenState.Summary -> null
        }?.let { id -> { alone -> StarButton(id, container.progress, alone) } },
    ) { copy ->
        when (state) {
            KanjiScreenState.Loading -> LoadingBird(Modifier.fillMaxWidth())

            is KanjiScreenState.Card -> {
                Header(if (state.review) "Ôn bằng flashcard" else "Chữ mới", state.position, state.total)
                if (state.review) UnstarPrompt(state.kanji.id, container.progress)
                Box(
                    Modifier.fillMaxWidth().clickable(
                        interactionSource = null,
                        indication = null,
                        onClickLabel = "Lật thẻ",
                        onClick = model::flip,
                    )
                ) {
                    if (state.revealed) {
                        KanjiDetail(state.kanji, wordsWith(state.kanji, model.words), container.speaker)
                    } else {
                        KanjiFront(state.kanji)
                    }
                }
                CopyButton { copy(CopyText.kanji(state.kanji, state.revealed)) }
                ReportButton(state.kanji.id, "Báo nghi sai chữ này", container.study)
            }

            is KanjiScreenState.Quiz -> {
                val title = if (state.context == AnswerContext.RETRY) "Làm lại" else "Câu hỏi"
                Header(title, state.position, state.total)
                QuestionBody(state.question, state.selected, showFurigana = false, onChoose = model::choose)
                if (state.selected != null) {
                    Verdict(
                        state.selected == state.question.answerIndex,
                        state.guessed,
                        model::guess.takeUnless { model.reviewing },
                    )
                }
                UnstarPrompt(state.kanji.id, container.progress)
                if (state.selected != null) {
                    KanjiDetail(state.kanji, wordsWith(state.kanji, model.words), container.speaker)
                }
                CopyButton { copy(CopyText.build(state.question, state.selected)) }
                ReportButton(state.kanji.id, "Báo nghi sai chữ này", container.study)
            }

            is KanjiScreenState.Summary -> {
                SummaryCard(
                    if (state.nothingToStudy) "Không còn chữ nào cho phiên này" else "Hoàn thành phiên",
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

private fun bottomActions(state: KanjiScreenState, model: KanjiViewModel): (@Composable () -> Unit)? =
    if (model.reviewing) {
        { Primary("Tiếp theo", model::forward) }
    } else when (state) {
        is KanjiScreenState.Card -> {
            {
                when {
                    !state.review -> TwoButtons("Biết rồi", model::markKnown) {
                        if (state.revealed) Primary("Tiếp theo", model::nextPreview, it)
                        else Primary("Lật thẻ", model::flip, it)
                    }

                    state.revealed -> TwoButtons("Chưa nhớ", { model.rate(false) }) {
                        Primary("Nhớ", { model.rate(true) }, it)
                    }

                    else -> Primary("Lật thẻ", model::flip)
                }
            }
        }

        is KanjiScreenState.Quiz -> if (state.selected == null) null else {
            { Primary("Tiếp theo", model::next) }
        }

        KanjiScreenState.Loading, is KanjiScreenState.Summary -> null
    }

/** Mặt trước chỉ có chữ, để người học tự nhớ âm Hán Việt, nghĩa và mẹo. */
@Composable
private fun KanjiFront(kanji: Kanji) {
    val accent = Area.JA.accent
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = accent.soft, contentColor = accent.onSoft),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(5.dp, com.funnylanguage.app.ui.LocalExtraColors.current.scenery.wood),
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = 280.dp), contentAlignment = Alignment.Center) {
            Text(
                kanji.char,
                style = japaneseStyle(MaterialTheme.typography.displayLarge).copy(fontSize = 120.sp, lineHeight = 140.sp),
                textAlign = TextAlign.Center,
            )
        }
    }
}
