package com.funnylanguage.app.domain

import java.time.LocalDate

data class DueItem(val id: String, val dueDate: LocalDate)

object ReviewQueue {
    /** Mục quá hạn lâu nhất ôn trước; phần vượt [limit] để phiên sau. */
    fun select(items: List<DueItem>, today: LocalDate, limit: Int): List<DueItem> =
        items.filter { !it.dueDate.isAfter(today) }
            .sortedWith(compareBy<DueItem> { it.dueDate }.thenBy { it.id })
            .take(limit.coerceAtLeast(0))
}
