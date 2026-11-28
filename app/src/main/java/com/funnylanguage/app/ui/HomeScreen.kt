package com.funnylanguage.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.study.AreaOverview
import com.funnylanguage.app.data.study.Milestone
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.Habit
import com.funnylanguage.app.domain.Streak

private data class HomeData(
    val areas: Map<Area, AreaOverview>,
    val streaks: Map<Area, Streak>,
    val studied: Set<Area>,
    val tasks: Map<Area, List<String>>,
    val missedYesterday: Boolean,
)

private suspend fun load(container: AppContainer): HomeData {
    container.skills.finishIfDue()
    val habits = container.habits.overview()
    val areas = Area.entries.associateWith { container.study.overview(it) }
    val skill = container.skills.day()
    val toeic = container.grammar.toeicOverview()
    fun mark(done: Boolean, text: String) = (if (done) "✓ " else "○ ") + text
    val todayActivities = habits.calendar.firstOrNull { it.date == habits.today }?.activities.orEmpty()
    return HomeData(
        areas = areas,
        streaks = habits.streaks,
        studied = todayActivities.mapTo(HashSet()) { it.area },
        tasks = mapOf(
            Area.JA to listOf(
                mark(Habit.JA_VOCAB in habits.doneToday, "Từ vựng"),
                mark(skill.done, "Kỹ năng: ${skill.skill.label}"),
            ),
            Area.EN to listOf(
                mark(areas.getValue(Area.EN).doneToday, "Từ vựng"),
                mark(toeic.doneToday, "Ngữ pháp: ${toeic.quota} câu"),
            ),
        ),
        missedYesterday = habits.missedYesterday,
    )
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
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("FunnyLanguage", style = MaterialTheme.typography.headlineMedium)
            if (data?.missedYesterday == true) {
                Text("Chào bạn quay lại. Hôm nay làm một phiên ngắn ở mức Bận là đủ.")
            }
            Area.entries.forEach { area -> AreaCard(area, data) { onOpen(area) } }
            OutlinedButton(onHabits, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Thói quen") }
            OutlinedButton(onSettings, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Cài đặt") }
        }
    }

    milestones.firstOrNull()?.let { milestone ->
        AlertDialog(
            onDismissRequest = { milestones = milestones.drop(1) },
            title = { Text("Chúc mừng!") },
            text = { Text("${milestone.area.title}: bạn đã giữ chuỗi ${milestone.days} ngày.") },
            confirmButton = { TextButton({ milestones = milestones.drop(1) }) { Text("Tuyệt") } },
        )
    }
}

@Composable
private fun AreaCard(area: Area, data: HomeData?, onClick: () -> Unit) {
    Card(onClick, Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(area.title, style = MaterialTheme.typography.titleLarge)
            if (data == null) return@Column
            val overview = data.areas.getValue(area)
            LabeledValue("Chuỗi ngày", "${data.streaks.getValue(area).current}")
            LabeledValue("Cần ôn", "${overview.dueNow}")
            LabeledValue("Từ mới hôm nay", "${overview.newToday}")
            Text("Việc hôm nay", style = MaterialTheme.typography.titleSmall)
            data.tasks.getValue(area).forEach { Text(it) }
            if (area in data.studied) Text("✓ Đã học hôm nay", color = MaterialTheme.colorScheme.primary)
        }
    }
}
