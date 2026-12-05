package com.funnylanguage.app.domain

import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime

/** Từ giờ bắt đầu đến hết ngày, còn thói quen chưa xong thì cứ 5 phút nhắc một lần. */
object NightNagRules {
    const val DEFAULT_START_MINUTE = 23 * 60

    /** Giờ muộn nhất chọn được, để trong ngày còn ít nhất một lần nhắc. */
    const val LAST_START_MINUTE = 23 * 60 + 55

    fun startTime(minuteOfDay: Int): LocalTime = LocalTime.of(minuteOfDay / 60, minuteOfDay % 60)

    private val INTERVAL: Duration = Duration.ofMinutes(5)

    /** Lần kiểm tra kế tiếp sau [now]: từ [from] cứ 5 phút một mốc cho đến hết ngày, ngày nào cũng vậy. */
    fun next(now: ZonedDateTime, from: LocalTime): ZonedDateTime {
        val start = now.toLocalDate().atTime(from).atZone(now.zone)
        if (now.isBefore(start)) return start
        val passed = Duration.between(start, now).toMillis() / INTERVAL.toMillis()
        val slot = start.plus(INTERVAL.multipliedBy(passed + 1))
        return if (slot.toLocalDate() == now.toLocalDate()) slot
        else now.toLocalDate().plusDays(1).atTime(from).atZone(now.zone)
    }

    /**
     * Các thói quen cần nhắc lúc [now]; rỗng nghĩa là không gửi gì.
     * [busy] là đang mở phiên học hoặc đồng hồ đọc/nghe đang chạy.
     */
    fun pending(
        now: ZonedDateTime,
        done: Set<Habit>,
        busy: Boolean,
        from: LocalTime,
        habits: Set<Habit> = HabitRules.CORE,
    ): List<Habit> =
        if (busy || now.toLocalTime().isBefore(from)) emptyList() else Habit.entries.filter { it in habits && it !in done }
}
