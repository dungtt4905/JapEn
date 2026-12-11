package com.funnylanguage.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.study.AreaOverview
import com.funnylanguage.app.data.study.Milestone
import com.funnylanguage.app.data.study.TopicOverview
import com.funnylanguage.app.domain.StudyPart
import com.funnylanguage.app.domain.StudyParts
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.Cue
import com.funnylanguage.app.domain.Habit
import com.funnylanguage.app.domain.QuestionBank
import com.funnylanguage.app.domain.Streak
import com.funnylanguage.app.domain.TreeStage
import java.time.LocalDate
import com.funnylanguage.app.domain.GuidePlan
import kotlinx.coroutines.flow.first
import java.time.LocalTime
import kotlinx.coroutines.launch

private data class Task(val done: Boolean, val text: String)

private data class HomeData(
    val today: LocalDate,
    val areas: Map<Area, AreaOverview>,
    val streaks: Map<Area, Streak>,
    val studied: Set<Area>,
    val tasks: Map<Area, List<Task>>,
    val missedYesterday: Boolean,
    val topics: List<TopicOverview>,
    val parts: StudyParts,
)

private suspend fun load(container: AppContainer): HomeData {
    container.skills.finishIfDue()
    val habits = container.habits.overview()
    val areas = habits.areas.associateWith { container.study.overview(it) }
    val skill = container.skills.day()
    val toeic = container.grammar.toeicOverview()
    val parts = habits.parts
    /** Việc của khu học theo sổ tay: đọc bài, từ vựng, ôn quiz bài đã đọc, câu luyện. */
    suspend fun guidedTasks(bank: QuestionBank, words: String, read: String): List<Task> {
        val area = bank.area
        val practice = container.grammar.toeicOverview(bank)
        val guide = container.guide.guide(area)
        val review = container.grammar.guideReview(area)
        val hsk = container.settings.settings.first().studyHskLevel
        val day = GuidePlan.day(
            if (area == Area.ZH) guide.order.filter { hsk.owns(it) } else guide.order,
            container.settings.guideRead(area).first(),
            habits.today.toEpochDay(),
            GuidePlan.perDay(container.settings.settings.first().area(area).level),
        )
        val lessonOn = parts.has(area, StudyPart.LESSON)
        return listOfNotNull(
            Task(
                day.done,
                if (day.finished) "${area.guideTitle}: đã học hết"
                else "$read: " + day.lessons.mapNotNull { guide.lesson(it)?.title }.joinToString(", "),
            ).takeIf { lessonOn },
            Task(areas[area]?.doneToday == true, words).takeIf { parts.has(area, StudyPart.VOCAB) },
            review.takeIf { lessonOn && it.show }?.let {
                Task(it.done, if (it.done) "Ôn quiz bài đã học" else "Ôn quiz bài đã học: ${it.due} câu")
            },
            Task(
                practice.doneToday,
                if (!practice.doneToday && practice.remaining == 0 && practice.locked > 0) "Câu luyện: học bài để mở câu"
                else "Câu luyện: ${practice.quota} câu",
            ).takeIf { parts.has(area, StudyPart.PRACTICE) },
        )
    }
    val todayActivities = habits.calendar.firstOrNull { it.date == habits.today }?.activities.orEmpty()
    return HomeData(
        today = habits.today,
        areas = areas,
        streaks = habits.streaks,
        studied = todayActivities.mapTo(HashSet()) { it.area },
        tasks = mapOf(
            // Mỗi khu chỉ có mặt khi đã chọn học (lọc ở cuối), mỗi việc chỉ có khi phần đó đang bật.
            Area.JA to listOfNotNull(
                Task(Habit.JA_VOCAB in habits.doneToday, "Từ vựng").takeIf { parts.has(Area.JA, StudyPart.VOCAB) },
                Task(Habit.JA_KANJI in habits.doneToday, "Chiết tự").takeIf { parts.has(Area.JA, StudyPart.KANJI) },
                Task(skill.done, "Kỹ năng: ${skill.skill.label}").takeIf { parts.n2Skills.isNotEmpty() },
            ),
            Area.EN to listOfNotNull(
                Task(areas[Area.EN]?.doneToday == true, "Từ vựng").takeIf { parts.has(Area.EN, StudyPart.VOCAB) },
                Task(toeic.doneToday, "Ngữ pháp: ${toeic.quota} câu").takeIf { parts.has(Area.EN, StudyPart.PRACTICE) },
            ),
            Area.BJT to guidedTasks(QuestionBank.BJT, "Từ vựng", "Đọc"),
            Area.LOGI to guidedTasks(QuestionBank.LOGI, "Thuật ngữ", "Đọc"),
            Area.ZH to guidedTasks(QuestionBank.ZH, "Từ vựng HSK1", "Học"),
        ).filterKeys { it in areas },
        missedYesterday = habits.missedYesterday,
        topics = container.custom.overviews(),
        parts = parts,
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
    onTopics: () -> Unit,
) {
    val data = rememberOnResume { load(container) }
    val scope = rememberCoroutineScope()
    val scenery = LocalExtraColors.current.scenery
    var milestones by remember { mutableStateOf(emptyList<Milestone>()) }
    // Chỉ kiểm tra sau khi dữ liệu đã tải (đồng hồ hết giờ đã được ghi).
    LaunchedEffect(data) {
        if (data != null) milestones = milestones + container.habits.takeMilestones()
    }

    SceneBackground(Scene.FOREST, topLights = false) {
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        // Ghim Thói quen và Cài đặt ở đáy để luôn thấy, không phải cuộn xuống mới tìm ra.
        bottomBar = {
            // Không tô nền: chỉ hai tấm biển nổi, phần còn lại để lộ nền cảnh.
            Row(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                WoodSign("Thói quen", BirdKind.KOTORI, onHabits, Modifier.weight(1f)) { SmallNest(Modifier.size(34.dp)) }
                WoodSign("Cài đặt", BirdKind.OWL, onSettings, Modifier.weight(1f)) { Bird(BirdKind.OWL, Modifier.size(34.dp)) }
            }
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ForestHeader(
                date = data?.today?.longLabel().orEmpty(),
                greeting = data?.greeting(LocalTime.now().hour).orEmpty(),
                pose = poseFor(data?.tasks?.values?.flatten()),
                // Xoay vòng: sáng, tối, Giáng sinh.
                onToggleTheme = {
                    scope.launch {
                        when {
                            scenery.festive -> container.settings.setDarkMode(false)
                            scenery.night -> container.settings.setChristmas(true)
                            else -> container.settings.setDarkMode(true)
                        }
                    }
                },
            )
            if (data?.missedYesterday == true) {
                AppCard(color = MaterialTheme.colorScheme.tertiaryContainer) {
                    Text("Chào bạn quay lại. Hôm nay làm một phiên ngắn ở mức Bận là đủ.")
                }
            }
            data?.areas?.keys?.forEach { area -> AreaCard(area, data) { onOpen(area) } }
            TopicsCard(data?.topics, onTopics)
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

/** Chưa làm gì thì chim ngủ gật, xong hết thì chim vui. */
private fun poseFor(tasks: List<Task>?): Pose = when {
    tasks == null || (tasks.any { it.done } && !tasks.all { it.done }) -> Pose.PERCH
    tasks.all { it.done } -> Pose.HAPPY
    else -> Pose.SLEEP
}

/** Thẻ khu học có một chú chim đậu trên mép. */
@Composable
private fun AreaCard(area: Area, data: HomeData?, onClick: () -> Unit) {
    val scene = area.scene
    // Thẻ tiếng Nhật đổi sang màu thu khi học N1.
    SeasonTheme(scene) {
        Box {
            AreaCardBody(area, data, onClick)
            Bird(
                scene.mascot,
                Modifier.align(Alignment.TopEnd).offset(x = (-22).dp, y = (-26).dp).size(40.dp),
                pose = poseFor(data?.tasks?.get(area)),
                mirrored = true,
                phase = area.ordinal + 1,
                sings = true,
            )
        }
    }
}

@Composable
private fun AreaCardBody(area: Area, data: HomeData?, onClick: () -> Unit) {
    val accent = area.accent
    val scene = area.scene
    val chirp = LocalChirp.current
    Card(
        {
            chirp(Cue.TAP, scene.mascot.voice)
            onClick()
        },
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Surface(color = accent.soft, contentColor = accent.onSoft) {
            val scenery = LocalExtraColors.current.scenery
            Row(
                Modifier.fillMaxWidth().drawBehind {
                    // Nhành hoa hoặc lá dọc mép trên, nằm sau chữ; Giáng sinh thì nhường chỗ cho dây đèn.
                    if (scenery.festive) return@drawBehind
                    listOf(0.50f to 5f, 0.57f to 8f, 0.64f to 4f, 0.97f to 62f).forEachIndexed { index, (x, y) ->
                        val at = Offset(size.width * x, y.dp.toPx())
                        if (area.japanese) {
                            flora(scene, scenery, at, (if (index % 2 == 0) 7 else 10).dp.toPx(), 0.85f, index)
                        } else {
                            leaf(scenery.leaf, at, (if (index % 2 == 0) 16 else -13).dp.toPx(), 9.dp.toPx(), 0.6f)
                        }
                    }
                }.ledSwag().padding(horizontal = 16.dp)
                    .padding(top = if (scenery.festive) 20.dp else 10.dp, bottom = if (scenery.festive) 12.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FlagIcon(area)
                FlowRow(
                    Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Column(Modifier.align(Alignment.CenterVertically)) {
                        // Tên khu giữ trên một dòng; thiếu chỗ thì nhãn chuỗi ngày xuống dòng dưới.
                        Text(area.shortTitle, style = MaterialTheme.typography.titleLarge, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        if (data != null && area in data.studied) {
                            Text("✓ Đã học hôm nay", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (data != null) {
                        Box(Modifier.align(Alignment.CenterVertically)) {
                            StreakPill(area, data.streaks.getValue(area).current)
                        }
                    }
                }
                Icon(AppIcons.ChevronRight, "Mở khu ${area.title}")
            }
        }
        if (data == null) return@Card
        val overview = data.areas.getValue(area)
        val scenery = LocalExtraColors.current.scenery
        Column(
            // Màn chính: anh đào cổ thụ cho tiếng Nhật, cây táo cho tiếng Anh.
            Modifier.fillMaxWidth().drawBehind { cardTree(scene, scenery, if (area.japanese) 0 else 4) }
                .snowyBlock(if (area.japanese) BlockCharm.TORII else BlockCharm.CABIN)
                .padding(horizontal = 16.dp)
                .padding(
                    top = if (scenery.festive) 16.dp else 12.dp,
                    // Chừa dải đáy cho cảnh tuyết.
                    bottom = if (scenery.festive) BLOCK_SCENE else 12.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(if (scenery.festive) 10.dp else 8.dp),
        ) {
            // Hai số này đếm từ vựng.
            if (data.parts.has(area, StudyPart.VOCAB)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile("Cần ôn", "${overview.dueNow}", Modifier.weight(1f))
                    StatTile("Từ mới hôm nay", "${overview.newToday}", Modifier.weight(1f))
                }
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

/** Thẻ vào các chủ đề tự import, cùng kiểu với khu tiếng Anh. */
@Composable
private fun TopicsCard(topics: List<TopicOverview>?, onClick: () -> Unit) {
    val accent = Area.CUSTOM.accent
    val scene = Area.CUSTOM.scene
    val scenery = LocalExtraColors.current.scenery
    val chirp = LocalChirp.current
    Card(
        {
            chirp(Cue.TAP, scene.mascot.voice)
            onClick()
        },
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Surface(color = accent.soft, contentColor = accent.onSoft) {
            Row(
                Modifier.fillMaxWidth().ledSwag().padding(horizontal = 16.dp)
                    .padding(top = if (scenery.festive) 22.dp else 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Bird(Area.CUSTOM.scene.mascot, Modifier.size(40.dp))
                Text(Area.CUSTOM.title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                Icon(AppIcons.ChevronRight, "Mở ${Area.CUSTOM.title}")
            }
        }
        val summary = when {
            topics == null -> ""
            topics.isEmpty() -> "Import từ vựng, quiz từ file Excel để học thêm chủ đề mới."
            else -> {
                val due = topics.sumOf { it.words.due + it.questions.due }
                "${topics.size} chủ đề · cần ôn $due mục"
            }
        }
        Text(
            summary,
            Modifier.fillMaxWidth().drawBehind { cardTree(scene, scenery, 2) }
                .snowyBlock(BlockCharm.SNOWMAN)
                .padding(horizontal = 16.dp)
                .padding(top = 16.dp, bottom = if (scenery.festive) BLOCK_SCENE + 8.dp else 16.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun StreakPill(area: Area, days: Int) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            TreeIcon(area, TreeStage.of(days), Modifier.size(22.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                "$days ngày",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/** Nút dạng biển gỗ có vân. */
@Composable
private fun WoodSign(
    label: String,
    singer: BirdKind,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    art: @Composable () -> Unit,
) {
    val scenery = LocalExtraColors.current.scenery
    val chirp = LocalChirp.current
    Card(
        {
            chirp(Cue.TAP, singer.voice)
            onClick()
        },
        modifier.heightIn(min = 56.dp),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = scenery.wood, contentColor = scenery.onWood),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).drawBehind {
                listOf(0.13f to 0.6f, 0.87f to 0.85f).forEach { (y, to) ->
                    drawLine(
                        scenery.grain,
                        Offset(size.width * (to - 0.45f), size.height * y),
                        Offset(size.width * to, size.height * y),
                        2.dp.toPx(),
                    )
                }
            }.padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            art()
            Text(label, style = MaterialTheme.typography.titleSmall)
        }
    }
}
