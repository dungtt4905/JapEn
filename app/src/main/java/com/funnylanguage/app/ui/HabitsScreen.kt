package com.funnylanguage.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.study.CalendarDay
import com.funnylanguage.app.data.study.HabitOverview
import com.funnylanguage.app.data.study.HabitPeriod
import com.funnylanguage.app.domain.StudyPart
import com.funnylanguage.app.domain.StudyParts
import com.funnylanguage.app.domain.ActivityKind
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.DayStatus
import com.funnylanguage.app.domain.Habit
import com.funnylanguage.app.domain.JlptLevel
import com.funnylanguage.app.domain.Streak
import com.funnylanguage.app.domain.TreeStage
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

/** Tên thói quen theo cấp độ tiếng Nhật đang học; dùng cả cho thông báo. */
fun Habit.title(level: JlptLevel): String = when (this) {
    Habit.JA_VOCAB -> "Từ vựng $level"
    Habit.JA_KANJI -> "Chiết tự $level"
    Habit.N2_SKILL -> "Kỹ năng $level"
    Habit.TOEIC -> "TOEIC"
    Habit.BJT -> "BJT"
    Habit.LOGI -> "Logistics"
    Habit.ZH -> "Tiếng Trung"
}

val Habit.label: String
    @Composable get() = title(LocalJlptLevel.current)

private val ActivityKind.label: String
    get() = when (this) {
        ActivityKind.JA_VOCAB -> "Phiên từ vựng tiếng Nhật"
        ActivityKind.JA_KANJI -> "Phiên chiết tự"
        ActivityKind.N2_GRAMMAR -> "Buổi ngữ pháp tiếng Nhật"
        ActivityKind.N2_READING -> "Đọc hiểu"
        ActivityKind.N2_LISTENING -> "Nghe hiểu"
        ActivityKind.EN_VOCAB -> "Phiên từ vựng TOEIC"
        ActivityKind.TOEIC_GRAMMAR -> "Ngữ pháp TOEIC"
        ActivityKind.BJT_VOCAB -> "Phiên từ vựng BJT"
        ActivityKind.BJT_PRACTICE -> "Câu luyện BJT"
        ActivityKind.LOGI_VOCAB -> "Phiên thuật ngữ Logistics"
        ActivityKind.LOGI_PRACTICE -> "Câu luyện Logistics"
        ActivityKind.ZH_VOCAB -> "Phiên từ vựng tiếng Trung"
        ActivityKind.ZH_PRACTICE -> "Câu luyện tiếng Trung"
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

private val DayStatus?.background: Color
    @Composable get() = when (this) {
        DayStatus.FULL -> LocalExtraColors.current.success.strong
        DayStatus.PARTIAL -> LocalExtraColors.current.success.soft
        DayStatus.FREEZE -> MaterialTheme.colorScheme.tertiaryContainer
        DayStatus.EMPTY, null -> Color.Transparent
    }

private val DayStatus?.foreground: Color
    @Composable get() = when (this) {
        DayStatus.FULL -> LocalExtraColors.current.success.onStrong
        DayStatus.PARTIAL -> LocalExtraColors.current.success.onSoft
        DayStatus.FREEZE -> MaterialTheme.colorScheme.onTertiaryContainer
        DayStatus.EMPTY, null -> MaterialTheme.colorScheme.onSurface
    }

/** Hai góc nhọn đối nhau, hai góc tròn: hình chiếc lá. */
private val LeafShape = RoundedCornerShape(
    topStartPercent = 50,
    topEndPercent = 8,
    bottomEndPercent = 50,
    bottomStartPercent = 8,
)

private val DayStatus?.shape: Shape
    get() = if (this == DayStatus.FULL || this == DayStatus.PARTIAL) LeafShape else CircleShape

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

    AppScreen(title = "Thói quen", onBack = onBack) {
        if (overview == null) return@AppScreen
        if (overview.missedYesterday) {
            AppCard(color = MaterialTheme.colorScheme.tertiaryContainer) {
                Text("Hôm qua bạn nghỉ — không sao cả. Muốn quay lại nhẹ nhàng, hãy chọn mức Bận.")
            }
        }

        SectionCard("Việc hôm nay") {
            Habit.entries.filter { it in overview.habits }.forEach { habit ->
                val done = habit in overview.doneToday
                Surface(
                    onClick = { onStudy(habit) },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CheckDot(done)
                        Text(habit.label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (done) "✓ Đã xong" else "Học ngay ›",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (done) LocalExtraColors.current.success.strong else habit.area.accent.strong,
                        )
                    }
                }
            }
        }

        SectionCard("Chuỗi ngày") {
            overview.areas.forEach { area -> StreakBlock(area, overview.streaks.getValue(area)) }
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
            Habit.entries.filter { it in overview.habits }.forEach { habit ->
                val (done, goal) = overview.weekGoals.getValue(habit)
                val count = overview.week.counts.getValue(habit)
                Text(habit.label, style = MaterialTheme.typography.titleSmall, color = habit.area.accent.strong)
                LabeledValue("Tỷ lệ hoàn thành", "${count.percent}% (${count.done}/${count.days} ngày)")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "Mục tiêu: $done/$goal ngày" + if (done >= goal) " ✓" else "",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    fun change(value: Int) {
                        scope.launch {
                            container.habits.setWeeklyGoal(habit, value)
                            reload.intValue++
                        }
                    }
                    FilledTonalIconButton({ change(goal - 1) }, enabled = goal > 1) {
                        Text("−", style = MaterialTheme.typography.titleLarge)
                    }
                    FilledTonalIconButton({ change(goal + 1) }, enabled = goal < 7) {
                        Text("+", style = MaterialTheme.typography.titleLarge)
                    }
                }
                // Thanh này đo số ngày đã học so với mục tiêu tuần.
                RoundedProgress(done.toFloat() / goal.coerceAtLeast(1), color = habit.area.accent.strong)
                HorizontalDivider()
            }
            Minutes(overview.week, overview.parts)
        }

        SectionCard("Tháng ${overview.month.monthValue}/${overview.month.year}") {
            Habit.entries.filter { it in overview.habits }.forEach { habit ->
                val count = overview.monthStats.counts.getValue(habit)
                LabeledValue(habit.label, "${count.percent}% (${count.done}/${count.days})")
                RoundedProgress(count.percent / 100f, color = habit.area.accent.strong)
            }
            Minutes(overview.monthStats, overview.parts)
        }
    }
}

