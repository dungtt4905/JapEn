package com.funnylanguage.app.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

enum class DayStatus { FULL, PARTIAL, FREEZE, EMPTY }

data class HabitCount(val done: Int, val days: Int) {
    val percent: Int get() = if (days == 0) 0 else done * 100 / days
}

object HabitRules {
    const val DEFAULT_WEEKLY_GOAL = 5

    /** Thói quen được tính là xong từ nhật ký hoạt động của một ngày. */
    fun completed(kinds: Set<ActivityKind>): Set<Habit> = buildSet {
        if (ActivityKind.JA_VOCAB in kinds) add(Habit.JA_VOCAB)
        if (N2Skill.entries.any { it.kind in kinds }) add(Habit.N2_SKILL)
        if (ActivityKind.EN_VOCAB in kinds && ActivityKind.TOEIC_GRAMMAR in kinds) add(Habit.TOEIC)
        if (ActivityKind.BJT_VOCAB in kinds && ActivityKind.BJT_PRACTICE in kinds) add(Habit.BJT)
        if (ActivityKind.LOGI_VOCAB in kinds && ActivityKind.LOGI_PRACTICE in kinds) add(Habit.LOGI)
        if (ActivityKind.ZH_VOCAB in kinds && ActivityKind.ZH_PRACTICE in kinds) add(Habit.ZH)
    }

    /** Thói quen BJT, Logistics và tiếng Trung chỉ tính khi người dùng đã từng học khu đó. */
    val CORE = setOf(Habit.JA_VOCAB, Habit.N2_SKILL, Habit.TOEIC)

    /** Thói quen của các khu người dùng chọn học. */
    fun forAreas(areas: Set<Area>): Set<Habit> = Habit.entries.filterTo(LinkedHashSet()) { it.area in areas }

    /**
     * "Nghỉ bù": không học gì nhưng có khu dùng ngày nghỉ bù. [habits] là các thói quen phải xong để được ngày đủ.
     */
    fun status(kinds: Set<ActivityKind>, frozen: Boolean, habits: Set<Habit> = CORE): DayStatus = when {
        completed(kinds).containsAll(habits) -> DayStatus.FULL
        kinds.isNotEmpty() -> DayStatus.PARTIAL
        frozen -> DayStatus.FREEZE
        else -> DayStatus.EMPTY
    }

    fun weekStart(today: LocalDate): LocalDate = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /**
     * Số ngày hoàn thành trên số ngày đã qua của kỳ bắt đầu từ [periodStart] đến hết hôm nay.
     * Các ngày trước hoạt động đầu tiên không tính vào mẫu số.
     */
    fun count(
        habit: Habit,
        byDay: Map<LocalDate, Set<ActivityKind>>,
        periodStart: LocalDate,
        today: LocalDate,
    ): HabitCount {
        val firstUse = byDay.keys.minOrNull() ?: return HabitCount(0, 0)
        var day = maxOf(periodStart, firstUse)
        var done = 0
        var days = 0
        while (!day.isAfter(today)) {
            days++
            if (habit in completed(byDay[day].orEmpty())) done++
            day = day.plusDays(1)
        }
        return HabitCount(done, days)
    }

    /** Hôm qua không học gì dù trước đó đã từng học: hiện lời nhắn nhẹ nhàng. */
    fun missedYesterday(activeDays: Set<LocalDate>, today: LocalDate): Boolean {
        val yesterday = today.minusDays(1)
        return today !in activeDays && yesterday !in activeDays && activeDays.any { it.isBefore(yesterday) }
    }
}
