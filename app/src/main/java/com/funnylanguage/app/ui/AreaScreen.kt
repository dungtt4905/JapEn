package com.funnylanguage.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.db.GrammarPatternEntity
import com.funnylanguage.app.data.settings.AreaSettings
import com.funnylanguage.app.data.settings.Settings
import com.funnylanguage.app.data.study.AreaOverview
import com.funnylanguage.app.data.study.RunningTimer
import com.funnylanguage.app.data.study.ToeicOverview
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.CustomAmount
import com.funnylanguage.app.domain.Furigana
import com.funnylanguage.app.domain.QuotaRules
import com.funnylanguage.app.domain.SkillDay
import com.funnylanguage.app.domain.StudyLevel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

private val shortDate = DateTimeFormatter.ofPattern("dd/MM")
private val fullDate = DateTimeFormatter.ofPattern("dd/MM/yyyy")

private val StudyLevel.label: String
    get() = when (this) {
        StudyLevel.BUSY -> "Bận"
        StudyLevel.NORMAL -> "Thường"
        StudyLevel.FREE -> "Rảnh"
        StudyLevel.CUSTOM -> "Tùy chỉnh"
    }

@Composable
fun AreaScreen(
    container: AppContainer,
    area: Area,
    onBack: () -> Unit,
    onVocab: (extra: Boolean) -> Unit,
    onGrammar: (extra: Boolean) -> Unit,
    onTimer: () -> Unit,
) {
    val settings by container.settings.settings.collectAsState(Settings())
    val chosen = settings.area(area)
    val reload = remember { mutableIntStateOf(0) }
    val overview = rememberOnResume(chosen, reload.intValue) { container.study.overview(area) }
    val japanese = rememberOnResume(reload.intValue) {
        if (area != Area.JA) return@rememberOnResume null
        container.skills.finishIfDue()
        JapaneseData(container.skills.day(), container.skills.runningTimer(), container.grammar.weakPatterns())
    }
    val toeic = rememberOnResume(chosen, reload.intValue) {
        if (area == Area.EN) container.grammar.toeicOverview() else null
    }
    val scope = rememberCoroutineScope()

    AppScreen(
        title = area.title,
        onBack = onBack,
        actions = {
            if (area == Area.JA) {
                FuriganaToggle(settings.showFurigana) { scope.launch { container.settings.setShowFurigana(it) } }
            }
        },
    ) {
        if (overview == null) return@AppScreen

        VocabCard(area, overview, onVocab)

        if (japanese != null) {
            SkillCard(
                day = japanese.day,
                running = japanese.running,
                minutes = settings.timer,
                level = chosen.level,
                onGrammar = { onGrammar(false) },
                onStartTimer = { skill, minutes ->
                    scope.launch {
                        container.skills.startTimer(skill, minutes)
                        onTimer()
                    }
                },
                onOpenTimer = onTimer,
                onChange = {
                    scope.launch {
                        container.skills.changeToday(it)
                        reload.intValue++
                    }
                },
            )
        }
        if (toeic != null) ToeicCard(toeic, onGrammar)

        LevelCard(area, chosen, overview) { level, custom ->
            scope.launch {
                if (custom != null) container.settings.setCustom(area, custom)
                container.settings.setLevel(area, level)
            }
        }

        ProgressCard(area, overview)
        UpcomingCard(overview)

        SectionCard("Từ hay sai") {
            if (overview.frequentWrong.isEmpty()) Muted("Chưa có từ nào sai từ 2 lần.")
            overview.frequentWrong.forEach {
                LabeledValue("${it.word.headword} — ${it.word.meaningVi}", "${it.wrongCount} lần")
            }
        }

        if (japanese != null) {
            SectionCard("Chủ điểm ngữ pháp yếu") {
                if (japanese.weak.isEmpty()) Muted("Chưa có mẫu nào sai từ 2 lần.")
                japanese.weak.forEach { (pattern, wrong) ->
                    LabeledValue(Furigana.plain(pattern.pattern), "$wrong lần")
                }
            }
        }
        if (toeic != null) {
            SectionCard("Chủ điểm ngữ pháp yếu") {
                if (toeic.weak.isEmpty()) Muted("Chưa có chủ điểm nào trả lời sai.")
                toeic.weak.forEach {
                    LabeledValue(it.topic.name, "đúng ${it.accuracy}%")
                    RoundedProgress(it.accuracy / 100f, color = area.accent.strong)
                }
            }
            SectionCard("Đúng/sai theo chủ điểm") {
                if (toeic.stats.isEmpty()) Muted("Chưa làm câu nào.")
                toeic.stats.forEach { LabeledValue(it.topic.name, "${it.correct} đúng · ${it.wrong} sai") }
            }
        }

        SectionCard("Mục đã báo nghi sai") {
            if (overview.reported.isEmpty()) Muted("Chưa báo mục nào.")
            overview.reported.forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(item.title)
                        if (item.note.isNotBlank()) Muted(item.note)
                    }
                    TextButton({
                        scope.launch {
                            container.study.removeReport(item.itemId)
                            reload.intValue++
                        }
                    }) { Text("Bỏ báo") }
                }
            }
        }
    }
}