@Composable
private fun StreakBlock(area: Area, streak: Streak) {
    val accent = area.accent
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TreeIcon(area, TreeStage.of(streak.current), Modifier.size(56.dp))
        Column {
            Text(area.title, style = MaterialTheme.typography.titleSmall)
            Text(
                treeProgress(streak.current),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    // Ba ô cao bằng nhau dù nhãn dài ngắn khác nhau.
    Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val tile = Modifier.weight(1f).fillMaxHeight()
        StatTile("Chuỗi hiện tại", "${streak.current} ngày", tile, accent.soft, accent.onSoft)
        StatTile("Dài nhất", "${streak.longest} ngày", tile)
        StatTile("Ngày nghỉ bù còn", "${streak.freezes}", tile)
    }
}

@Composable
private fun Minutes(period: HabitPeriod, parts: StudyParts) {
    // Kỹ năng đã tắt chỉ còn ô khi kỳ này đã có phút học.
    val reading = parts.has(Area.JA, StudyPart.READING) || period.readingMinutes > 0
    val listening = parts.has(Area.JA, StudyPart.LISTENING) || period.listeningMinutes > 0
    if (!reading && !listening) return
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (reading) StatTile("Phút đọc", "${period.readingMinutes}", Modifier.weight(1f))
        if (listening) StatTile("Phút nghe", "${period.listeningMinutes}", Modifier.weight(1f))
    }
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
            IconButton({ onMonth(month.minusMonths(1)) }) { Icon(AppIcons.ChevronLeft, "Tháng trước") }
            Text(
                "Tháng ${month.monthValue}/${month.year}",
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
            )
            IconButton(
                { onMonth(month.plusMonths(1)) },
                enabled = month.isBefore(YearMonth.from(overview.today)),
            ) { Icon(AppIcons.ChevronRight, "Tháng sau") }
        }
        Row {
            listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEach {
                Text(
                    it,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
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
        FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DayStatus.entries.forEach { status ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(12.dp).clip(status.shape).background(
                            if (status == DayStatus.EMPTY) MaterialTheme.colorScheme.outlineVariant
                            else status.background
                        )
                    )
                    Text(
                        " ${status.mark.trim().ifEmpty { "□" }} ${status.label}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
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
    val border = when {
        selected == number -> BorderStroke(2.dp, colors.primary)
        day.status == DayStatus.EMPTY -> BorderStroke(1.dp, colors.outlineVariant)
        else -> null
    }
    Surface(
        onClick = { onSelect(number) },
        color = day.status.background,
        contentColor = day.status.foreground,
        shape = day.status.shape,
        border = border,
        modifier = modifier.padding(vertical = 2.dp).aspectRatio(1f).semantics {
            contentDescription = "Ngày $number: ${day.status?.label ?: "chưa tính"}"
        },
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("$number", style = MaterialTheme.typography.labelMedium)
            val mark = day.status?.mark?.trim().orEmpty()
            if (mark.isNotEmpty()) Text(mark, style = MaterialTheme.typography.labelSmall)
        }
    }
}
