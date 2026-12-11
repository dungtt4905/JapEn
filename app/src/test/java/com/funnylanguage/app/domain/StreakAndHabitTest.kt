package com.funnylanguage.app.domain

import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreakAndHabitTest {
    private val start = LocalDate.of(2027, 3, 1) // thứ Hai
    private fun day(n: Int) = start.plusDays(n.toLong())
    private fun days(vararg n: Int) = n.map(::day).toSet()
    private fun range(range: IntRange) = range.map(::day).toSet()

    @Test
    fun noActivityMeansZeroWithOneFreeze() {
        assertEquals(Streak(0, 0, 1, emptySet()), StreakRules.compute(emptySet(), start))
    }

    @Test
    fun consecutiveDaysCountAndTodayNotYetStudiedIsNotMissed() {
        assertEquals(3, StreakRules.compute(days(0, 1, 2), day(2)).current)
        val nextMorning = StreakRules.compute(days(0, 1, 2), day(3))
        assertEquals(3, nextMorning.current)
        assertEquals(1, nextMorning.freezes)
    }

    @Test
    fun missedDayUsesFreezeWithoutCounting() {
        val streak = StreakRules.compute(days(0, 1, 3), day(3))
        assertEquals(Streak(3, 3, 0, days(2)), streak)
    }

    @Test
    fun runningOutOfFreezesRestartsAtOneAndRestoresTheStartingFreeze() {
        val streak = StreakRules.compute(days(0, 1, 2, 5), day(5))
        assertEquals(1, streak.current)
        assertEquals(3, streak.longest)
        assertEquals(1, streak.freezes)
        assertEquals(days(3), streak.frozenDays)
    }

    @Test
    fun brokenStreakShowsZeroUntilStudyingAgain() {
        val streak = StreakRules.compute(days(0, 1), day(10))
        assertEquals(0, streak.current)
        assertEquals(2, streak.longest)
        assertEquals(1, streak.freezes)
        assertEquals(days(2), streak.frozenDays)
    }

    @Test
    fun everyFiveStudyDaysAddsAFreezeUpToTwo() {
        assertEquals(1, StreakRules.compute(range(0..3), day(3)).freezes)
        assertEquals(2, StreakRules.compute(range(0..4), day(4)).freezes)
        assertEquals(2, StreakRules.compute(range(0..14), day(14)).freezes)
        // Dùng hết hai ngày nghỉ bù rồi học đủ mốc thứ 10 thì được thêm một.
        val used = range(0..4) + range(7..11)
        val streak = StreakRules.compute(used, day(11))
        assertEquals(10, streak.current)
        assertEquals(1, streak.freezes)
        assertEquals(days(5, 6), streak.frozenDays)
    }

    @Test
    fun milestonesAreReportedOnce() {
        assertEquals(emptyList<Int>(), Milestones.reached(6, emptySet()))
        assertEquals(listOf(7), Milestones.reached(7, emptySet()))
        assertEquals(emptyList<Int>(), Milestones.reached(8, setOf(7)))
        assertEquals(listOf(30), Milestones.reached(45, setOf(7)))
        assertEquals(listOf(7, 30, 100), Milestones.reached(100, emptySet()))
    }

    @Test
    fun habitsRequireTheRightActivities() {
        assertEquals(setOf(Habit.JA_VOCAB), HabitRules.completed(setOf(ActivityKind.JA_VOCAB)))
        N2Skill.entries.forEach {
            assertEquals(setOf(Habit.N2_SKILL), HabitRules.completed(setOf(it.kind)))
        }
        assertEquals(emptySet<Habit>(), HabitRules.completed(setOf(ActivityKind.EN_VOCAB)))
        assertEquals(emptySet<Habit>(), HabitRules.completed(setOf(ActivityKind.TOEIC_GRAMMAR)))
        assertEquals(
            setOf(Habit.TOEIC),
            HabitRules.completed(setOf(ActivityKind.EN_VOCAB, ActivityKind.TOEIC_GRAMMAR)),
        )
    }

    @Test
    fun calendarStatus() {
        val all = setOf(
            ActivityKind.JA_VOCAB, ActivityKind.JA_KANJI, ActivityKind.N2_READING, ActivityKind.EN_VOCAB,
            ActivityKind.TOEIC_GRAMMAR,
        )
        assertEquals(DayStatus.FULL, HabitRules.status(all, false))
        // Chiết tự đang bật thì thiếu nó là ngày chưa đủ.
        assertEquals(DayStatus.PARTIAL, HabitRules.status(all - ActivityKind.JA_KANJI, false))
        assertEquals(DayStatus.PARTIAL, HabitRules.status(setOf(ActivityKind.EN_VOCAB), true))
        assertEquals(DayStatus.FREEZE, HabitRules.status(emptySet(), true))
        assertEquals(DayStatus.EMPTY, HabitRules.status(emptySet(), false))
    }

    @Test
    fun weekStartsOnMonday() {
        (0..6).forEach { assertEquals(start, HabitRules.weekStart(day(it))) }
        assertEquals(DayOfWeek.MONDAY, HabitRules.weekStart(day(13)).dayOfWeek)
        assertEquals(day(7), HabitRules.weekStart(day(13)))
    }

    @Test
    fun completionRateIgnoresDaysBeforeFirstUse() {
        val byDay = mapOf(day(2) to setOf(ActivityKind.JA_VOCAB), day(4) to setOf(ActivityKind.JA_VOCAB))
        assertEquals(HabitCount(2, 4), HabitRules.count(Habit.JA_VOCAB, byDay, day(0), day(5)))
        assertEquals(50, HabitCount(2, 4).percent)
        assertEquals(HabitCount(0, 0), HabitRules.count(Habit.JA_VOCAB, emptyMap(), day(0), day(5)))
    }

    @Test
    fun gentleMessageOnlyAfterAMissedDay() {
        assertFalse(HabitRules.missedYesterday(emptySet(), day(5)))
        assertFalse(HabitRules.missedYesterday(days(4), day(5)))
        assertTrue(HabitRules.missedYesterday(days(3), day(5)))
        assertFalse(HabitRules.missedYesterday(days(3, 5), day(5)))
    }
}
