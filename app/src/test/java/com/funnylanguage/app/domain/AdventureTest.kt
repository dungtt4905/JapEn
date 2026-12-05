package com.funnylanguage.app.domain

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdventureTest {
    private fun question(answer: Int = 0) =
        AdventureQuestion("j:1", AdventureKind.MEANING_TO_WORD, "kinh tế", listOf("経済", "政治", "社会", "文化"), answer, "経済", "kinh tế")

    @Test
    fun starsFollowMistakes() {
        assertEquals(3, AdventureRules.stars(5, 5))
        assertEquals(2, AdventureRules.stars(4, 5))
        assertEquals(1, AdventureRules.stars(3, 5))
        assertEquals(0, AdventureRules.stars(2, 5))
    }

    @Test
    fun stageCountsAnswersAndPasses() {
        val stage = AdventureStage(List(5) { question() })
        repeat(5) { i ->
            assertEquals(i != 1, stage.choose(if (i == 1) 2 else 0))
            assertNull(stage.choose(0))
            stage.next()
        }
        assertTrue(stage.finished)
        assertEquals(4, stage.correct)
        assertTrue(stage.passed)
        assertEquals(2, stage.stars)
    }

    @Test
    fun newStagesLimitedPerDay() {
        var progress = AdventureProgress()
        repeat(AdventureRules.DAILY_NEW) { progress = progress.record(progress.cleared, 2, today = 10) }
        assertEquals(AdventureRules.DAILY_NEW, progress.cleared)
        assertEquals(0, progress.newLeft(10))
        // Hết lượt trong ngày: chặng mới không được ghi.
        assertEquals(progress, progress.record(progress.cleared, 3, today = 10))
        // Chặng cũ vẫn lấy thêm sao được, giữ sao cao nhất.
        progress = progress.record(0, 3, today = 10).record(0, 1, today = 10)
        assertEquals(3, progress.stars[0])
        // Sang ngày mới mở tiếp.
        assertEquals(AdventureRules.DAILY_NEW, progress.newLeft(11))
        progress = progress.record(progress.cleared, 1, today = 11)
        assertEquals(AdventureRules.DAILY_NEW + 1, progress.cleared)
        assertEquals(1, progress.newToday)
    }

    @Test
    fun failedStageRecordsNothing() {
        val progress = AdventureProgress()
        assertEquals(progress, progress.record(0, 0, today = 1))
    }

    @Test
    fun giftsEveryFewStages() {
        assertNull(AdventureRules.giftFor(0))
        assertEquals(AdventureRules.GIFTS[0], AdventureRules.giftFor(AdventureRules.STAGES_PER_GIFT - 1))
        assertEquals(AdventureRules.GIFTS[1], AdventureRules.giftFor(AdventureRules.STAGES_PER_GIFT * 2 - 1))
        val progress = AdventureProgress(List(7) { 3 })
        assertEquals(2, progress.gifts.size)
    }

    @Test
    fun starsRoundTrip() {
        val progress = AdventureProgress(listOf(3, 1, 2))
        assertEquals(listOf(3, 1, 2), AdventureProgress.decodeStars(progress.encodeStars()))
        assertEquals(emptyList<Int>(), AdventureProgress.decodeStars(null))
        assertEquals(emptyList<Int>(), AdventureProgress.decodeStars(""))
    }

    @Test
    fun biomesChangeEveryFewStages() {
        assertEquals(AdventureBiome.MEADOW, AdventureRules.biome(0))
        assertEquals(AdventureBiome.SAKURA, AdventureRules.biome(AdventureRules.STAGES_PER_BIOME))
        assertEquals(AdventureBiome.MEADOW, AdventureRules.biome(AdventureRules.STAGES_PER_BIOME * AdventureBiome.entries.size))
    }

    @Test
    fun questionsMixKinds() {
        val words = listOf(
            Word("j:1", "経済", "けいざい", "n", null, "kinh tế", "economy", emptyList()),
            Word("j:2", "政治", "せいじ", "n", null, "chính trị", "politics", emptyList()),
            Word("j:3", "社会", "しゃかい", "n", null, "xã hội", "society", emptyList()),
            Word("j:4", "文化", "ぶんか", "n", null, "văn hoá", "culture", emptyList()),
            Word("j:5", "歴史", "れきし", "n", null, "lịch sử", "history", emptyList()),
        )
        val questions = AdventureQuestions.build(words, words, Random(4))
        assertEquals(5, questions.size)
        assertTrue(questions.map { it.kind }.toSet().size >= 2)
        questions.forEach { q ->
            assertEquals(4, q.options.toSet().size)
            val word = words.first { it.id == q.itemId }
            val expected = when (q.kind) {
                AdventureKind.MEANING_TO_WORD -> word.ruby
                AdventureKind.WORD_TO_MEANING -> word.meaningVi
                AdventureKind.READING -> word.kana
            }
            assertEquals(expected, q.options[q.answer])
            assertFalse(q.kind != AdventureKind.MEANING_TO_WORD && '{' in q.prompt)
        }
    }
}
