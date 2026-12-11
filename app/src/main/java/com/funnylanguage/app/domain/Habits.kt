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

    /**
     * Thói quen được tính là xong từ nhật ký hoạt động của một ngày. Khu cần cả từ vựng lẫn câu luyện chỉ đòi
     * phần đang bật.
     */
    fun completed(kinds: Set<ActivityKind>, parts: StudyParts = StudyParts()): Set<Habit> = buildSet {
        if (ActivityKind.JA_VOCAB in kinds) add(Habit.JA_VOCAB)
        if (ActivityKind.JA_KANJI in kinds) add(Habit.JA_KANJI)
        if (N2Skill.entries.any { it.kind in kinds }) add(Habit.N2_SKILL)
        QuestionBank.entries.forEach { bank ->
            val needed = listOfNotNull(
                bank.vocab.takeIf { parts.has(bank.area, StudyPart.VOCAB) },
                bank.practice.takeIf { parts.has(bank.area, StudyPart.PRACTICE) },
            )
            if (kinds.containsAll(needed)) add(Habit.entries.first { it.area == bank.area })
        }
    }

    /** Thói quen BJT, Logistics và tiếng Trung chỉ tính khi người dùng đã từng học khu đó. */
    val CORE = setOf(Habit.JA_VOCAB, Habit.JA_KANJI, Habit.N2_SKILL, Habit.TOEIC)

    /** Thói quen của các khu người dùng chọn học. */
    fun forAreas(areas: Set<Area>, parts: StudyParts = StudyParts()): Set<Habit> =
        Habit.entries.filterTo(LinkedHashSet()) { it.area in areas && active(it, parts) }

    /** Khu tiếng Nhật có ba thói quen; phần của thói quen nào tắt hết thì thói quen đó không còn theo. */
    fun active(habit: Habit, parts: StudyParts): Boolean = when (habit) {
        Habit.JA_VOCAB -> parts.has(Area.JA, StudyPart.VOCAB)
        Habit.JA_KANJI -> parts.has(Area.JA, StudyPart.KANJI)
        Habit.N2_SKILL -> parts.n2Skills.isNotEmpty()
        else -> true
    }

    /**
     * "Nghỉ bù": không học gì nhưng có khu dùng ngày nghỉ bù. [habits] là các thói quen phải xong để được ngày đủ.
     */
    fun status(
        kinds: Set<ActivityKind>,
        frozen: Boolean,
        habits: Set<Habit> = CORE,
        parts: StudyParts = StudyParts(),
    ): DayStatus = when {
        // Ngày không đòi thói quen nào thì không thể tự thành ngày đủ.
        habits.isNotEmpty() && completed(kinds, parts).containsAll(habits) -> DayStatus.FULL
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
        parts: StudyParts = StudyParts(),
    ): HabitCount {
        val firstUse = byDay.keys.minOrNull() ?: return HabitCount(0, 0)
        var day = maxOf(periodStart, firstUse)
        var done = 0
        var days = 0
        while (!day.isAfter(today)) {
            days++
            if (habit in completed(byDay[day].orEmpty(), parts)) done++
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
