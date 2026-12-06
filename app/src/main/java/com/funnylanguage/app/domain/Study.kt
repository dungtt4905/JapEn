package com.funnylanguage.app.domain

import java.time.LocalDate
import kotlinx.serialization.Serializable

enum class StudyLevel { BUSY, NORMAL, FREE, CUSTOM }

/** Lượng người dùng tự đặt ở mức Tùy chỉnh. Khu Nhật bỏ qua [grammarQuestions]. */
@Serializable
data class CustomAmount(val newWords: Int = 3, val grammarQuestions: Int = 3)

data class DailyQuota(val newWords: Int, val grammarQuestions: Int, val reviewLimit: Int)

object QuotaRules {
    const val MAX_CUSTOM = 100
    private const val MIN_CUSTOM_REVIEW = 20

    fun quota(area: Area, level: StudyLevel, custom: CustomAmount = CustomAmount()): DailyQuota {
        val ja = area == Area.JA
        // Khu Logistics: ít thuật ngữ mới, nhiều câu tình huống vì cần hiểu quy trình hơn là nhớ từ.
        if (area == Area.LOGI && level != StudyLevel.CUSTOM) {
            return when (level) {
                StudyLevel.BUSY -> DailyQuota(2, 5, 25)
                StudyLevel.NORMAL -> DailyQuota(3, 8, 45)
                else -> DailyQuota(6, 12, 80)
            }
        }
        // Khu tiếng Trung: người mới cần thời gian quen thanh điệu và chữ Hán nên ít từ mới mỗi ngày.
        if (area == Area.ZH && level != StudyLevel.CUSTOM) {
            return when (level) {
                StudyLevel.BUSY -> DailyQuota(3, 4, 25)
                StudyLevel.NORMAL -> DailyQuota(5, 6, 45)
                else -> DailyQuota(8, 10, 80)
            }
        }
        // Khu BJT: nhiều từ hơn khu Anh, câu luyện như câu TOEIC.
        if (area == Area.BJT && level != StudyLevel.CUSTOM) {
            return when (level) {
                StudyLevel.BUSY -> DailyQuota(3, 3, 25)
                StudyLevel.NORMAL -> DailyQuota(5, 5, 50)
                else -> DailyQuota(10, 8, 90)
            }
        }
        return when (level) {
            StudyLevel.BUSY -> DailyQuota(if (ja) 3 else 2, if (ja) 0 else 3, 20)
            StudyLevel.NORMAL -> DailyQuota(if (ja) 7 else 3, if (ja) 0 else 5, 45)
            StudyLevel.FREE -> DailyQuota(if (ja) 15 else 5, if (ja) 0 else 10, 90)
            StudyLevel.CUSTOM -> {
                val words = custom.newWords.coerceIn(0, MAX_CUSTOM)
                val grammar = if (ja) 0 else custom.grammarQuestions.coerceIn(0, MAX_CUSTOM)
                DailyQuota(words, grammar, maxOf(MIN_CUSTOM_REVIEW, 6 * (words + grammar)))
            }
        }
    }

    /** Số mục mới còn lại trong ngày, tính cả phần đã học trước khi đổi mức. */
    fun remainingNew(quota: Int, introducedToday: Int): Int = (quota - introducedToday).coerceAtLeast(0)

    /** Ngày dự kiến học hết; null khi không thể học hết (lượng mỗi ngày bằng 0). */
    fun finishDate(notStarted: Int, perDay: Int, introducedToday: Int, today: LocalDate): LocalDate? {
        if (notStarted <= 0) return today
        if (perDay <= 0) return null
        val afterToday = notStarted - remainingNew(perDay, introducedToday)
        if (afterToday <= 0) return today
        return today.plusDays(((afterToday + perDay - 1) / perDay).toLong())
    }
}
