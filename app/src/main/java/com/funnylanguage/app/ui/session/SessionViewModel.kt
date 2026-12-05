package com.funnylanguage.app.ui.session

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.funnylanguage.app.data.progress.ProgressRepository
import com.funnylanguage.app.data.study.StudyRepository
import com.funnylanguage.app.domain.AnswerContext
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.Combo
import com.funnylanguage.app.domain.Question
import com.funnylanguage.app.domain.QuestionKind
import com.funnylanguage.app.domain.QuizGenerator
import com.funnylanguage.app.domain.SessionStep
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

    var state by mutableStateOf<SessionScreenState>(SessionScreenState.Loading)
        private set

    /** Có từ nào đọc thành tiếng được không. */
    var canSpeak by mutableStateOf(false)
        private set

    /** Có từ nào hiện được furigana không. */
    var hasFurigana by mutableStateOf(false)
        private set

    private lateinit var words: Map<String, Word>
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
        state = when (val step = session.current()) {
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
    }

    private fun newQuestion(word: Word): Question? =
        QuizGenerator.generate(word, words.values.toList(), random, usedKinds)?.also {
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

    fun reveal() {
        state = when (val s = state) {
            is SessionScreenState.Preview -> s.copy(revealed = true)
            is SessionScreenState.Recall -> s.copy(revealed = true)
            else -> s
        }
    }

    fun nextPreview() {
        if (state !is SessionScreenState.Preview) return
        run {
            session.nextPreview()
            showCurrent()
        }
    }

    fun markKnown() {
        val s = state as? SessionScreenState.Preview ?: return
        run {
            progress.markKnown(s.word.id)
            session.replaceKnown(deck.replacement(session.newItemIds))
            showCurrent()
        }
    }

    /** Tự chấm flashcard ôn. */
    fun rate(remembered: Boolean) {
        val s = state as? SessionScreenState.Recall ?: return
        if (!s.revealed) return
        run {
            val task = session.answer(remembered)
            progress.recordAnswer(task.itemId, remembered, task.context)
            showCurrent()
        }
    }

    fun choose(index: Int) {
        val s = state as? SessionScreenState.Quiz ?: return
        if (s.selected != null) return
        run {
            val correct = index == s.question.answerIndex
            val inChallenge = s.context == AnswerContext.CHALLENGE
            if (inChallenge) combo = combo.answer(correct) else session.answer(correct)
            progress.recordAnswer(s.word.id, correct, s.context)
            state = s.copy(selected = index, combo = combo.takeIf { inChallenge })
        }
    }

    /** Sang câu kế sau khi đã xem chi tiết. */
    fun next() {
        val s = state as? SessionScreenState.Quiz ?: return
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
                state = SessionScreenState.Quiz(
                    word, question, null, challengeIndex + 1, challenge.size, AnswerContext.CHALLENGE, combo,
                )
                return
            }
            challengeIndex++
        }
        challengeResult = combo
        state = summary()
    }

    fun editMeaning(word: Word, meaningVi: String, meaningEn: String) {
        run {
            study.editMeaning(word.id, meaningVi, meaningEn)
            loadWords()
            val updated = words.getValue(word.id)
            state = when (val s = state) {
                is SessionScreenState.Preview -> s.copy(word = updated)
                is SessionScreenState.Recall -> s.copy(word = updated)
                is SessionScreenState.Quiz -> s.copy(word = updated)
                else -> s
            }
        }
    }
}
