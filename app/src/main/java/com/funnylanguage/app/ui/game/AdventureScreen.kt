package com.funnylanguage.app.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.domain.AdventureGift
import com.funnylanguage.app.domain.AdventureKind
import com.funnylanguage.app.domain.AdventureProgress
import com.funnylanguage.app.domain.AdventureQuestion
import com.funnylanguage.app.domain.AdventureRules
import com.funnylanguage.app.domain.AdventureStage
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.Cue
import com.funnylanguage.app.domain.Furigana
import com.funnylanguage.app.domain.SpeechLanguage
import com.funnylanguage.app.ui.AppIcons
import com.funnylanguage.app.ui.BigButton
import com.funnylanguage.app.ui.Bird
import com.funnylanguage.app.ui.LoadingBird
import com.funnylanguage.app.ui.LocalChirp
import com.funnylanguage.app.ui.LocalExtraColors
import com.funnylanguage.app.ui.Pose
import com.funnylanguage.app.ui.RubyText
import com.funnylanguage.app.ui.SceneBackground
import com.funnylanguage.app.ui.accent
import com.funnylanguage.app.ui.scene
import com.funnylanguage.app.ui.voice
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private sealed interface AdventureView {
    data object Map : AdventureView
    data class Play(val stage: Int) : AdventureView
    data class Done(val stage: Int, val game: AdventureStage, val gift: AdventureGift?, val reviewed: Int) : AdventureView
}

/** Số chặng chưa mở vẫn hiện trước trên bản đồ (đá xám) cho thấy đường còn dài. */
private const val PREVIEW = 6

@Composable
fun AdventureRoute(container: AppContainer, area: Area, onClose: () -> Unit) {
    val stored by container.settings.adventure(area).collectAsState(initial = null)
    val progress = stored
    if (progress == null) {
        SceneBackground(area.scene, quiet = true) { LoadingBird(Modifier.fillMaxSize()) }
        return
    }
    val chirp = LocalChirp.current
    val voice = area.scene.mascot.voice
    val scope = rememberCoroutineScope()
    var view by remember { mutableStateOf<AdventureView>(AdventureView.Map) }
    // Vị trí chim lần cuối hiện trên bản đồ, để khi quay lại thì chim đi tiếp từ đó.
    var birdShown by remember { mutableFloatStateOf(progress.cleared.toFloat()) }
    val today = LocalDate.now(container.clock).toEpochDay()

    fun finish(stage: Int, game: AdventureStage) {
        chirp(Cue.DONE, voice)
        scope.launch {
            val before = progress
            val after = container.settings.recordAdventure(area, stage, game.stars, today)
            val gift = if (stage == before.cleared && after.cleared > before.cleared) AdventureRules.giftFor(stage) else null
            val wrong = game.questions.zip(game.results).filter { !it.second }.map { it.first.itemId }
            val reviewed = container.progress.reviewSoon(wrong)
            view = AdventureView.Done(stage, game, gift, reviewed)
        }
    }

    SceneBackground(area.scene, quiet = true) {
        when (val current = view) {
            AdventureView.Map -> MapView(
                area = area,
                progress = progress,
                today = today,
                birdFrom = birdShown,
                onBirdArrived = { birdShown = it },
                onClose = onClose,
                onPlay = { view = AdventureView.Play(it) },
            )
            is AdventureView.Play -> PlayView(
                container = container,
                area = area,
                stage = current.stage,
                onExit = { view = AdventureView.Map },
                onDone = { finish(current.stage, it) },
            )
            is AdventureView.Done -> DoneView(
                area = area,
                done = current,
                onMap = { view = AdventureView.Map },
                onRetry = { view = AdventureView.Play(current.stage) },
            )
        }
    }
}

// ---------- Bản đồ ----------

