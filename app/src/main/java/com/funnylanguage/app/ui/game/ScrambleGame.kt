package com.funnylanguage.app.ui.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.funnylanguage.app.domain.ChunkedSentence
import com.funnylanguage.app.domain.ScrambleBoard
import com.funnylanguage.app.domain.ScramblePuzzles
import com.funnylanguage.app.domain.ScrambleRules
import kotlin.random.Random

enum class ScramblePhase {
    INTRO,
    PLAYING,
    /** Vừa xếp đúng: đồng hồ dừng, đọc câu rồi tự sang câu sau. */
    SOLVED,
    /** Hết lượt sai của câu: hiện đáp án, bấm để đi tiếp. */
    MISSED,
    OVER,
}

/** Một ván xếp câu: đua với đồng hồ, đúng thì được cộng giờ, sai bị trừ. */
class ScrambleGame(private val sentences: List<ChunkedSentence>, private val random: Random = Random.Default) {
    var phase by mutableStateOf(ScramblePhase.INTRO)
        private set
    var board by mutableStateOf<ScrambleBoard?>(null)
        private set
    var remaining by mutableLongStateOf(ScrambleRules.START_MILLIS)
        private set
    var score by mutableIntStateOf(0)
        private set
    var combo by mutableIntStateOf(0)
        private set
    var bestCombo by mutableIntStateOf(0)
        private set
    var solved by mutableIntStateOf(0)
        private set
    var lastPoints by mutableIntStateOf(0)
        private set
    var lastBonus by mutableLongStateOf(0L)
        private set
    var translationShown by mutableStateOf(false)
        private set
    /** Tăng mỗi lần xếp sai, để màn hình rung khung câu. */
    var mistakes by mutableIntStateOf(0)
        private set
    val missed = mutableStateListOf<ChunkedSentence>()

    private var index = 0
    private var hinted = false
    private val queue = mutableListOf<ChunkedSentence>()

    val golden: Boolean get() = board?.puzzle?.golden == true
    val canHint: Boolean get() = phase == ScramblePhase.PLAYING && !golden

    fun start() {
        remaining = ScrambleRules.START_MILLIS
        score = 0
        combo = 0
        bestCombo = 0
        solved = 0
        index = 0
        missed.clear()
        queue.clear()
        queue += sentences.shuffled(random)
        next()
    }

    fun next() {
        if (queue.isEmpty()) queue += sentences.shuffled(random)
        val sentence = queue.removeAt(ScramblePuzzles.pick(queue, solved))
        val others = sentences.shuffled(random).take(12)
        val puzzle = ScramblePuzzles.build(sentence, others, solved, index, random)
        index++
        hinted = false
        translationShown = puzzle.showTranslation
        board = ScrambleBoard(puzzle)
        phase = ScramblePhase.PLAYING
    }

    fun tick(millis: Long) {
        if (phase != ScramblePhase.PLAYING) return
        spend(millis)
    }

    private fun spend(millis: Long) {
        remaining = (remaining - millis).coerceAtLeast(0)
        if (remaining == 0L) phase = ScramblePhase.OVER
    }

    fun tapPiece(id: Int) {
        val current = board ?: return
        if (phase != ScramblePhase.PLAYING) return
        board = current.place(id)
        if (board!!.full) check()
    }

    fun tapSlot(slot: Int) {
        val current = board ?: return
        if (phase != ScramblePhase.PLAYING) return
        board = current.remove(slot)
    }

    private fun check() {
        val current = board ?: return
        val puzzle = current.puzzle
        if (current.solved) {
            val firstTry = current.attempts == 0 && !hinted
            lastPoints = ScrambleRules.points(puzzle.answer.size, combo, puzzle.golden, firstTry)
            score += lastPoints
            combo = if (firstTry) combo + 1 else 0
            bestCombo = maxOf(bestCombo, combo)
            solved++
            lastBonus = ScrambleRules.bonusMillis(puzzle.answer.size, puzzle.golden)
            remaining = minOf(ScrambleRules.MAX_MILLIS, remaining + lastBonus)
            phase = ScramblePhase.SOLVED
            return
        }
        val checked = current.check()
        board = checked
        combo = 0
        mistakes++
        if (puzzle.golden || checked.attempts >= ScrambleRules.MAX_ATTEMPTS) {
            missed += puzzle.sentence
            phase = ScramblePhase.MISSED
        }
        spend(ScrambleRules.WRONG_MILLIS)
    }

    /** Nghe cả câu: đổi giờ, và câu này không còn tính là đúng ngay lần đầu. */
    fun listen(): Boolean {
        if (!canHint) return false
        hinted = true
        spend(ScrambleRules.LISTEN_MILLIS)
        return true
    }

    /** Đặt sẵn một mảnh đúng. */
    fun revealPiece() {
        val current = board ?: return
        if (!canHint) return
        hinted = true
        board = current.revealNext()
        spend(ScrambleRules.LISTEN_MILLIS)
        if (phase == ScramblePhase.PLAYING && board!!.full) check()
    }

    fun showTranslation() {
        if (translationShown || phase != ScramblePhase.PLAYING) return
        translationShown = true
        spend(ScrambleRules.TRANSLATION_MILLIS)
    }
}
