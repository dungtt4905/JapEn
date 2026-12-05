package com.funnylanguage.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GuidePlanTest {
    private val order = listOf("a", "b", "c", "d", "e")

    @Test
    fun firstDayGivesFirstLessons() {
        val day = GuidePlan.day(order, emptyMap(), today = 10, perDay = 2)
        assertEquals(listOf("a", "b"), day.lessons)
        assertEquals(3, day.daysLeft)
        assertFalse(day.done)
    }

    @Test
    fun lessonsReadTodayStayOnTodaysList() {
        val day = GuidePlan.day(order, mapOf("a" to 10L), today = 10, perDay = 1)
        assertEquals(listOf("a"), day.lessons)
        assertTrue(day.done)
        assertEquals(4, day.daysLeft)
    }

    @Test
    fun readingAheadCountsForToday() {
        // Đọc trước bài d trong sổ tay: hôm nay chỉ còn bài a.
        val day = GuidePlan.day(order, mapOf("d" to 10L), today = 10, perDay = 2)
        assertEquals(listOf("a", "d"), day.lessons)
    }

    @Test
    fun nextDayMovesOn() {
        val day = GuidePlan.day(order, mapOf("a" to 9L, "b" to 9L), today = 10, perDay = 2)
        assertEquals(listOf("c", "d"), day.lessons)
        assertEquals(2, day.readCount)
    }

    @Test
    fun finishedGuideIsDone() {
        val day = GuidePlan.day(order, order.associateWith { 3L }, today = 10, perDay = 1)
        assertTrue(day.finished)
        assertTrue(day.done)
        assertEquals(0, day.daysLeft)
    }

    @Test
    fun encodingRoundTrips() {
        val read = mapOf("logi-intro" to 20_000L, "logi-bl" to 20_001L)
        assertEquals(read, GuidePlan.decode(GuidePlan.encode(read)))
        assertEquals(emptyMap<String, Long>(), GuidePlan.decode(null))
    }
}