@Composable
private fun MapView(
    area: Area,
    progress: AdventureProgress,
    today: Long,
    birdFrom: Float,
    onBirdArrived: (Float) -> Unit,
    onClose: () -> Unit,
    onPlay: (Int) -> Unit,
) {
    BackHandler(onBack = onClose)
    val cleared = progress.cleared
    val newLeft = progress.newLeft(today)
    val bird = remember { Animatable(birdFrom) }
    var time by remember { mutableFloatStateOf(0f) }
    var hint by remember { mutableStateOf<String?>(null) }
    var showNest by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()

    LaunchedEffect(cleared) {
        if (bird.value != cleared.toFloat()) {
            bird.animateTo(cleared.toFloat(), tween(((cleared - bird.value) * 1100).toInt().coerceIn(300, 2500), easing = LinearEasing))
        }
        onBirdArrived(cleared.toFloat())
    }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (isActive) {
            val now = withFrameNanos { it }
            time += ((now - last) / 1e9f).coerceAtMost(0.05f)
            last = now
        }
    }

    fun tap(stage: Int) {
        hint = null
        when {
            stage < cleared -> onPlay(stage)
            stage == cleared && newLeft > 0 -> onPlay(stage)
            stage == cleared -> hint = "Hôm nay đã mở đủ ${AdventureRules.DAILY_NEW} chặng mới. Mai đi tiếp nhé!"
            else -> hint = "Qua chặng ${cleared + 1} trước đã."
        }
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClose) { Icon(AppIcons.Close, "Đóng") }
            Text("Hành trình", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            Text("⭐ ${progress.totalStars}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(end = 8.dp))
        }
        NestBar(progress.gifts, onOpen = { showNest = true })
        Box(Modifier.fillMaxWidth().weight(1f).pixelFrame()) {
            AdventureMap(
                nodes = cleared + 1 + PREVIEW,
                cleared = cleared,
                open = newLeft > 0,
                stars = progress.stars,
                bird = bird.value,
                time = time,
                focus = cleared,
                scroll = scroll,
                onNode = ::tap,
                modifier = Modifier.fillMaxSize(),
            )
        }
        PixelCard {
            Text(
                "Chặng ${cleared + 1} · ${AdventureRules.biome(cleared).title}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                hint ?: if (newLeft > 0) {
                    "Hôm nay còn mở được $newLeft chặng mới. Chạm chặng cũ để chơi lại lấy thêm sao."
                } else {
                    "Hôm nay đã mở đủ ${AdventureRules.DAILY_NEW} chặng mới, mai đi tiếp nhé. Chạm chặng cũ để chơi lại lấy thêm sao."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (newLeft > 0) {
                Spacer(Modifier.height(4.dp))
                BigButton("Đi tiếp", { onPlay(cleared) }, accent = area.accent)
            }
        }
        Spacer(Modifier.height(2.dp))
    }

    if (showNest) NestDialog(progress.gifts) { showNest = false }
}

@Composable
private fun PixelCard(content: @Composable () -> Unit) {
    Surface(
        Modifier.fillMaxWidth().hardShadow(),
        shape = PixelShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { content() }
    }
}

