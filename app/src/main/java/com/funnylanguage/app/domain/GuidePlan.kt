package com.funnylanguage.app.domain

/**
 * Bài sổ tay của một ngày: các bài đã đọc hôm nay cộng các bài chưa đọc kế tiếp theo thứ tự sổ tay,
 * đủ số bài mỗi ngày. [daysLeft] tính cả hôm nay nếu hôm nay còn bài chưa đọc.
 */
data class GuideDay(
    val lessons: List<String>,
    val read: Set<String>,
    val readCount: Int,
    val total: Int,
    val daysLeft: Int,
) {
    /** Đọc xong bài của hôm nay (hoặc đã đọc hết sổ tay). */
    val done: Boolean get() = lessons.all { it in read }
    val finished: Boolean get() = readCount >= total
}

/** Quiz của Sổ tay Logistics: làm quiz một bài, hoặc ôn các câu quiz đã đến hạn. */
sealed interface GuideQuiz {
    data class Lesson(val lessonId: String) : GuideQuiz

    data object Review : GuideQuiz
}

/** Câu quiz bài đọc đến hạn ôn và số câu cũ đã ôn hôm nay. */
data class GuideReview(val due: Int, val reviewedToday: Int) {
    /** Hôm nay có việc ôn (còn câu đến hạn hoặc vừa ôn xong). */
    val show: Boolean get() = due > 0 || reviewedToday > 0
    val done: Boolean get() = due == 0
}

object GuidePlan {
    /** Số câu tối đa của một buổi ôn quiz bài đọc. */
    const val REVIEW_LIMIT = 20

    /** Số bài mỗi ngày theo mức học: rảnh đọc 2 bài, còn lại 1 bài. */
    fun perDay(level: StudyLevel): Int = if (level == StudyLevel.FREE) 2 else 1

    /** [readOn]: bài đã đọc và ngày đọc (epoch day). Bài không còn trong [order] thì bỏ qua. */
    fun day(order: List<String>, readOn: Map<String, Long>, today: Long, perDay: Int): GuideDay {
        val step = perDay.coerceAtLeast(1)
        val readToday = order.filter { readOn[it] == today }
        val unread = order.filter { it !in readOn }
        val next = unread.take((step - readToday.size).coerceAtLeast(0)).toSet()
        val lessons = order.filter { it in next || readOn[it] == today }
        val later = unread.size - next.size
        return GuideDay(
            lessons = lessons,
            read = order.filterTo(HashSet()) { it in readOn },
            readCount = order.count { it in readOn },
            total = order.size,
            daysLeft = (if (next.isNotEmpty()) 1 else 0) + (later + step - 1) / step,
        )
    }

    fun encode(readOn: Map<String, Long>): String = readOn.entries.joinToString(",") { "${it.key}=${it.value}" }

    fun decode(text: String?): Map<String, Long> = text.orEmpty().split(',').mapNotNull { part ->
        val at = part.lastIndexOf('=')
        if (at <= 0) null else part.substring(at + 1).toLongOrNull()?.let { part.substring(0, at) to it }
    }.toMap()
}
