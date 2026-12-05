package com.funnylanguage.app.data.study

import androidx.room3.withWriteTransaction
import com.funnylanguage.app.data.db.ActivityLogEntity
import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.db.MilestoneShownEntity
import com.funnylanguage.app.data.db.WeeklyGoalEntity
import com.funnylanguage.app.domain.ActivityKind
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.DayStatus
import com.funnylanguage.app.domain.Habit
import com.funnylanguage.app.domain.HabitCount
import com.funnylanguage.app.domain.HabitRules
import com.funnylanguage.app.domain.Milestones
import com.funnylanguage.app.domain.Streak
import com.funnylanguage.app.domain.StreakRules
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth

data class CalendarDay(val date: LocalDate, val status: DayStatus?, val activities: List<ActivityLogEntity>)

data class HabitPeriod(val counts: Map<Habit, HabitCount>, val readingMinutes: Int, val listeningMinutes: Int)

data class HabitOverview(
    val today: LocalDate,
    val doneToday: Set<Habit>,
    val streaks: Map<Area, Streak>,
    val month: YearMonth,
    /** [CalendarDay.status] là null với ngày tương lai hoặc trước khi bắt đầu dùng. */
    val calendar: List<CalendarDay>,
    val week: HabitPeriod,
    /** Thống kê của tháng đang xem. */
    val monthStats: HabitPeriod,
    /** Số ngày đã hoàn thành trong tuần này so với mục tiêu. */
    val weekGoals: Map<Habit, Pair<Int, Int>>,
    val missedYesterday: Boolean,
    /** Thói quen đang theo: thói quen của các khu đã chọn học. */
    val habits: Set<Habit> = HabitRules.CORE,
    /** Khu đã chọn học, theo thứ tự hiển thị. */
    val areas: List<Area> = Area.builtIn,
)

data class Milestone(val area: Area, val days: Int)

