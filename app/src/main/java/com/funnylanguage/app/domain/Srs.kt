package com.funnylanguage.app.domain

import java.time.LocalDate

/** Trạng thái ôn ngắt quãng của một mục. */
data class SrsState(val level: Int, val dueDate: LocalDate, val wrongCount: Int)

/** Hoàn cảnh trả lời. Chỉ lượt theo lịch mới được đổi lịch ôn. */
enum class AnswerContext(val updatesSchedule: Boolean) {
    SCHEDULED(true),
    RETRY(false),
    CHALLENGE(false),
    PRACTICE(false),
}

object SrsRules {
    private val intervalDays = listOf(0L, 1L, 3L, 7L, 14L, 30L, 60L)
    /** Lịch của mục đánh dấu sao: dày hơn, không vắng quá hai tuần. */
    private val starredDays = listOf(0L, 1L, 2L, 4L, 6L, 10L, 14L)
    val MAX_LEVEL = intervalDays.lastIndex
    const val MASTERED_LEVEL = 4

    fun interval(level: Int, starred: Boolean = false): Long = (if (starred) starredDays else intervalDays)[level]

    fun isMastered(level: Int): Boolean = level >= MASTERED_LEVEL

    /** [current] là null khi đây là câu trắc nghiệm đầu tiên của mục mới. */
    fun answer(current: SrsState?, correct: Boolean, today: LocalDate, starred: Boolean = false): SrsState {
        val level = current?.level ?: 0
        val wrongCount = current?.wrongCount ?: 0
        return if (correct) {
            val next = minOf(level + 1, MAX_LEVEL)
            SrsState(next, today.plusDays(interval(next, starred)), wrongCount)
        } else {
            val next = if (level > 1) 1 else 0
            SrsState(next, today.plusDays(maxOf(1L, interval(next, starred))), wrongCount + 1)
        }
    }
}
