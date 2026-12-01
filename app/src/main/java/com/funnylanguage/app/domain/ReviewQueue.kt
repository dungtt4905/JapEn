package com.funnylanguage.app.domain

import java.time.LocalDate

data class DueItem(val id: String, val dueDate: LocalDate)

object ReviewQueue {
    /**
     * Mục quá hạn lâu nhất ôn trước; phần vượt [limit] để phiên sau. Khi vượt giới hạn, mục đánh dấu sao
     * ([starred]) được chọn trước nhưng chỉ chiếm tối đa một nửa số chỗ, trừ khi mục thường không đủ lấp.
     */
    fun select(
        items: List<DueItem>,
        today: LocalDate,
        limit: Int,
        starred: Set<String> = emptySet(),
    ): List<DueItem> {
        val due = items.filter { !it.dueDate.isAfter(today) }.sortedWith(ORDER)
        val room = limit.coerceAtLeast(0)
        if (due.size <= room) return due
        val (marked, normal) = due.partition { it.id in starred }
        val forMarked = minOf(marked.size, maxOf(room / 2, room - normal.size))
        return (marked.take(forMarked) + normal.take(room - forMarked)).sortedWith(ORDER)
    }

    private val ORDER = compareBy<DueItem> { it.dueDate }.thenBy { it.id }
}