private data class JapaneseData(
    val day: SkillDay,
    val running: RunningTimer?,
    val weak: List<Pair<GrammarPatternEntity, Int>>,
)

@Composable
private fun Muted(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Thẻ chính của khu học: việc từ vựng hôm nay. */
@Composable
private fun VocabCard(area: Area, overview: AreaOverview, onVocab: (extra: Boolean) -> Unit) {
    val accent = area.accent
    val nothing = overview.dueNow == 0 && overview.newToday == 0
    val more = overview.notStarted > 0 || overview.dueNow > 0
    AppCard(color = accent.soft) {
        Text("Từ vựng hôm nay", style = MaterialTheme.typography.titleLarge, color = accent.onSoft)
        if (overview.doneToday) {
            DoneBanner("Đã học xong phiên từ vựng hôm nay")
            OutlinedButton(
                { onVocab(true) },
                Modifier.fillMaxWidth().heightIn(min = 52.dp),
                enabled = more,
                shape = MaterialTheme.shapes.medium,
            ) { Text("Học thêm", color = accent.onSoft) }
        } else {
            Text(
                if (nothing) "Không còn từ mới hay mục đến hạn cho hôm nay."
                else "${overview.newToday} từ mới · ${minOf(overview.dueNow, overview.quota.reviewLimit)} mục ôn",
                style = MaterialTheme.typography.bodyLarge,
                color = accent.onSoft,
            )
            BigButton("Bắt đầu phiên từ vựng", { onVocab(false) }, icon = AppIcons.Play, accent = accent)
        }
    }
}

@Composable
private fun ToeicCard(toeic: ToeicOverview, onGrammar: (extra: Boolean) -> Unit) {
    SectionCard("Ngữ pháp TOEIC (${toeic.total} câu đang có)") {
        when {
            toeic.doneToday -> {
                DoneBanner("Đã làm xong hôm nay")
                OutlinedButton(
                    { onGrammar(true) },
                    Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    enabled = toeic.hasMore,
                    shape = MaterialTheme.shapes.medium,
                ) { Text("Học thêm") }
            }
            toeic.quota == 0 -> Muted("Mức hiện tại đặt 0 câu ngữ pháp mỗi ngày.")
            else -> {
                Muted("Hôm nay: còn ${toeic.remaining} câu · đã làm ${toeic.answeredToday}/${toeic.quota}")
                RoundedProgress(toeic.answeredToday.toFloat() / toeic.quota, color = Area.EN.accent.strong)
                BigButton("Làm câu ngữ pháp", { onGrammar(false) }, icon = AppIcons.Play, accent = Area.EN.accent)
            }
        }
    }
}

@Composable
private fun LevelCard(
    area: Area,
    chosen: AreaSettings,
    overview: AreaOverview,
    onChange: (StudyLevel, CustomAmount?) -> Unit,
) {
    SectionCard("Lượng học mỗi ngày") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StudyLevel.entries.forEach { level ->
                FilterChip(
                    selected = chosen.level == level,
                    onClick = { onChange(level, null) },
                    label = { Text(level.label) },
                )
            }
        }
        if (chosen.level == StudyLevel.CUSTOM) {
            Stepper("Từ mới", chosen.custom.newWords) {
                onChange(StudyLevel.CUSTOM, chosen.custom.copy(newWords = it))
            }
            if (area == Area.EN) {
                Stepper("Câu ngữ pháp", chosen.custom.grammarQuestions) {
                    onChange(StudyLevel.CUSTOM, chosen.custom.copy(grammarQuestions = it))
                }
            }
        }
        val grammar = if (area == Area.EN) " · ${overview.quota.grammarQuestions} câu ngữ pháp" else ""
        Text(
            "${overview.quota.newWords} từ mới mỗi ngày$grammar · ôn tối đa ${overview.quota.reviewLimit} mục mỗi phiên",
            style = MaterialTheme.typography.bodyMedium,
        )
        val finish = overview.finishDate
        Muted(
            when {
                overview.notStarted == 0 -> "Đã học hết số từ hiện có."
                finish == null -> "Với 0 từ mới mỗi ngày thì không học hết được."
                else -> "Dự kiến học hết ${overview.total} từ hiện có vào ${finish.format(fullDate)}."
            }
        )
    }
}

