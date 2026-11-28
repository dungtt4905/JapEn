package com.funnylanguage.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.study.CalendarDay
import com.funnylanguage.app.data.study.HabitOverview
import com.funnylanguage.app.data.study.HabitPeriod
import com.funnylanguage.app.domain.ActivityKind
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.DayStatus
import com.funnylanguage.app.domain.Habit
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

val Habit.label: String
    get() = when (this) {
        Habit.JA_VOCAB -> "Từ vựng N2"
        Habit.N2_SKILL -> "Kỹ năng N2"
        Habit.TOEIC -> "TOEIC"
    }

private val ActivityKind.label: String
    get() = when (this) {
        ActivityKind.JA_VOCAB -> "Phiên từ vựng N2"
        ActivityKind.N2_GRAMMAR -> "Buổi ngữ pháp N2"
        ActivityKind.N2_READING -> "Đọc hiểu"
        ActivityKind.N2_LISTENING -> "Nghe hiểu"
        ActivityKind.EN_VOCAB -> "Phiên từ vựng TOEIC"
        ActivityKind.TOEIC_GRAMMAR -> "Ngữ pháp TOEIC"
    }

private val DayStatus.label: String
    get() = when (this) {
        DayStatus.FULL -> "Xong đủ"
        DayStatus.PARTIAL -> "Xong một phần"
        DayStatus.FREEZE -> "Ngày nghỉ bù"
        DayStatus.EMPTY -> "Bỏ trống"
    }

private val DayStatus.mark: String
    get() = when (this) {
        DayStatus.FULL -> "✓"
        DayStatus.PARTIAL -> "◐"
        DayStatus.FREEZE -> "❄"
        DayStatus.EMPTY -> " "
    }

private val date = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val time = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun HabitsScreen(container: AppContainer, onBack: () -> Unit, onStudy: (Habit) -> Unit) {
    var month by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }
    val reload = remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val overview = rememberOnResume(month, reload.intValue) {
        container.skills.finishIfDue()
        container.habits.overview(YearMonth.parse(month))
    }

    Scaffold { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackButton(onClick = onBack)
                Text("Thói quen", style = MaterialTheme.typography.headlineSmall)
            }
            if (overview == null) return@Column
            if (overview.missedYesterday) {
                Text("Hôm qua bạn nghỉ — không sao cả. Muốn quay lại nhẹ nhàng, hãy chọn mức Bận.")
            }

            SectionCard("Việc hôm nay") {
                Habit.entries.forEach { habit ->
                    val done = habit in overview.doneToday
                    OutlinedButton({ onStudy(habit) }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text(habit.label, Modifier.weight(1f))
                        Text(if (done) "✓ Đã xong" else "Học ngay ›")
                    }
                }
            }

            SectionCard("Chuỗi ngày") {
                Area.entries.forEach { area ->
                    val streak = overview.streaks.getValue(area)
                    Text(area.title, style = MaterialTheme.typography.titleSmall)
                    LabeledValue("Chuỗi hiện tại", "${streak.current} ngày")
                    LabeledValue("Dài nhất", "${streak.longest} ngày")
                    LabeledValue("Ngày nghỉ bù còn", "${streak.freezes}")
                }
            }

            Calendar(
                overview,
                selected,
                onSelect = { selected = it },
                onMonth = {
                    month = it.toString()
                    selected = null
                },
            )

            SectionCard("Tuần này (từ thứ Hai)") {
                Habit.entries.forEach { habit ->
                    val (done, goal) = overview.weekGoals.getValue(habit)
                    val count = overview.week.counts.getValue(habit)
                    Text(habit.label, style = MaterialTheme.typography.titleSmall)
                    LabeledValue("Tỷ lệ hoàn thành", "${count.percent}% (${count.done}/${count.days} ngày)")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Mục tiêu: $done/$goal ngày" + if (done >= goal) " ✓" else "",
                            Modifier.weight(1f),
                        )
                        fun change(value: Int) {
                            scope.launch {
                                container.habits.setWeeklyGoal(habit, value)
                                reload.intValue++
                            }
                        }
                        TextButton({ change(goal - 1) }, enabled = goal > 1) { Text("−") }
                        TextButton({ change(goal + 1) }, enabled = goal < 7) { Text("+") }
                    }
                    HorizontalDivider()
                }
                Minutes(overview.week)
            }

            SectionCard("Tháng ${overview.month.monthValue}/${overview.month.year}") {
                Habit.entries.forEach { habit ->
                    val count = overview.monthStats.counts.getValue(habit)
                    LabeledValue(habit.label, "${count.percent}% (${count.done}/${count.days})")
                }
                Minutes(overview.monthStats)
            }
        }
    }
}

