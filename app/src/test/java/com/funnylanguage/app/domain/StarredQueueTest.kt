package com.funnylanguage.app.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class StarredQueueTest {
    private val today = LocalDate.of(2027, 3, 1)

    private fun due(vararg ids: String) =
        ids.mapIndexed { index, id -> DueItem(id, today.minusDays((ids.size - index).toLong())) }

    private fun pick(items: List<DueItem>, limit: Int, starred: Set<String>) =
        ReviewQueue.select(items, today, limit, starred).map { it.id }

    @Test
    fun starredFillTheRoomWhenNormalItemsRunOut() {
        assertEquals(listOf("n1", "s1", "s2", "s3"), pick(due("n1", "s1", "s2", "s3", "s4"), 4, setOf("s1", "s2", "s3", "s4")))
    }

    @Test
    fun everythingIsPickedWhenThereIsRoom() {
        assertEquals(listOf("n1", "s1"), pick(due("n1", "s1"), 5, setOf("s1")))
    }

    private fun toeic(remaining: Int, due: List<String>, new: List<String>) =
        GrammarPlans.toeic(remaining, due, new, due.filter { it.startsWith("s") }.toSet()).tasks.map { it.itemId }

    @Test
    fun starredToeicQuestionsLeaveRoomForNewOnes() {
        assertEquals(listOf("s1", "s2", "a", "b", "c"), toeic(5, listOf("s1", "s2", "s3", "s4"), listOf("a", "b", "c", "d")))
        // Không có câu mới thì câu sao lấp hết.
        assertEquals(listOf("s1", "s2", "s3"), toeic(3, listOf("s1", "s2", "s3", "s4"), emptyList()))
        // Câu sao được chọn trước câu thường, tối đa một nửa.
        assertEquals(listOf("s1", "n1", "n2", "n3"), toeic(4, listOf("n1", "n2", "n3", "s1"), listOf("a")).sortedByDescending { it == "s1" })
    }
}
