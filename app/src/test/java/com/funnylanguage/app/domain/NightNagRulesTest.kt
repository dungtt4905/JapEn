package com.funnylanguage.app.domain

import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class NightNagRulesTest {
    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")
    private fun at(day: Int, hour: Int, minute: Int = 0, second: Int = 0) =
        ZonedDateTime.of(2027, 5, day, hour, minute, second, 0, zone)

    private val late = NightNagRules.startTime(NightNagRules.DEFAULT_START_MINUTE)

    private fun next(now: ZonedDateTime) = NightNagRules.next(now, late)

    private fun pending(now: ZonedDateTime, done: Set<Habit>, busy: Boolean) =
        NightNagRules.pending(now, done, busy, late)

    @Test
    fun followsTheChosenStartTime() {
        val evening = NightNagRules.startTime(20 * 60 + 32)
        assertEquals(at(10, 20, 32), NightNagRules.next(at(10, 8), evening))
        assertEquals(at(10, 20, 37), NightNagRules.next(at(10, 20, 32), evening))
        assertEquals(at(10, 23, 57), NightNagRules.next(at(10, 23, 52), evening))
        assertEquals(at(11, 20, 32), NightNagRules.next(at(10, 23, 57), evening))
        assertEquals(Habit.entries.filter { it in HabitRules.CORE }, NightNagRules.pending(at(10, 20, 32), emptySet(), false, evening))
        assertEquals(emptyList<Habit>(), NightNagRules.pending(at(10, 20, 31), emptySet(), false, evening))
    }

    @Test
    fun checksEveryFiveMinutesFrom23UntilMidnight() {
        assertEquals(at(10, 23), next(at(10, 8)))
        assertEquals(at(10, 23), next(at(10, 22, 59, 59)))
        assertEquals(at(10, 23, 5), next(at(10, 23)))
        assertEquals(at(10, 23, 5), next(at(10, 23, 4, 59)))
        assertEquals(at(10, 23, 55), next(at(10, 23, 51)))
        assertEquals(at(11, 23), next(at(10, 23, 55)))
        assertEquals(at(11, 23), next(at(11, 0, 3)))
    }

    @Test
    fun onlyUnfinishedHabitsInsideTheWindowWhenNotBusy() {
        val done = setOf(Habit.JA_VOCAB)
        assertEquals(listOf(Habit.JA_KANJI, Habit.N2_SKILL, Habit.TOEIC), pending(at(10, 23), done, false))
        assertEquals(emptyList<Habit>(), pending(at(10, 22, 59), done, false))
        assertEquals(emptyList<Habit>(), pending(at(11, 0, 1), done, false))
        assertEquals(emptyList<Habit>(), pending(at(10, 23), done, true))
        assertEquals(emptyList<Habit>(), pending(at(10, 23), Habit.entries.toSet(), false))
    }
}
