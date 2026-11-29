package com.funnylanguage.app.domain

import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class NightNagRulesTest {
    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")
    private fun at(day: Int, hour: Int, minute: Int = 0, second: Int = 0) =
        ZonedDateTime.of(2027, 5, day, hour, minute, second, 0, zone)

    @Test
    fun checksEveryFiveMinutesFrom23UntilMidnight() {
        assertEquals(at(10, 23), NightNagRules.next(at(10, 8)))
        assertEquals(at(10, 23), NightNagRules.next(at(10, 22, 59, 59)))
        assertEquals(at(10, 23, 5), NightNagRules.next(at(10, 23)))
        assertEquals(at(10, 23, 5), NightNagRules.next(at(10, 23, 4, 59)))
        assertEquals(at(10, 23, 55), NightNagRules.next(at(10, 23, 51)))
        assertEquals(at(11, 23), NightNagRules.next(at(10, 23, 55)))
        assertEquals(at(11, 23), NightNagRules.next(at(11, 0, 3)))
    }

    @Test
    fun onlyUnfinishedHabitsInsideTheWindowWhenNotBusy() {
        val done = setOf(Habit.JA_VOCAB)
        assertEquals(listOf(Habit.N2_SKILL, Habit.TOEIC), NightNagRules.pending(at(10, 23), done, false))
        assertEquals(emptyList<Habit>(), NightNagRules.pending(at(10, 22, 59), done, false))
        assertEquals(emptyList<Habit>(), NightNagRules.pending(at(11, 0, 1), done, false))
        assertEquals(emptyList<Habit>(), NightNagRules.pending(at(10, 23), done, true))
        assertEquals(emptyList<Habit>(), NightNagRules.pending(at(10, 23), Habit.entries.toSet(), false))
    }
}
