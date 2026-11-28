package com.funnylanguage.app.domain

import java.time.LocalDate

data class Streak(
    val current: Int = 0,
    val longest: Int = 0,
    val freezes: Int = StreakRules.START_FREEZES,
    /** Những ngày bỏ lỡ đã được bù bằng ngày nghỉ bù. */
    val frozenDays: Set<LocalDate> = emptySet(),
)

object StreakRules {
    const val START_FREEZES = 1
    const val MAX_FREEZES = 2
    const val DAYS_PER_FREEZE = 5

    /**
     * Tính chuỗi của một khu từ các ngày (giờ địa phương) có ít nhất một hoạt động.
     * Mỗi ngày bỏ lỡ đã qua tự trừ một ngày nghỉ bù; hết thì chuỗi đứt và làm lại từ đầu.
     * Ngày nghỉ bù không cộng vào chuỗi. Hôm nay chưa học thì chưa tính là bỏ lỡ.
     */
    fun compute(activeDays: Set<LocalDate>, today: LocalDate): Streak {
        val first = activeDays.minOrNull() ?: return Streak()
        val last = maxOf(today, activeDays.max())
        var current = 0
        var longest = 0
        var freezes = START_FREEZES
        val frozen = mutableSetOf<LocalDate>()
        var day = first
        while (!day.isAfter(last)) {
            if (day in activeDays) {
                current++
                longest = maxOf(longest, current)
                if (current % DAYS_PER_FREEZE == 0) freezes = minOf(MAX_FREEZES, freezes + 1)
            } else if (day.isBefore(today) && current > 0) {
                if (freezes > 0) {
                    freezes--
                    frozen += day
                } else {
                    current = 0
                    freezes = START_FREEZES
                }
            }
            day = day.plusDays(1)
        }
        return Streak(current, longest, freezes, frozen)
    }
}

object Milestones {
    val DAYS = listOf(7, 30, 100)

    /** Các mốc chuỗi đã đạt mà chưa chúc mừng; chỉ chúc mừng mốc lớn nhất, đánh dấu tất cả. */
    fun reached(currentStreak: Int, shown: Set<Int>): List<Int> =
        DAYS.filter { it <= currentStreak && it !in shown }
}
