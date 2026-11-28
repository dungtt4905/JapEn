package com.funnylanguage.app.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SrsRulesTest {
    private val today = LocalDate.of(2026, 12, 30)

    private fun state(level: Int, wrong: Int = 0) = SrsState(level, today.minusDays(2), wrong)

    @Test
    fun intervalsMatchSpec() {
        assertEquals(listOf(0L, 1L, 3L, 7L, 14L, 30L, 60L), (0..6).map { SrsRules.interval(it) })
        assertEquals(6, SrsRules.MAX_LEVEL)
    }

    @Test
    fun correctRaisesLevelAndSchedulesFromToday() {
        val expected = mapOf(0 to (1 to 1L), 1 to (2 to 3L), 2 to (3 to 7L), 3 to (4 to 14L), 4 to (5 to 30L), 5 to (6 to 60L))
        expected.forEach { (from, to) ->
            val next = SrsRules.answer(state(from, wrong = 2), correct = true, today = today)
            assertEquals(SrsState(to.first, today.plusDays(to.second), 2), next)
        }
    }

    @Test
    fun correctAtMaxLevelStaysAtSix() {
        assertEquals(SrsState(6, today.plusDays(60), 0), SrsRules.answer(state(6), true, today))
    }

    @Test
    fun wrongAboveLevelOneDropsToOne() {
        (2..6).forEach {
            assertEquals(SrsState(1, today.plusDays(1), 4), SrsRules.answer(state(it, wrong = 3), false, today))
        }
    }

    @Test
    fun wrongAtLevelOneOrZeroDropsToZeroAndStillWaitsOneDay() {
        (0..1).forEach {
            assertEquals(SrsState(0, today.plusDays(1), 1), SrsRules.answer(state(it), false, today))
        }
    }

    @Test
    fun firstAnswerOfNewItem() {
        assertEquals(SrsState(1, today.plusDays(1), 0), SrsRules.answer(null, true, today))
        assertEquals(SrsState(0, today.plusDays(1), 1), SrsRules.answer(null, false, today))
    }

    @Test
    fun masteredFromLevelFour() {
        assertFalse(SrsRules.isMastered(3))
        assertTrue(SrsRules.isMastered(4))
        assertTrue(SrsRules.isMastered(6))
    }

    @Test
    fun onlyScheduledAnswersChangeSchedule() {
        assertEquals(listOf(AnswerContext.SCHEDULED), AnswerContext.entries.filter { it.updatesSchedule })
    }
}
