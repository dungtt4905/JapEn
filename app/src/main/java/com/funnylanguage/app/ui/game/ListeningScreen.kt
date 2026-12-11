package com.funnylanguage.app.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.Cue
import com.funnylanguage.app.domain.Graphic
import com.funnylanguage.app.domain.ListeningQuestion
import com.funnylanguage.app.domain.ListeningSet
import com.funnylanguage.app.domain.SpeechLanguage
import com.funnylanguage.app.domain.ToeicListening
import com.funnylanguage.app.domain.TownState
import com.funnylanguage.app.domain.VoiceRole
import com.funnylanguage.app.platform.Speaker
import com.funnylanguage.app.platform.SpeechLine
import com.funnylanguage.app.ui.AppIcons
import com.funnylanguage.app.ui.BigButton
import com.funnylanguage.app.ui.LocalChirp
import com.funnylanguage.app.ui.LocalExtraColors
import com.funnylanguage.app.ui.accent
import com.funnylanguage.app.ui.scene
import com.funnylanguage.app.ui.voice
import kotlin.random.Random
import kotlinx.coroutines.launch

/** Luyện nghe TOEIC Part 3 và 4 có bảng thông tin: đọc bảng và câu hỏi trước, nghe, trả lời rồi mới xem lời thoại. */
@Composable
internal fun ListeningRoute(container: AppContainer, area: Area, state: TownState, onClose: () -> Unit) {
    var open by remember { mutableStateOf<ListeningSet?>(null) }
    val current = open
    if (current == null) {
        ListeningMenu(state, onClose) { open = it.shuffled(Random.Default) }
    } else {
        key(current.id) {
            ListeningSetView(
                container = container,
                area = area,
                set = current,
                onBack = { open = null },
                onNext = { open = next(current.id, state).shuffled(Random.Default) },
            )
        }
    }
}

/** Bài chưa làm kế tiếp; làm hết rồi thì bài kế tiếp trong danh sách. */
private fun next(id: String, state: TownState): ListeningSet {
    val sets = ToeicListening.sets
    val at = sets.indexOfFirst { it.id == id }
    val after = sets.drop(at + 1) + sets.take(at)
    return after.firstOrNull { it.id !in state.heard } ?: after.first()
}

