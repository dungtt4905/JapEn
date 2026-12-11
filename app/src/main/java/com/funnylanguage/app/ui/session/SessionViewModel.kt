package com.funnylanguage.app.ui.session

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.funnylanguage.app.data.db.ItemProgressEntity
import com.funnylanguage.app.data.progress.ProgressRepository
import com.funnylanguage.app.data.study.StudyRepository
import com.funnylanguage.app.domain.AnswerContext
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.Combo
import com.funnylanguage.app.domain.Question
import com.funnylanguage.app.domain.QuestionKind
import com.funnylanguage.app.domain.QuizGenerator
import com.funnylanguage.app.domain.SessionStep
import com.funnylanguage.app.domain.SessionTask
import com.funnylanguage.app.domain.TaskMode
import com.funnylanguage.app.domain.VocabSession
import com.funnylanguage.app.domain.Word
import kotlin.random.Random
import kotlinx.coroutines.launch

sealed interface SessionScreenState {
    data object Loading : SessionScreenState

    /** Flashcard từ mới. */
    data class Preview(val word: Word, val position: Int, val total: Int, val revealed: Boolean) : SessionScreenState

    /** Flashcard ôn, người học tự chấm. */
    data class Recall(val word: Word, val position: Int, val total: Int, val revealed: Boolean) : SessionScreenState

    data class Quiz(
        val word: Word,
        val question: Question,
        val selected: Int?,
        val position: Int,
        val total: Int,
        val context: AnswerContext,
        val combo: Combo?,
        /** Đã bấm "Mình đoán thôi". */
        val guessed: Boolean = false,
    ) : SessionScreenState

    data class Summary(
        val correct: Int,
        val wrong: Int,
        val challengeSize: Int,
        val challengeResult: Combo?,
        val nothingToStudy: Boolean,
    ) : SessionScreenState
}

