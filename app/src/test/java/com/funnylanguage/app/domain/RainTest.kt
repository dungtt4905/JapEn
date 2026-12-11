package com.funnylanguage.app.domain

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RainTest {
    private val part5 = Part5.parse(java.io.File("src/main/assets/content/en/part5.json").readText())

    @Test
    fun part5FileHoldsTenFullTests() {
        assertEquals(300, part5.size)
        assertEquals(300, part5.map { it.id }.toSet().size)
        assertEquals((1..10).associateWith { 30 }, part5.groupingBy { it.test }.eachCount())
        for (q in part5) {
            assertEquals(q.id, 4, q.options.toSet().size)
            assertTrue(q.id, q.answer in 0..3)
            assertEquals(q.id, 2, q.prompt.split("_____").size)
            assertTrue(q.id, q.explanation.isNotBlank())
        }
    }

    @Test
    fun part5ExplanationSplitsIntoSections() {
        val all = part5.associate { it.id to Part5Explanation.of(it.kind, it.explanation) }
        // Chỉ một câu trong tài liệu để trống phần dịch.
        assertEquals(listOf("p5-t4-q19"), all.filterValues { it.translation.isEmpty() }.keys.toList())
        assertEquals(2, all.values.count { it.note.isNotEmpty() })
        for ((id, e) in all) {
            val body = listOf(e.reason, e.translation) + e.vocabulary.map { it.meaning }
            assertTrue(id, body.none { "Giải thích:" in it || "Dịch:" in it || "Từ vựng:" in it })
        }
        val first = all.getValue("p5-t1-q1")
        assertEquals("Ngữ pháp", first.kind)
        assertTrue(first.reason.startsWith("Sau its"))
        assertTrue(first.translation.startsWith("Mougey Fine Gifts"))
        assertEquals(VocabEntry("be known for", "được biết đến/nổi tiếng"), first.vocabulary.first())
    }

    @Test
    fun part5WaitsAfterAnswerUntilProceed() {
        val game = RainGame(part5.take(5).map { it.toRain() })
        game.choose(game.question.answer)
        assertEquals(emptyList<RainEvent>(), game.update(60f))
        assertEquals(RainPhase.REVEAL, game.phase)
        assertEquals(RainEvent.Next, game.proceed())
        assertEquals(1, game.index)
        // Hết tim cũng phải bấm mới sang màn kết quả.
        repeat(RainRules.HEARTS) {
            game.choose((game.question.answer + 1) % 4)
            assertEquals(RainPhase.REVEAL, game.phase)
            game.update(60f)
            game.proceed()
        }
        assertEquals(RainPhase.OVER, game.phase)
    }

    @Test
    fun part5DeckPutsMissedFirstAndDoneLast() {
        val progress = Part5Progress().record("p5-t1-q1", true).record("p5-t2-q2", false)
        val deck = Part5.deck(part5, progress).deal(Random(3))
        assertEquals("p5-t2-q2", deck.first().itemId)
        assertEquals("p5-t1-q1", deck.last().itemId)
        assertEquals(300, deck.size)
        // Phương án giữ thứ tự A–D như tài liệu.
        assertEquals(part5.first { it.id == "p5-t1-q1" }.options, deck.last().options)
        assertEquals(setOf("p5-t2-q2"), progress.record("p5-t2-q2", true).right - "p5-t1-q1")
    }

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
    fun learnedItemsFallFirstAndGrammarComesEveryThirdTurn() {
        fun item(id: String): (Random) -> RainQuestion = { question.copy(itemId = id) }
        val deck = RainDeck(
            RainSource(learned = listOf(item("a"), item("b")), fresh = listOf(item("c"), item("d"), item("e"))),
            RainSource(learned = listOf(item("G")), fresh = listOf(item("H"))),
        )
        val ids = deck.deal(Random(4)).map { it.itemId }
        assertEquals(setOf("a", "b"), ids.take(2).toSet())
        assertEquals("G", ids[2])
        assertEquals(setOf("c", "d", "e"), setOf(ids[3], ids[4], ids[6]))
        assertEquals("H", ids[5])
        assertEquals(7, ids.size)
    }

    @Test
    fun sentenceKeepsCorrectOptionAfterShuffleAndFallsSlower() {
        val options = listOf("に際して", "につれて", "に反して", "にかけて")
        repeat(20) { seed ->
            val q = RainGrammar.question(
                "n:a", "出張する＿＿＿、注意を受けた。", options, 0, "khi", Random(seed),
                title = "～に際して", connection = "N / V-る + に際{さい}して",
            )
            assertEquals("に際して", q.word)
            assertEquals("出張するに際して、注意を受けた。", q.filled)
            assertEquals("N / V-る + ～", q.reading)
            assertEquals(4, q.readings!!.toSet().size)
        }
        val game = RainGame(listOf(RainGrammar.question("g:a", "He _____ here.", options, 1, "", Random(1))), Random(1))
        game.run(RainRules.FALL_TIME + 0.1f)
        assertEquals(RainPhase.FALLING, game.phase)
        game.run(RainRules.SENTENCE_FALL_TIME - RainRules.FALL_TIME)
        assertEquals(RainRules.HEARTS - 1, game.hearts)
    }

    @Test
    fun connectionDistractorsAreFormsTheRuleNeverMentions() {
        fun options(rule: String) = (0 until 40).map { RainConnections.choices(rule, Random(it))!! }
        options("Thể thường + に違いない; N / Aな bỏ だ").forEach { (list, answer) ->
            assertEquals("Thể thường + ～", list[answer])
            val wrong = list.filterIndexed { i, _ -> i != answer }.joinToString()
            listOf("N", "V-る", "V-た", "V-ない", "Aい", "Aな").forEach { assertFalse(wrong, it in wrong) }
        }
        options("V-ない (bỏ ない) + ざるを得ない; する → せざるを得ない").forEach { (list, answer) ->
            assertEquals("V-ない (bỏ ない) + ～", list[answer])
        }
        options("V-る / V-た + ついでに; N + の + ついでに").forEach { (list, answer) ->
            assertEquals("N + の / V-る / V-た + ～", list[answer])
        }
        // Quy tắc không phân tích được thì không hỏi cách nối.
        assertNull(RainConnections.choices("Số lượng + おきに", Random(1)))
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
