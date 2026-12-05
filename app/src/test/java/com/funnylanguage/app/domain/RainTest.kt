package com.funnylanguage.app.domain

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RainTest {
    private val question = RainQuestion("j:a", "kinh tế", "kinh tế", listOf("経済", "政治", "社会", "文化"), 0)

    private fun RainGame.run(seconds: Float): List<RainEvent> {
        val events = mutableListOf<RainEvent>()
        var t = 0f
        while (t < seconds) {
            events += update(1 / 60f)
            t += 1 / 60f
        }
        return events
    }

    @Test
    fun meaningFallsAtConstantSpeed() {
        val game = RainGame(listOf(question), Random(1))
        game.run(RainRules.FALL_TIME / 2)
        assertEquals(0.5f, game.fall, 0.01f)
        // Lượt sau rơi cùng tốc độ, không nhanh dần.
        game.choose(0)
        game.run(RainRules.SHOW_CORRECT + 0.05f)
        game.run(RainRules.FALL_TIME / 2)
        assertEquals(0.5f, game.fall, 0.02f)
    }

    @Test
    fun correctTapScoresMoreWhenEarlier() {
        val early = RainGame(listOf(question), Random(1))
        early.run(0.5f)
        assertEquals(RainEvent.Correct, early.choose(0))
        val late = RainGame(listOf(question), Random(1))
        late.run(6f)
        late.choose(0)
        assertTrue(early.points > late.points)
        assertEquals(RainRules.HEARTS, early.hearts)
        assertEquals(1, early.combo)
    }

    @Test
    fun wrongTapCostsHeartAndIgnoresSecondTap() {
        val game = RainGame(listOf(question), Random(1))
        assertEquals(RainEvent.Wrong, game.choose(2))
        assertNull(game.choose(0))
        assertEquals(RainRules.HEARTS - 1, game.hearts)
        assertEquals(0, game.points)
        assertEquals(RainPhase.REVEAL, game.phase)
    }

    @Test
    fun hittingGroundCostsHeart() {
        val game = RainGame(listOf(question), Random(1))
        val events = game.run(RainRules.FALL_TIME + 0.1f)
        assertTrue(RainEvent.Missed in events)
        assertEquals(RainRules.HEARTS - 1, game.hearts)
        assertNull(game.chosen)
        assertFalse(game.answers.single().second)
    }

    @Test
    fun gameEndsWhenHeartsRunOut() {
        val game = RainGame(listOf(question), Random(1))
        repeat(RainRules.HEARTS) {
            game.choose(1)
            game.run(RainRules.SHOW_WRONG + 0.05f)
        }
        assertEquals(RainPhase.OVER, game.phase)
        assertEquals(RainRules.HEARTS, game.answers.size)
    }

    @Test
    fun comboRaisesMultiplier() {
        assertEquals(1, RainRules.multiplier(2))
        assertEquals(2, RainRules.multiplier(3))
        assertEquals(RainRules.MAX_MULTIPLIER, RainRules.multiplier(100))
        val game = RainGame(listOf(question), Random(1))
        repeat(4) {
            game.choose(0)
            game.run(RainRules.SHOW_CORRECT + 0.05f)
        }
        assertEquals(4, game.combo)
        assertEquals(4, game.bestCombo)
    }

    @Test
    fun questionsHaveFourDistinctWordsWithDifferentMeanings() {
        val words = listOf(
            Word("j:1", "経済", "けいざい", "n", null, "kinh tế", "economy", emptyList()),
            Word("j:2", "政治", "せいじ", "n", null, "chính trị", "politics", emptyList()),
            Word("j:3", "社会", "しゃかい", "n", null, "xã hội, cộng đồng", "society", emptyList()),
            Word("j:4", "文化", "ぶんか", "n", null, "văn hoá", "culture", emptyList()),
            Word("j:5", "走る", "はしる", "v", null, "chạy (bộ)", "to run", emptyList()),
        )
        val questions = RainQuestions.build(words, words, Random(5))
        assertEquals(5, questions.size)
        questions.forEach { q ->
            assertEquals(RainQuestions.OPTIONS, q.options.toSet().size)
            val word = words.first { it.id == q.itemId }
            assertEquals(word.ruby, q.word)
        }
        assertEquals("xã hội, cộng đồng", RainQuestions.shortMeaning("xã hội, cộng đồng, tập thể"))
        assertEquals("chạy", RainQuestions.shortMeaning("chạy (bộ)"))
    }

    private val withReading = question.copy(readings = listOf("けいさい", "けいざい", "けざい", "けいざつ"), readingAnswer = 1)

    @Test
    fun correctKanjiStopsFallAndAsksReading() {
        val game = RainGame(listOf(withReading), Random(1))
        game.run(1f)
        assertEquals(RainEvent.Correct, game.choose(0))
        assertEquals(RainPhase.READING, game.phase)
        val fall = game.fall
        game.run(10f)
        assertEquals(fall, game.fall, 0f)
        assertEquals(RainRules.HEARTS, game.hearts)
        val before = game.points
        assertEquals(RainEvent.ReadingCorrect, game.choose(1))
        assertTrue(game.points > before)
        assertTrue(game.success)
        assertTrue(game.answers.single().second)
    }

    @Test
    fun wrongReadingBreaksComboButKeepsHearts() {
        val game = RainGame(listOf(withReading), Random(1))
        game.choose(0)
        assertEquals(RainEvent.ReadingWrong, game.choose(0))
        assertEquals(RainRules.HEARTS, game.hearts)
        assertEquals(0, game.combo)
        assertFalse(game.answers.single().second)
        assertTrue(game.askedReading)
        game.run(RainRules.SHOW_READING_WRONG + 0.05f)
        assertEquals(RainPhase.FALLING, game.phase)
        assertFalse(game.askedReading)
    }

    @Test
    fun readingDistractorsLookPlausible() {
        val wrong = RainReadings.distractors("経済", "けいざい", emptyList(), Random(3))
        assertEquals(3, wrong.size)
        assertFalse("けいざい" in wrong)
        assertEquals(3, wrong.toSet().size)
        // Giữ okurigana: chỉ đổi phần kanji.
        repeat(20) { seed ->
            RainReadings.distractors("固まる", "かたまる", emptyList(), Random(seed)).forEach {
                assertTrue(it, it.endsWith("まる"))
            }
        }
        assertTrue("こう" in RainReadings.mutations("こ"))
        assertTrue("さ" in RainReadings.mutations("ざ"))
    }

    @Test
    fun japaneseQuestionsCarryReadings() {
        val words = listOf(
            Word("j:1", "経済", "けいざい", "n", null, "kinh tế", "economy", emptyList()),
            Word("j:2", "政治", "せいじ", "n", null, "chính trị", "politics", emptyList()),
            Word("j:3", "社会", "しゃかい", "n", null, "xã hội", "society", emptyList()),
            Word("j:4", "ごみ", "ごみ", "n", null, "rác", "trash", emptyList()),
        )
        val questions = RainQuestions.build(words, words, Random(2))
        questions.forEach { q ->
            if (q.itemId == "j:4") {
                assertNull(q.readings)
            } else {
                val word = words.first { it.id == q.itemId }
                assertEquals(word.kana, q.reading)
                assertEquals(4, q.readings!!.toSet().size)
            }
        }
    }
}
