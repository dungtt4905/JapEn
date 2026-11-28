package com.funnylanguage.app.domain

import com.funnylanguage.app.domain.N2Skill.GRAMMAR
import com.funnylanguage.app.domain.N2Skill.LISTENING
import com.funnylanguage.app.domain.N2Skill.READING
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SkillAndTimerTest {
    private val today = LocalDate.of(2027, 3, 1)

    @Test
    fun fixedCycle() {
        assertEquals(listOf(GRAMMAR, READING, GRAMMAR, LISTENING), SkillRules.CYCLE)
        var state = SkillState()
        val seen = (0..7).map { n ->
            val day = today.plusDays(n.toLong())
            val skill = SkillRules.day(state, day, null).skill
            state = SkillRules.complete(state, skill, firstOfDay = true)
            skill
        }
        assertEquals(SkillRules.CYCLE + SkillRules.CYCLE, seen)
    }

    @Test
    fun showsTodayAndThreeUpcomingTurns() {
        assertEquals(SkillDay(GRAMMAR, false, listOf(READING, GRAMMAR, LISTENING)), SkillRules.day(SkillState(), today, null))
        // Sau khi học xong hôm nay, 3 lượt tiếp theo bắt đầu từ lượt của ngày mai.
        val done = SkillRules.complete(SkillState(), GRAMMAR, true)
        assertEquals(SkillDay(GRAMMAR, true, listOf(READING, GRAMMAR, LISTENING)), SkillRules.day(done, today, GRAMMAR))
    }

    @Test
    fun skippedDaysDoNotAdvance() {
        val state = SkillState(turnIndex = 1)
        assertEquals(READING, SkillRules.day(state, today.plusDays(30), null).skill)
    }

    @Test
    fun changingTodaysSkillKeepsThePendingTurn() {
        val state = SkillRules.override(SkillState(turnIndex = 1), today, LISTENING)
        val day = SkillRules.day(state, today, null)
        assertEquals(SkillDay(LISTENING, false, listOf(READING, GRAMMAR, LISTENING)), day)
        val after = SkillRules.complete(state, LISTENING, true)
        assertEquals(SkillState(turnIndex = 1), after)
        assertEquals(READING, SkillRules.day(after, today.plusDays(1), null).skill)
    }

    @Test
    fun overrideExpiresAtMidnight() {
        val state = SkillRules.override(SkillState(), today, READING)
        assertEquals(GRAMMAR, SkillRules.day(state, today.plusDays(1), null).skill)
    }

    @Test
    fun onlyOneTurnPerDay() {
        assertEquals(0, SkillRules.complete(SkillState(), GRAMMAR, firstOfDay = false).turnIndex)
    }

    @Test
    fun durationsFollowJapaneseLevel() {
        val minutes = TimerMinutes()
        assertEquals(10, minutes.preselected(StudyLevel.BUSY))
        assertEquals(20, minutes.preselected(StudyLevel.NORMAL))
        assertEquals(30, minutes.preselected(StudyLevel.FREE))
        assertEquals(20, minutes.preselected(StudyLevel.CUSTOM))
    }

    @Test
    fun countdownIsComputedFromEndTime() {
        val timer = Countdown.start(600_000, now = 1_000)
        assertEquals(600_000, timer.remaining(1_000))
        assertEquals(400_000, timer.remaining(201_000))
        assertFalse(timer.isDue(600_999))
        assertTrue(timer.isDue(601_000))
        assertEquals(0, timer.remaining(9_999_999))
    }

    @Test
    fun pauseAndResumeKeepRemainingTime() {
        val paused = Countdown.start(600_000, 0).pause(100_000)
        assertEquals(500_000, paused.remaining(5_000_000))
        assertFalse(paused.isDue(5_000_000))
        val resumed = paused.resume(5_000_000)
        assertEquals(5_500_000L, resumed.endAtMillis)
        assertEquals(paused, paused.pause(6_000_000))
        assertEquals(resumed, resumed.resume(6_000_000))
    }

    @Test
    fun cannotPauseAfterTimeIsUp() {
        val timer = Countdown.start(1_000, 0)
        assertEquals(timer, timer.pause(2_000))
    }

    @Test
    fun clockSetBackNeverShowsMoreThanTheDuration() {
        assertEquals(1_000, Countdown.start(1_000, 5_000).remaining(0))
    }
}