class SessionViewModel(
    private val deck: VocabDeck,
    private val study: StudyRepository,
    private val progress: ProgressRepository,
    private val extra: Boolean,
    private val random: Random = Random.Default,
) : ViewModel() {
    /** Phiên của một khu dựng sẵn. */
    constructor(
        study: StudyRepository,
        progress: ProgressRepository,
        area: Area,
        extra: Boolean,
        random: Random = Random.Default,
        onComplete: suspend () -> Unit = { study.completeVocabSession(area) },
    ) : this(AreaDeck(study, area, onComplete), study, progress, extra, random)

    /** Bước hiện tại của phiên; [state] có thể đang là một bước cũ được lùi lại xem. */
    private var live by mutableStateOf<SessionScreenState>(SessionScreenState.Loading)
    private val trail = Trail<SessionScreenState>()

    val state: SessionScreenState get() = trail.viewing ?: live

    /** Đang xem lại một thẻ hoặc câu đã qua. */
    val reviewing: Boolean get() = trail.viewing != null
    val canGoBack: Boolean get() = trail.canGoBack
    val finished: Boolean get() = live is SessionScreenState.Summary

    fun back() = trail.back()

    fun forward() = trail.forward()

    /** Sang bước mới, cất bước vừa học vào lịch sử. */
    private fun move(next: SessionScreenState) {
        val old = live
        if (old !is SessionScreenState.Loading && old !is SessionScreenState.Summary) trail.add(old)
        live = next
    }

    /** Có từ nào đọc thành tiếng được không. */
    var canSpeak by mutableStateOf(false)
        private set

    /** Có từ nào hiện được furigana không. */
    var hasFurigana by mutableStateOf(false)
        private set

    private lateinit var words: Map<String, Word>

    /** Độ quen của các từ đã gặp, để đáp án nhiễu không phải toàn từ lạ. */
    private val familiar = HashMap<String, Int>()

    /** Câu vừa trả lời, đủ để tính lại nếu người học nhận là đoán. */
    private var answered: Answered? = null

    private class Answered(val task: SessionTask?, val before: ItemProgressEntity?, val combo: Combo)
    private lateinit var session: VocabSession
    private val usedKinds = mutableMapOf<QuestionKind, Int>()
    private var nothingToStudy = false

    private var challenge = emptyList<String>()
    private var challengeIndex = -1
    private var combo = Combo()
    private var challengeResult: Combo? = null

    /** Chặn bấm đúp trong lúc đang ghi database. */
    private var busy = false

    init {
        run {
            loadWords()
            val plan = deck.plan(extra)
            session = VocabSession(plan.newIds, plan.reviewIds, random)
            familiar.putAll(deck.familiarity())
            (plan.newIds + plan.reviewIds).forEach { familiar[it] = 0 }
            nothingToStudy = plan.newIds.isEmpty() && plan.reviewIds.isEmpty()
            showCurrent()
        }
    }

    private suspend fun loadWords() {
        words = deck.words().associateBy { it.id }
        canSpeak = words.values.any { it.speech != null }
        hasFurigana = words.values.any { word ->
            word.kana != null || word.examples.any { '{' in it.text }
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

    private suspend fun showCurrent() {
        val next = when (val step = session.current()) {
            is SessionStep.Preview ->
                SessionScreenState.Preview(words.getValue(step.itemId), step.position, step.total, false)

            is SessionStep.Task -> {
                val word = words.getValue(step.task.itemId)
                val question = if (step.task.mode == TaskMode.QUIZ) newQuestion(word) else null
                if (question == null) {
                    SessionScreenState.Recall(word, step.position, step.total, false)
                } else {
                    SessionScreenState.Quiz(
                        word, question, null, step.position, step.total, step.task.context, null,
                    )
                }
            }

            SessionStep.Done -> finishSession()
        }
        move(next)
    }

    private fun newQuestion(word: Word): Question? =
        QuizGenerator.generate(word, words.values.toList(), random, usedKinds, familiar)?.also {
            usedKinds.merge(it.kind, 1, Int::plus)
        }

    private suspend fun finishSession(): SessionScreenState.Summary {
        // Phiên rỗng chỉ tính là hoàn thành nếu hôm nay đã thật sự trả lời (ví dụ app bị đóng lúc làm lại).
        if (!nothingToStudy || deck.answeredToday()) deck.complete()
        challenge = if (nothingToStudy) emptyList() else deck.challengeWords()
        return summary()
    }

    private fun summary() = SessionScreenState.Summary(
        session.correctCount, session.wrongCount,
        if (challengeResult == null) challenge.size else 0, challengeResult, nothingToStudy,
    )

    /** Lật thẻ qua lại giữa mặt trước và mặt sau. */
    fun flip() {
        val turned = when (val s = state) {
            is SessionScreenState.Preview -> s.copy(revealed = !s.revealed)
            is SessionScreenState.Recall -> s.copy(revealed = !s.revealed)
            else -> return
        }
        if (reviewing) trail.amend(turned) else live = turned
    }

    fun reveal() {
        val s = state
        if (s is SessionScreenState.Preview && !s.revealed || s is SessionScreenState.Recall && !s.revealed) flip()
    }

    fun nextPreview() {
        if (reviewing || live !is SessionScreenState.Preview) return
        run {
            session.nextPreview()
            showCurrent()
        }
    }

    fun markKnown() {
        if (reviewing) return
        val s = live as? SessionScreenState.Preview ?: return
        run {
            progress.markKnown(s.word.id)
            val replacement = deck.replacement(session.newItemIds)
            replacement?.let { familiar[it] = 0 }
            familiar[s.word.id] = 0
            session.replaceKnown(replacement)
            showCurrent()
        }
    }

    /** Tự chấm flashcard ôn. */
    fun rate(remembered: Boolean) {
        if (reviewing) return
        val s = live as? SessionScreenState.Recall ?: return
        if (!s.revealed) return
        run {
            val task = session.answer(remembered)
            progress.recordAnswer(task.itemId, remembered, task.context)
            showCurrent()
        }
    }

    fun choose(index: Int) {
        if (reviewing) return
        val s = live as? SessionScreenState.Quiz ?: return
        if (s.selected != null) return
        run {
            val correct = index == s.question.answerIndex
            val inChallenge = s.context == AnswerContext.CHALLENGE
            val comboBefore = combo
            var task: SessionTask? = null
            if (inChallenge) combo = combo.answer(correct) else task = session.answer(correct)
            val before = progress.recordAnswer(s.word.id, correct, s.context)
            answered = Answered(task, before, comboBefore)
            live = s.copy(selected = index, combo = combo.takeIf { inChallenge })
        }
    }

    /** "Mình đoán thôi" sau khi trả lời đúng. */
    fun guess() {
        if (reviewing) return
        val s = live as? SessionScreenState.Quiz ?: return
        val last = answered ?: return
        if (s.selected != s.question.answerIndex || s.guessed) return
        run {
            val inChallenge = s.context == AnswerContext.CHALLENGE
            last.task?.let(session::guessed)
            if (inChallenge) combo = last.combo.answer(false)
            progress.recordGuess(s.word.id, last.before)
            live = s.copy(guessed = true, combo = combo.takeIf { inChallenge })
        }
    }

    /** Sang câu kế sau khi đã xem chi tiết. */
    fun next() {
        if (reviewing) return
        val s = live as? SessionScreenState.Quiz ?: return
        if (s.selected == null) return
        run {
            if (s.context == AnswerContext.CHALLENGE) showChallenge() else showCurrent()
        }
    }

    fun startChallenge() {
        if (challenge.isEmpty() || challengeResult != null) return
        run {
            challengeIndex = -1
            combo = Combo()
            showChallenge()
        }
    }

    private fun showChallenge() {
        challengeIndex++
        while (challengeIndex < challenge.size) {
            val word = words.getValue(challenge[challengeIndex])
            val question = newQuestion(word)
            if (question != null) {
                move(
                    SessionScreenState.Quiz(
                        word, question, null, challengeIndex + 1, challenge.size, AnswerContext.CHALLENGE, combo,
                    )
                )
                return
            }
            challengeIndex++
        }
        challengeResult = combo
        move(summary())
    }

    fun editMeaning(word: Word, meaningVi: String, meaningEn: String) {
        run {
            study.editMeaning(word.id, meaningVi, meaningEn)
            loadWords()
            val updated = words.getValue(word.id)
            val refresh = { s: SessionScreenState ->
                when {
                    s is SessionScreenState.Preview && s.word.id == word.id -> s.copy(word = updated)
                    s is SessionScreenState.Recall && s.word.id == word.id -> s.copy(word = updated)
                    s is SessionScreenState.Quiz && s.word.id == word.id -> s.copy(word = updated)
                    else -> s
                }
            }
            trail.updateAll(refresh)
            live = refresh(live)
        }
    }
}
