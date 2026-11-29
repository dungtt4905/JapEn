package com.funnylanguage.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.study.AreaOverview
import com.funnylanguage.app.data.study.Milestone
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.Habit
import com.funnylanguage.app.domain.Streak
import java.time.LocalDate
import java.time.LocalTime

private data class Task(val done: Boolean, val text: String)

private data class HomeData(
    val today: LocalDate,
    val areas: Map<Area, AreaOverview>,
    val streaks: Map<Area, Streak>,
    val studied: Set<Area>,
    val tasks: Map<Area, List<Task>>,
    val missedYesterday: Boolean,
)

private suspend fun load(container: AppContainer): HomeData {
    container.skills.finishIfDue()
    val habits = container.habits.overview()
    val areas = Area.entries.associateWith { container.study.overview(it) }
    val skill = container.skills.day()
    val toeic = container.grammar.toeicOverview()
    val todayActivities = habits.calendar.firstOrNull { it.date == habits.today }?.activities.orEmpty()
    return HomeData(
        today = habits.today,
        areas = areas,
        streaks = habits.streaks,
        studied = todayActivities.mapTo(HashSet()) { it.area },
        tasks = mapOf(
            Area.JA to listOf(
                Task(Habit.JA_VOCAB in habits.doneToday, "Từ vựng"),
                Task(skill.done, "Kỹ năng: ${skill.skill.label}"),
            ),
            Area.EN to listOf(
                Task(areas.getValue(Area.EN).doneToday, "Từ vựng"),
                Task(toeic.doneToday, "Ngữ pháp: ${toeic.quota} câu"),
            ),
        ),
        missedYesterday = habits.missedYesterday,
    )
}

private fun LocalDate.longLabel(): String {
    val weekday = if (dayOfWeek.value == 7) "Chủ nhật" else "Thứ ${dayOfWeek.value + 1}"
    return "$weekday, $dayOfMonth tháng $monthValue"
}

private fun HomeData.greeting(hour: Int): String = when {
    tasks.values.flatten().all { it.done } -> "Xong hết việc hôm nay rồi!"
    hour in 5..10 -> "Chào buổi sáng!"
    hour in 11..13 -> "Chào buổi trưa!"
    hour in 14..17 -> "Chào buổi chiều!"
    else -> "Chào buổi tối!"
}

@Composable
fun HomeScreen(
    container: AppContainer,
    onOpen: (Area) -> Unit,
    onHabits: () -> Unit,
    onSettings: () -> Unit,
) {
    val data = rememberOnResume { load(container) }
    var milestones by remember { mutableStateOf(emptyList<Milestone>()) }
    // Chỉ kiểm tra sau khi dữ liệu đã tải (đồng hồ hết giờ đã được ghi).
    LaunchedEffect(data) {
        if (data != null) milestones = milestones + container.habits.takeMilestones()
    }

    Scaffold { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ForestHeader(
                date = data?.today?.longLabel().orEmpty(),
                greeting = data?.greeting(LocalTime.now().hour).orEmpty(),
            )
            if (data?.missedYesterday == true) {
                AppCard(color = MaterialTheme.colorScheme.tertiaryContainer) {
                    Text("Chào bạn quay lại. Hôm nay làm một phiên ngắn ở mức Bận là đủ.")
                }
            }
            Area.entries.forEach { area -> AreaCard(area, data) { onOpen(area) } }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                MenuTile("Thói quen", AppIcons.Calendar, onHabits, Modifier.weight(1f))
                MenuTile("Cài đặt", AppIcons.Settings, onSettings, Modifier.weight(1f))
            }
        }
    }

    milestones.firstOrNull()?.let { milestone ->
        AlertDialog(
            onDismissRequest = { milestones = milestones.drop(1) },
            icon = { BirdBadge() },
            title = { Text("Chúc mừng!") },
            text = { Text("${milestone.area.title}: bạn đã giữ chuỗi ${milestone.days} ngày.") },
            confirmButton = { TextButton({ milestones = milestones.drop(1) }) { Text("Tuyệt") } },
        )
    }
}

@Composable
private fun AreaCard(area: Area, data: HomeData?, onClick: () -> Unit) {
    val accent = area.accent
    Card(
        onClick,
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Surface(color = accent.soft, contentColor = accent.onSoft) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(Modifier.size(42.dp), shape = CircleShape, color = accent.strong, contentColor = accent.onStrong) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(area.glyph, style = MaterialTheme.typography.titleLarge)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(area.title, style = MaterialTheme.typography.titleLarge)
                    if (data != null && area in data.studied) {
                        Text("✓ Đã học hôm nay", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (data != null) StreakPill(data.streaks.getValue(area).current)
                Icon(AppIcons.ChevronRight, "Mở khu ${area.title}")
            }
        }
        if (data == null) return@Card
        val overview = data.areas.getValue(area)
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Cần ôn", "${overview.dueNow}", Modifier.weight(1f))
                StatTile("Từ mới hôm nay", "${overview.newToday}", Modifier.weight(1f))
            }
            val tasks = data.tasks.getValue(area)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Việc hôm nay", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Text("${tasks.count { it.done }}/${tasks.size}", style = MaterialTheme.typography.labelLarge)
            }
            RoundedProgress(tasks.count { it.done }.toFloat() / tasks.size, color = accent.strong)
            tasks.forEach { TaskRow(it.done, it.text) }
        }
    }
}

@Composable
private fun StreakPill(days: Int) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                AppIcons.Flame,
                null,
                Modifier.size(18.dp),
                tint = if (days > 0) LocalExtraColors.current.flame else MaterialTheme.colorScheme.outline,
            )
            Spacer(Modifier.width(4.dp))
            Text(
                "$days ngày",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun MenuTile(label: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick,
        modifier.heightIn(min = 56.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null)
            Text(label, style = MaterialTheme.typography.titleSmall)
        }
    }
}
