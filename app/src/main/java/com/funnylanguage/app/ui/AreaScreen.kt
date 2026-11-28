package com.funnylanguage.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.db.GrammarPatternEntity
import com.funnylanguage.app.data.study.RunningTimer
import com.funnylanguage.app.data.study.ToeicOverview
import com.funnylanguage.app.domain.Furigana
import com.funnylanguage.app.domain.SkillDay
import com.funnylanguage.app.data.settings.AreaSettings
import com.funnylanguage.app.data.settings.Settings
import com.funnylanguage.app.data.study.AreaOverview
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.CustomAmount
import com.funnylanguage.app.domain.QuotaRules
import com.funnylanguage.app.domain.StudyLevel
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

    Scaffold { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BackButton(onClick = onBack)
                Text(area.title, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            }
            if (area == Area.JA) {
                FuriganaToggle(settings.showFurigana) { scope.launch { container.settings.setShowFurigana(it) } }
            }
            if (overview == null) return@Column

            val nothing = overview.dueNow == 0 && overview.newToday == 0
            val more = overview.notStarted > 0 || overview.dueNow > 0
            if (overview.doneToday) {
                Text("✓ Đã học xong phiên từ vựng hôm nay", color = MaterialTheme.colorScheme.primary)
                OutlinedButton({ onVocab(true) }, Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = more) {
                    Text("Học thêm")
                }
            } else {
                Button({ onVocab(false) }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text("Bắt đầu phiên từ vựng")
                }
                Text(
                    if (nothing) "Không còn từ mới hay mục đến hạn cho hôm nay."
                    else "${overview.newToday} từ mới · ${minOf(overview.dueNow, overview.quota.reviewLimit)} mục ôn",
                )
            }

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

            SectionCard("Tiến độ (${overview.total} từ đang có)") {
                LabeledValue("Đang học", "${overview.learning}")
                LabeledValue("Nhớ chắc", "${overview.mastered}")
                LabeledValue("Đã biết", "${overview.known}")
                LabeledValue("Chưa học", "${overview.notStarted}")
            }

            SectionCard("Lịch ôn") {
                val tomorrow = overview.upcoming.first().second
                LabeledValue("Ngày mai", "$tomorrow mục")
                LabeledValue("7 ngày tới", "${overview.upcoming.sumOf { it.second }} mục")
                HorizontalDivider()
                overview.upcoming.forEach { (date, count) -> LabeledValue(date.format(shortDate), "$count") }
                if (overview.dueNow > 0) Text("Đang đến hạn hôm nay: ${overview.dueNow} mục")
            }

            SectionCard("Từ hay sai") {
                if (overview.frequentWrong.isEmpty()) Text("Chưa có từ nào sai từ 2 lần.")
                overview.frequentWrong.forEach {
                    LabeledValue("${it.word.headword} — ${it.word.meaningVi}", "${it.wrongCount} lần")
                }
            }

            if (japanese != null) {
                SectionCard("Chủ điểm ngữ pháp yếu") {
                    if (japanese.weak.isEmpty()) Text("Chưa có mẫu nào sai từ 2 lần.")
                    japanese.weak.forEach { (pattern, wrong) ->
                        LabeledValue(Furigana.plain(pattern.pattern), "$wrong lần")
                    }
                }
            }
            if (toeic != null) {
                SectionCard("Chủ điểm ngữ pháp yếu") {
                    if (toeic.weak.isEmpty()) Text("Chưa có chủ điểm nào trả lời sai.")
                    toeic.weak.forEach { LabeledValue(it.topic.name, "đúng ${it.accuracy}%") }
                }
                SectionCard("Đúng/sai theo chủ điểm") {
                    if (toeic.stats.isEmpty()) Text("Chưa làm câu nào.")
                    toeic.stats.forEach { LabeledValue(it.topic.name, "${it.correct} đúng · ${it.wrong} sai") }
                }
            }

            SectionCard("Mục đã báo nghi sai") {
                if (overview.reported.isEmpty()) Text("Chưa báo mục nào.")
                overview.reported.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(item.title)
                            if (item.note.isNotBlank()) {
                                Text(item.note, style = MaterialTheme.typography.bodySmall)
                            }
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
}

private data class JapaneseData(
    val day: SkillDay,
    val running: RunningTimer?,
    val weak: List<Pair<GrammarPatternEntity, Int>>,
)

@Composable
private fun ToeicCard(toeic: ToeicOverview, onGrammar: (extra: Boolean) -> Unit) {
    SectionCard("Ngữ pháp TOEIC (${toeic.total} câu đang có)") {
        when {
            toeic.doneToday -> {
                Text("✓ Đã làm xong hôm nay", color = MaterialTheme.colorScheme.primary)
                OutlinedButton({ onGrammar(true) }, Modifier.fillMaxWidth(), enabled = toeic.hasMore) {
                    Text("Học thêm")
                }
            }
            toeic.quota == 0 -> Text("Mức hiện tại đặt 0 câu ngữ pháp mỗi ngày.")
            else -> {
                Button({ onGrammar(false) }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text("Làm câu ngữ pháp")
                }
                Text("Hôm nay: còn ${toeic.remaining} câu · đã làm ${toeic.answeredToday}/${toeic.quota}")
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
            "${overview.quota.newWords} từ mới mỗi ngày$grammar · ôn tối đa ${overview.quota.reviewLimit} mục mỗi phiên"
        )
        val finish = overview.finishDate
        Text(
            when {
                overview.notStarted == 0 -> "Đã học hết số từ hiện có."
                finish == null -> "Với 0 từ mới mỗi ngày thì không học hết được."
                else -> "Dự kiến học hết ${overview.total} từ hiện có vào ${finish.format(fullDate)}."
            }
        )
    }
}

@Composable
private fun Stepper(label: String, value: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, Modifier.weight(1f))
        OutlinedButton({ onChange(value - 1) }, enabled = value > 0) { Text("−") }
        Text("$value")
        OutlinedButton({ onChange(value + 1) }, enabled = value < QuotaRules.MAX_CUSTOM) { Text("+") }
    }
}
