package com.funnylanguage.app.domain

import java.time.Instant
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.serialization.Serializable

/** Giờ nhắc của một thói quen, tính bằng phút kể từ 0 giờ theo giờ địa phương. */
@Serializable
data class Reminder(val enabled: Boolean = false, val minuteOfDay: Int = 20 * 60) {
    val time: LocalTime get() = LocalTime.of(minuteOfDay / 60, minuteOfDay % 60)
}

object ReminderRules {
    val DEFAULTS = mapOf(
        Habit.JA_VOCAB to Reminder(minuteOfDay = 7 * 60 + 30),
        Habit.JA_KANJI to Reminder(minuteOfDay = 8 * 60),
        Habit.N2_SKILL to Reminder(minuteOfDay = 20 * 60),
        Habit.TOEIC to Reminder(minuteOfDay = 12 * 60 + 30),
        Habit.BJT to Reminder(minuteOfDay = 18 * 60 + 30),
        Habit.LOGI to Reminder(minuteOfDay = 21 * 60),
        Habit.ZH to Reminder(minuteOfDay = 19 * 60 + 30),
    )

    /** Lần nhắc kế tiếp sau [now]. */
    fun next(now: ZonedDateTime, reminder: Reminder): ZonedDateTime {
        val today = now.toLocalDate().atTime(reminder.time).atZone(now.zone)
        return if (today.isAfter(now)) today
        else now.toLocalDate().plusDays(1).atTime(reminder.time).atZone(now.zone)
    }

    /**
     * Đã xong thì không nhắc. Hệ thống trì hoãn sang ngày khác thì bỏ qua lần nhắc đó.
     */
    fun shouldNotify(done: Boolean, targetMillis: Long, now: ZonedDateTime): Boolean =
        !done && Instant.ofEpochMilli(targetMillis).atZone(now.zone).toLocalDate() == now.toLocalDate()
}