@Composable
private fun Header(title: String, onClose: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClose) { Icon(AppIcons.Close, "Đóng") }
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun ListeningColumn(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        content()
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ListeningMenu(state: TownState, onClose: () -> Unit, onOpen: (ListeningSet) -> Unit) {
    BackHandler(onBack = onClose)
    ListeningColumn {
        Header("Nghe Part 3 & 4", onClose)
        Text(
            "Mỗi bài có một bảng thông tin và 3 câu hỏi. Mẹo: đọc câu hỏi và lướt bảng trước rồi mới bấm nghe.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ToeicListening.sets.forEach { set ->
            Surface(
                Modifier.fillMaxWidth().hardShadow().clickable { onOpen(set) },
                shape = PixelShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)),
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("Part ${set.part} · ${set.title}", style = MaterialTheme.typography.titleMedium)
                    Text(
                        state.heard[set.id]?.let { "Tốt nhất: đúng $it/${set.questions.size}" } ?: "Chưa làm",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ListeningSetView(
    container: AppContainer,
    area: Area,
    set: ListeningSet,
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    val chirp = LocalChirp.current
    val voice = area.scene.mascot.voice
    val scope = rememberCoroutineScope()
    val chosen = remember { mutableStateListOf<Int>().apply { repeat(set.questions.size) { add(-1) } } }
    var submitted by remember { mutableStateOf(false) }
    var plays by remember { mutableIntStateOf(0) }
    var earned by remember { mutableIntStateOf(0) }
    var noVoice by remember { mutableStateOf(false) }

    fun play(rate: Float) {
        plays++
        container.speaker.speakScript(set.lines.map { SpeechLine(it.text, it.role.pitch) }, SpeechLanguage.EN, rate) {
            noVoice = !it
        }
    }

    fun submit() {
        val correct = set.questions.indices.count { chosen[it] == set.questions[it].answer }
        submitted = true
        container.speaker.stop()
        chirp(if (correct == set.questions.size) Cue.DONE else Cue.CORRECT, voice)
        scope.launch {
            container.settings.updateTown(area) {
                earned = it.listeningReward(set.id, correct, set.questions.size)
                it.finishListening(set.id, correct, set.questions.size)
            }
        }
    }

    DisposableEffect(Unit) { onDispose { container.speaker.stop() } }
    BackHandler(onBack = onBack)
    ListeningColumn {
        Header("Part ${set.part} · ${set.title}", onBack)
        GraphicTable(set.graphic)
        PixelCard {
            Text(
                if (set.part == 3) "Hội thoại giữa hai người." else "Một người nói.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({ play(Speaker.NORMAL_RATE) }) { Text("▶ Nghe") }
                OutlinedButton({ play(Speaker.SLOW_RATE) }) { Text("🐢 Chậm") }
                OutlinedButton({ container.speaker.stop() }) { Text("■ Dừng") }
            }
            Text(
                if (noVoice) {
                    "Máy chưa có giọng đọc tiếng Anh. Cài trong Cài đặt › Chuyển văn bản thành giọng nói."
                } else {
                    "Đã nghe $plays lần. Thi thật chỉ được nghe một lần."
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        set.questions.forEachIndexed { i, question ->
            QuestionCard(i, question, chosen[i], submitted) { chosen[i] = it }
        }
        if (!submitted) {
            BigButton("Nộp bài", ::submit, enabled = chosen.none { it < 0 }, accent = area.accent)
        } else {
            val correct = set.questions.indices.count { chosen[it] == set.questions[it].answer }
            Text(
                "Đúng $correct/${set.questions.size}" + if (earned > 0) " · +$earned 🪙" else "",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Transcript(set)
            BigButton("Bài tiếp theo", onNext, accent = area.accent)
            OutlinedButton(onBack, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Về danh sách") }
        }
    }
}

@Composable
private fun GraphicTable(graphic: Graphic) {
    val line = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
    // Cột chữ dài được chia rộng hơn.
    val weights = graphic.header.indices.map { column ->
        (graphic.rows.map { it[column].length } + graphic.header[column].length).max().coerceIn(5, 22).toFloat()
    }

    @Composable
    fun cells(values: List<String>, header: Boolean) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            values.forEachIndexed { i, value ->
                Text(
                    value,
                    Modifier.weight(weights[i]).fillMaxHeight()
                        .background(if (header) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface)
                        .border(1.dp, line)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (header) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }

    PixelCard {
        Text(graphic.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Column {
            cells(graphic.header, header = true)
            graphic.rows.forEach { cells(it, header = false) }
        }
    }
}

@Composable
private fun QuestionCard(index: Int, question: ListeningQuestion, chosen: Int, submitted: Boolean, onChoose: (Int) -> Unit) {
    val success = LocalExtraColors.current.success
    val colors = MaterialTheme.colorScheme
    PixelCard {
        Text("${index + 1}. ${question.prompt}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        question.options.forEachIndexed { i, option ->
            val (fill, ink) = when {
                submitted && i == question.answer -> success.strong to success.onStrong
                submitted && i == chosen -> colors.error to colors.onError
                i == chosen -> colors.primary to colors.onPrimary
                else -> colors.surfaceContainer to colors.onSurface
            }
            Surface(
                onClick = { onChoose(i) },
                enabled = !submitted,
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                shape = PixelShape,
                color = fill,
                contentColor = ink,
                border = BorderStroke(2.dp, colors.onSurface.copy(alpha = 0.5f)),
            ) {
                Text("(${'A' + i}) $option", Modifier.padding(horizontal = 12.dp, vertical = 10.dp), style = MaterialTheme.typography.bodyLarge)
            }
        }
        if (submitted) Text(question.explanation, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Transcript(set: ListeningSet) {
    PixelCard {
        Text("Lời thoại", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        set.lines.forEach { line ->
            Column(Modifier.padding(vertical = 2.dp)) {
                val who = if (line.role == VoiceRole.NARRATOR) "" else "${line.role.label}: "
                Text(who + line.text, style = MaterialTheme.typography.bodyLarge)
                Text(line.vi, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