/** Mọi số liệu thói quen đều tính từ nhật ký hoạt động. */
class HabitRepository(
    private val db: AppDatabase,
    private val clock: Clock,
    /** Khu người dùng chọn học; null khi chưa chọn (khi đó thói quen BJT, Logistics chỉ tính nếu đã từng học). */
    private val chosenAreas: suspend () -> Set<Area>? = { null },
) {
    private val dao = db.habitDao()

    private fun today() = LocalDate.now(clock)

    /** Ghi một hoạt động đã hoàn thành; cùng [sessionKey] chỉ ghi một lần. Trả về true nếu vừa ghi. */
    suspend fun log(kind: ActivityKind, sessionKey: String, day: LocalDate, completedAt: Long, minutes: Int): Boolean =
        db.progressDao().logActivity(
            ActivityLogEntity(
                sessionKey = sessionKey,
                kind = kind,
                area = kind.area,
                day = day.toEpochDay(),
                completedAt = completedAt,
                minutes = minutes,
            )
        ) != -1L

    /** Ghi hoạt động mỗi ngày một lần (phiên từ vựng, ngữ pháp) cho hôm nay. */
    suspend fun logToday(kind: ActivityKind): Boolean {
        val day = today()
        return log(kind, "${kind.name}:${day.toEpochDay()}", day, clock.millis(), 0)
    }

    suspend fun doneToday(kind: ActivityKind): Boolean =
        db.progressDao().activityCount(kind, today().toEpochDay()) > 0

    private fun activeDays(activities: List<ActivityLogEntity>, area: Area): Set<LocalDate> =
        activities.filter { it.area == area }.mapTo(HashSet()) { LocalDate.ofEpochDay(it.day) }

    suspend fun streak(area: Area): Streak = StreakRules.compute(activeDays(dao.activities(), area), today())

    /** Khu đã có hoạt động, để gợi ý sẵn khi người đang dùng app chọn chủ đề lần đầu. */
    suspend fun usedAreas(): Set<Area> = dao.activities().mapTo(HashSet()) { it.area }

    private suspend fun areas(): List<Area> = chosenAreas()?.let { chosen -> Area.builtIn.filter { it in chosen } } ?: Area.builtIn

    suspend fun overview(month: YearMonth? = null): HabitOverview {
        val today = today()
        val shown = month ?: YearMonth.from(today)
        val activities = dao.activities()
        val logs = activities.groupBy { LocalDate.ofEpochDay(it.day) }
        val kinds = logs.mapValues { entry -> entry.value.mapTo(HashSet()) { it.kind } as Set<ActivityKind> }
        val streaks = Area.builtIn.associateWith { StreakRules.compute(activeDays(activities, it), today) }
        val first = logs.keys.minOrNull()
        // Ngày đủ khi xong thói quen của mọi khu đã chọn. Chưa chọn khu (dữ liệu cũ): thói quen BJT và Logistics
        // chỉ tính khi đã từng học khu đó.
        val chosen = chosenAreas()
        val required = chosen?.let(HabitRules::forAreas) ?: (
            HabitRules.CORE +
                listOfNotNull(Habit.BJT.takeIf { activities.any { it.area == Area.BJT } }, Habit.LOGI.takeIf { activities.any { it.area == Area.LOGI } })
            )
        val calendar = (1..shown.lengthOfMonth()).map { number ->
            val date = shown.atDay(number)
            val status = if (first == null || date.isBefore(first) || date.isAfter(today)) null else {
                HabitRules.status(kinds[date].orEmpty(), streaks.values.any { date in it.frozenDays }, required)
            }
            // Hôm nay chưa học gì thì chưa coi là bỏ trống.
            CalendarDay(date, status.takeUnless { date == today && it == DayStatus.EMPTY }, logs[date].orEmpty())
        }

        fun period(from: LocalDate, to: LocalDate): HabitPeriod {
            val inRange = activities.filter { it.day in from.toEpochDay()..to.toEpochDay() }
            fun minutes(kind: ActivityKind) = inRange.filter { it.kind == kind }.sumOf { it.minutes }
            val counts = Habit.entries.associateWith {
                if (to.isBefore(from)) HabitCount(0, 0) else HabitRules.count(it, kinds, from, to)
            }
            return HabitPeriod(counts, minutes(ActivityKind.N2_READING), minutes(ActivityKind.N2_LISTENING))
        }

        val weekStart = HabitRules.weekStart(today)
        val week = period(weekStart, today)
        val goals = dao.weeklyGoals().associate { it.habit to it.daysPerWeek }
        val allDays = activities.mapTo(HashSet()) { LocalDate.ofEpochDay(it.day) }
        return HabitOverview(
            today = today,
            doneToday = HabitRules.completed(kinds[today].orEmpty()),
            streaks = streaks,
            month = shown,
            calendar = calendar,
            week = week,
            monthStats = period(shown.atDay(1), minOf(shown.atEndOfMonth(), today)),
            weekGoals = Habit.entries.associateWith {
                week.counts.getValue(it).done to (goals[it] ?: HabitRules.DEFAULT_WEEKLY_GOAL)
            },
            missedYesterday = HabitRules.missedYesterday(allDays, today),
            habits = required,
            areas = areas(),
        )
    }

    suspend fun setWeeklyGoal(habit: Habit, daysPerWeek: Int) {
        dao.upsert(WeeklyGoalEntity(habit, daysPerWeek.coerceIn(1, 7)))
    }

    /** Lấy các cột mốc cần chúc mừng và đánh dấu đã hiện, mỗi mốc của mỗi khu chỉ một lần. */
    suspend fun takeMilestones(): List<Milestone> = db.withWriteTransaction {
        val activities = dao.activities()
        val today = today()
        val shown = dao.milestones().groupBy({ it.area }, { it.days })
        areas().mapNotNull { area ->
            val current = StreakRules.compute(activeDays(activities, area), today).current
            val reached = Milestones.reached(current, shown[area].orEmpty().toSet())
            reached.forEach { dao.upsert(MilestoneShownEntity(area, it, today.toEpochDay())) }
            reached.maxOrNull()?.let { Milestone(area, it) }
        }
    }
}