@Composable
private fun Minutes(period: HabitPeriod) {
    LabeledValue("Phút đọc", "${period.readingMinutes}")
    LabeledValue("Phút nghe", "${period.listeningMinutes}")
}

@Composable
private fun Calendar(
    overview: HabitOverview,
    selected: Int?,
    onSelect: (Int) -> Unit,
    onMonth: (YearMonth) -> Unit,
) {
    val month = overview.month
    SectionCard("Lịch tháng") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton({ onMonth(month.minusMonths(1)) }) { Text("‹") }
            Text("Tháng ${month.monthValue}/${month.year}", Modifier.weight(1f), textAlign = TextAlign.Center)
            TextButton(
                { onMonth(month.plusMonths(1)) },
                enabled = month.isBefore(YearMonth.from(overview.today)),
            ) { Text("›") }
        }
        Row {
            listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEach {
                Text(it, Modifier.weight(1f), textAlign = TextAlign.Center)
            }
        }
        val blanks = month.atDay(1).dayOfWeek.value - 1
        val cells: List<CalendarDay?> = List(blanks) { null } + overview.calendar
        cells.chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEach { day -> DayCell(day, selected, onSelect, Modifier.weight(1f)) }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DayStatus.entries.forEach {
                Text("${it.mark.trim().ifEmpty { "□" }} ${it.label}", style = MaterialTheme.typography.bodySmall)
            }
        }
        val day = overview.calendar.firstOrNull { it.date.dayOfMonth == selected }
        if (day != null) {
            HorizontalDivider()
            Text(
                day.date.format(date) + (day.status?.let { " — ${it.label}" } ?: ""),
                style = MaterialTheme.typography.titleSmall,
            )
            if (day.activities.isEmpty()) Text("Không có hoạt động nào.")
            day.activities.forEach {
                val at = java.time.Instant.ofEpochMilli(it.completedAt)
                    .atZone(java.time.ZoneId.systemDefault()).format(time)
                Text("$at · ${it.kind.label}" + if (it.minutes > 0) " · ${it.minutes} phút" else "")
            }
        }
    }
}

@Composable
private fun DayCell(day: CalendarDay?, selected: Int?, onSelect: (Int) -> Unit, modifier: Modifier) {
    if (day == null) {
        Spacer(modifier)
        return
    }
    val colors = MaterialTheme.colorScheme
    val number = day.date.dayOfMonth
    val background = when (day.status) {
        DayStatus.FULL -> colors.primary
        DayStatus.PARTIAL -> colors.primaryContainer
        DayStatus.FREEZE -> colors.tertiaryContainer
        DayStatus.EMPTY, null -> Color.Transparent
    }
    val border = when {
        selected == number -> BorderStroke(2.dp, colors.onSurface)
        day.status == DayStatus.EMPTY -> BorderStroke(1.dp, colors.outline)
        else -> null
    }
    Surface(
        onClick = { onSelect(number) },
        color = background,
        shape = RoundedCornerShape(8.dp),
        border = border,
        modifier = modifier.padding(vertical = 2.dp).semantics {
            contentDescription = "Ngày $number: ${day.status?.label ?: "chưa tính"}"
        },
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 4.dp)) {
            Text("$number", style = MaterialTheme.typography.labelMedium)
            Text(day.status?.mark ?: " ", style = MaterialTheme.typography.labelSmall)
        }
    }
}