@Composable
private fun ProgressCard(area: Area, overview: AreaOverview) {
    val accent = area.accent
    val success = LocalExtraColors.current.success
    val parts = listOf(
        Triple("Đang học", overview.learning, accent.strong),
        Triple("Nhớ chắc", overview.mastered, success.strong),
        Triple("Đã biết", overview.known, MaterialTheme.colorScheme.tertiary),
        Triple("Chưa học", overview.notStarted, MaterialTheme.colorScheme.surfaceContainerHighest),
    )
    SectionCard("Tiến độ (${overview.total} từ đang có)") {
        Row(Modifier.fillMaxWidth().height(14.dp).clip(CircleShape)) {
            parts.filter { it.second > 0 }.forEach { (_, count, color) ->
                // Phần rất nhỏ vẫn được giữ một vạch đủ nhìn thấy.
                Box(
                    Modifier.weight(maxOf(count.toFloat(), overview.total * 0.015f)).height(14.dp).background(color)
                )
            }
        }
        parts.forEach { (label, count, color) -> Legend(color, label, "$count") }
    }
}

@Composable
private fun ColumnScope.Legend(color: Color, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(color))
        Box(Modifier.weight(1f)) { LabeledValue(label, value) }
    }
}

/** Biểu đồ cột số mục đến hạn trong 7 ngày tới. */
@Composable
private fun UpcomingCard(overview: AreaOverview) {
    SectionCard("Lịch ôn") {
        val tomorrow = overview.upcoming.first().second
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("Ngày mai", "$tomorrow mục", Modifier.weight(1f))
            StatTile("7 ngày tới", "${overview.upcoming.sumOf { it.second }} mục", Modifier.weight(1f))
        }
        HorizontalDivider()
        val most = overview.upcoming.maxOf { it.second }.coerceAtLeast(1)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
            overview.upcoming.forEach { (date, count) -> Bar(date, count, most, Modifier.weight(1f)) }
        }
        if (overview.dueNow > 0) Muted("Đang đến hạn hôm nay: ${overview.dueNow} mục")
    }
}

@Composable
private fun Bar(date: LocalDate, count: Int, most: Int, modifier: Modifier) {
    val label = date.format(shortDate)
    Column(
        modifier.clearAndSetSemantics { contentDescription = "$label: $count mục" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("$count", style = MaterialTheme.typography.labelMedium)
        Surface(
            Modifier.fillMaxWidth().height((4 + 56 * count / most).dp),
            shape = RoundedCornerShape(6.dp),
            color = if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
        ) {}
        Text(label, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
private fun Stepper(label: String, value: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f))
        FilledTonalIconButton({ onChange(value - 1) }, enabled = value > 0) {
            Text("−", style = MaterialTheme.typography.titleLarge)
        }
        Text("$value", Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.titleMedium)
        FilledTonalIconButton({ onChange(value + 1) }, enabled = value < QuotaRules.MAX_CUSTOM) {
            Text("+", style = MaterialTheme.typography.titleLarge)
        }
    }
}
