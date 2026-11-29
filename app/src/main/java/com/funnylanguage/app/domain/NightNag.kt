package com.funnylanguage.app.domain

import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime

/** Từ 23 giờ đến hết ngày, còn thói quen chưa xong thì cứ 5 phút nhắc một lần. */
object NightNagRules {
    val START: LocalTime = LocalTime.of(23, 0)
    private val INTERVAL: Duration = Duration.ofMinutes(5)

    /** Lần kiểm tra kế tiếp sau [now]: các mốc 23:00, 23:05, …, 23:55 mỗi ngày. */
    fun next(now: ZonedDateTime): ZonedDateTime {
        val start = now.toLocalDate().atTime(START).atZone(now.zone)
        if (now.isBefore(start)) return start
        val passed = Duration.between(start, now).toMillis() / INTERVAL.toMillis()
        val slot = start.plus(INTERVAL.multipliedBy(passed + 1))
        return if (slot.toLocalDate() == now.toLocalDate()) slot
        else now.toLocalDate().plusDays(1).atTime(START).atZone(now.zone)
    }

    /**
     * Các thói quen cần nhắc lúc [now]; rỗng nghĩa là không gửi gì.
     * [busy] là đang mở phiên học hoặc đồng hồ đọc/nghe đang chạy.
     */
    fun pending(now: ZonedDateTime, done: Set<Habit>, busy: Boolean): List<Habit> =
        if (busy || now.toLocalTime().isBefore(START)) emptyList() else Habit.entries.filterNot { it in done }
}