/** Thanh tổ chim: các món đã nhặt; chạm để xem cả bộ sưu tập. */
@Composable
private fun NestBar(gifts: List<AdventureGift>, onOpen: () -> Unit) {
    Surface(
        Modifier.fillMaxWidth().hardShadow().clickable(onClick = onOpen),
        shape = PixelShape,
        color = Color(0xFFF6E7C8),
        contentColor = Color(0xFF4A3420),
        border = BorderStroke(3.dp, Color(0xFF8A6A44)),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("🪺", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.width(8.dp))
            Text(
                if (gifts.isEmpty()) "Tổ còn trống" else gifts.joinToString(" ") { it.icon },
                Modifier.weight(1f),
                style = if (gifts.isEmpty()) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
                maxLines = 1,
            )
            Text("${gifts.size}/${AdventureRules.GIFTS.size}", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun NestDialog(gifts: List<AdventureGift>, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tổ chim") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Cứ qua ${AdventureRules.STAGES_PER_GIFT} chặng, chim nhặt được một món mang về tổ.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdventureRules.GIFTS.forEachIndexed { i, gift ->
                        val owned = i < gifts.size
                        Column(
                            Modifier.width(64.dp).background(
                                if (owned) Color(0xFFF6E7C8) else MaterialTheme.colorScheme.surfaceContainer,
                                PixelShape,
                            ).border(2.dp, if (owned) Color(0xFF8A6A44) else MaterialTheme.colorScheme.outlineVariant, PixelShape)
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(if (owned) gift.icon else "❔", style = MaterialTheme.typography.titleLarge)
                            Text(
                                if (owned) gift.name else "Chặng ${(i + 1) * AdventureRules.STAGES_PER_GIFT}",
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.Center,
                                color = if (owned) Color(0xFF4A3420) else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Đóng") } },
    )
}

// ---------- Chơi một chặng ----------

@Composable
private fun PlayView(
    container: AppContainer,
    area: Area,
    stage: Int,
    onExit: () -> Unit,
    onDone: (AdventureStage) -> Unit,
) {
    BackHandler(onBack = onExit)
    val questions by produceState<List<AdventureQuestion>?>(null, stage) { value = container.adventure.stage(area) }
    val list = questions
    if (list == null) {
        LoadingBird(Modifier.fillMaxSize())
        return
    }
    if (list.size < AdventureRules.STAGE_SIZE) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PixelCard { Text("Chưa đủ từ để đi chặng này. Học thêm vài từ rồi quay lại nhé.") }
            BigButton("Về bản đồ", onExit, accent = area.accent)
        }
        return
    }
    val game = remember(list) { AdventureStage(list) }
    var version by remember { mutableIntStateOf(0) }
    val chirp = LocalChirp.current
    val voice = area.scene.mascot.voice
    val language = if (area == Area.JA) SpeechLanguage.JA else SpeechLanguage.EN

    fun advance() {
        game.next()
        version++
        if (game.finished) onDone(game)
    }

    fun choose(option: Int) {
        val ok = game.choose(option) ?: return
        chirp(if (ok) Cue.CORRECT else Cue.WRONG, voice)
        container.speaker.speak(Furigana.spoken(game.question.word), language)
        version++
    }

    // Đúng thì tự sang câu sau; sai thì chờ bấm "Tiếp" để kịp xem đáp án.
    LaunchedEffect(version) {
        val chosen = game.chosen ?: return@LaunchedEffect
        if (chosen == game.question.answer) {
            delay(1000)
            advance()
        }
    }

    // Đọc [version] để vẽ lại sau mỗi lần trò đổi trạng thái.
    if (version < 0) return
    if (game.finished) return
    val question = game.question
    val chosen = game.chosen
    val revealing = chosen != null

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onExit) { Icon(AppIcons.Close, "Về bản đồ") }
            Text("Chặng ${stage + 1}", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            StageDots(game.questions.size, game.results.toList())
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Bird(area.scene.mascot, Modifier.size(52.dp), pose = if (revealing && chosen != question.answer) Pose.TILT else Pose.HAPPY, awake = true)
            Text(
                AdventureRules.biome(stage).title + " · câu ${game.index + 1}/${game.questions.size}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        PromptCard(question, revealing)
        val success = LocalExtraColors.current.success
        val colors = MaterialTheme.colorScheme
        question.options.forEachIndexed { i, option ->
            val (fill, ink) = when {
                !revealing -> colors.secondaryContainer to colors.onSecondaryContainer
                i == question.answer -> success.strong to success.onStrong
                i == chosen -> colors.error to colors.onError
                else -> colors.surfaceContainer to colors.onSurfaceVariant
            }
            Surface(
                onClick = { choose(i) },
                enabled = !revealing,
                modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).hardShadow(),
                shape = PixelShape,
                color = fill,
                contentColor = ink,
                border = BorderStroke(3.dp, colors.onSurface.copy(alpha = 0.7f)),
            ) {
                Box(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                    when (question.kind) {
                        AdventureKind.MEANING_TO_WORD -> RubyText(option, false, style = MaterialTheme.typography.headlineSmall)
                        AdventureKind.READING -> Text(option, style = MaterialTheme.typography.headlineSmall)
                        AdventureKind.WORD_TO_MEANING -> Text(option, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        if (revealing && chosen != question.answer) BigButton("Tiếp", ::advance, accent = area.accent)
        Spacer(Modifier.height(12.dp))
    }
}

/** Năm ô vuông cho năm câu: xanh đúng, đỏ sai, xám chưa làm. */
@Composable
private fun StageDots(total: Int, results: List<Boolean>) {
    val success = LocalExtraColors.current.success.strong
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(end = 8.dp)) {
        repeat(total) { i ->
            val color = when (results.getOrNull(i)) {
                true -> success
                false -> MaterialTheme.colorScheme.error
                null -> MaterialTheme.colorScheme.outlineVariant
            }
            Box(Modifier.size(14.dp).background(color, PixelShape).border(2.dp, Color(0x66000000), PixelShape))
        }
    }
}

@Composable
private fun PromptCard(question: AdventureQuestion, revealing: Boolean) {
    PixelCard {
        Text(
            when (question.kind) {
                AdventureKind.MEANING_TO_WORD -> "Từ nào có nghĩa là"
                AdventureKind.WORD_TO_MEANING -> "Từ này nghĩa là gì?"
                AdventureKind.READING -> "Đọc thế nào?"
            },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            question.prompt,
            Modifier.fillMaxWidth(),
            style = if (question.kind == AdventureKind.MEANING_TO_WORD) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        if (revealing) {
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.Bottom) {
                RubyText(question.word, true, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.width(10.dp))
                Text(question.meaning, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

// ---------- Kết quả ----------

@Composable
private fun DoneView(area: Area, done: AdventureView.Done, onMap: () -> Unit, onRetry: () -> Unit) {
    BackHandler(onBack = onMap)
    val game = done.game
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        PixelCard {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Bird(area.scene.mascot, Modifier.size(72.dp), pose = if (game.passed) Pose.HAPPY else Pose.TILT, awake = true)
                Text(
                    if (game.passed) "Qua chặng ${done.stage + 1}!" else "Chưa qua chặng ${done.stage + 1}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "★".repeat(game.stars) + "☆".repeat(3 - game.stars),
                    style = MaterialTheme.typography.displaySmall,
                    color = Color(0xFFF2B01E),
                )
                Text("Đúng ${game.correct}/${game.questions.size} câu", style = MaterialTheme.typography.titleMedium)
                if (!game.passed) {
                    Text(
                        "Cần đúng ít nhất ${AdventureRules.PASS} câu để qua.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        done.gift?.let { gift ->
            Surface(
                Modifier.fillMaxWidth().hardShadow(),
                shape = PixelShape,
                color = Color(0xFFF6E7C8),
                contentColor = Color(0xFF4A3420),
                border = BorderStroke(3.dp, Color(0xFF8A6A44)),
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(gift.icon, style = MaterialTheme.typography.displaySmall)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Chim nhặt được ${gift.name}!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Đã mang về tổ.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        val wrong = game.questions.zip(game.results).filter { !it.second }.map { it.first }.distinctBy { it.itemId }
        if (wrong.isNotEmpty()) {
            PixelCard {
                Text("Từ cần xem lại", style = MaterialTheme.typography.titleMedium)
                if (done.reviewed > 0) {
                    Text(
                        "${done.reviewed} từ sẽ được ôn lại vào ngày mai.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                wrong.forEach { q ->
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RubyText(q.word, true, style = MaterialTheme.typography.titleMedium)
                        Text(q.meaning, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        if (game.passed) {
            BigButton("Về bản đồ", onMap, accent = area.accent)
        } else {
            BigButton("Thử lại", onRetry, accent = area.accent)
            OutlinedButton(onMap, Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = MaterialTheme.shapes.medium) {
                Text("Về bản đồ")
            }
        }
    }
}
