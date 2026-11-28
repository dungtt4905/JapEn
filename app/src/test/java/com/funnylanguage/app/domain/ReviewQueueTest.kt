package com.funnylanguage.app.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class ReviewQueueTest {
    private val today = LocalDate.of(2027, 1, 10)

    private fun item(id: String, daysFromToday: Long) = DueItem(id, today.plusDays(daysFromToday))

    @Test
    fun mostOverdueFirstAndFutureExcluded() {
        val items = listOf(item("j:today", 0), item("j:tomorrow", 1), item("j:old", -9), item("j:mid", -3))
        assertEquals(
            listOf("j:old", "j:mid", "j:today"),
            ReviewQueue.select(items, today, 20).map { it.id },
        )
    }

    @Test
    fun excessOverLimitWaitsForNextSession() {
        val items = (1..30).map { item("j:%02d".format(it), -it.toLong()) }
        val first = ReviewQueue.select(items, today, 20)
        assertEquals((30 downTo 11).map { "j:%02d".format(it) }, first.map { it.id })
        val rest = ReviewQueue.select(items - first.toSet(), today, 20)
        assertEquals((10 downTo 1).map { "j:%02d".format(it) }, rest.map { it.id })
    }

    @Test
    fun sameDueDateHasStableOrder() {
        val items = listOf(item("j:b", -1), item("j:a", -1))
        assertEquals(listOf("j:a", "j:b"), ReviewQueue.select(items, today, 5).map { it.id })
    }

    @Test
    fun zeroLimitSelectsNothing() {
        assertEquals(emptyList<DueItem>(), ReviewQueue.select(listOf(item("j:a", 0)), today, 0))
    }
}
