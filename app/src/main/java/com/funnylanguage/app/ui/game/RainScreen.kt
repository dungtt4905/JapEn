package com.funnylanguage.app.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.settings.Settings
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.Cue
import com.funnylanguage.app.domain.Furigana
import com.funnylanguage.app.domain.Part5Progress
import com.funnylanguage.app.domain.RainDeck
import com.funnylanguage.app.domain.RainEvent
import com.funnylanguage.app.domain.RainGame
import com.funnylanguage.app.domain.RainPhase
import com.funnylanguage.app.domain.RainQuestion
import com.funnylanguage.app.domain.RainRules
import com.funnylanguage.app.domain.StudyPart
import com.funnylanguage.app.ui.AppCard
import com.funnylanguage.app.ui.AppIcons
import com.funnylanguage.app.ui.BigButton
import com.funnylanguage.app.ui.Bird
import com.funnylanguage.app.ui.LoadingBird
import com.funnylanguage.app.ui.LocalChirp
import com.funnylanguage.app.ui.LocalExtraColors
import com.funnylanguage.app.ui.Pose
import com.funnylanguage.app.ui.RubyText
import com.funnylanguage.app.ui.SceneBackground
import com.funnylanguage.app.ui.StatTile
import com.funnylanguage.app.ui.accent
import com.funnylanguage.app.ui.scene
import com.funnylanguage.app.ui.voice
import kotlin.math.floor
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private enum class RainScreenPhase { INTRO, PLAYING, OVER }

private enum class RainMode { DEFAULT, PART5 }

/** Ảnh chụp trạng thái trò mỗi khung hình, để Compose biết khi nào vẽ lại. */
private data class RainView(
    val question: RainQuestion? = null,
    val index: Int = 0,
    val phase: RainPhase = RainPhase.FALLING,
    val fall: Float = 0f,
    val lane: Float = 0.5f,
    val chosen: Int? = null,
    val readingChosen: Int? = null,
    val askedReading: Boolean = false,
    val success: Boolean = false,
    val hearts: Int = RainRules.HEARTS,
    val points: Int = 0,
    val combo: Int = 0,
    val gained: Int = 0,
    val time: Float = 0f,
) {
    val revealing get() = phase == RainPhase.REVEAL
    val correct get() = revealing && success
    val choosing get() = phase == RainPhase.FALLING || phase == RainPhase.READING

    companion object {
        fun of(game: RainGame, time: Float) = RainView(
            question = if (game.phase == RainPhase.OVER && game.answers.isEmpty()) null else game.question,
            index = game.index,
            phase = game.phase,
            fall = game.fall,
            lane = game.lane,
            chosen = game.chosen,
            readingChosen = game.readingChosen,
            askedReading = game.askedReading,
            success = game.success,
            hearts = game.hearts,
            points = game.points,
            combo = game.combo,
            gained = game.gained,
            time = time,
        )
    }
}

@Composable
fun RainRoute(container: AppContainer, area: Area, onClose: () -> Unit) {
    // Chỉ khu tiếng Anh có TOEIC để chọn; khu khác vào thẳng chế độ mặc định.
    val choosable = area == Area.EN
    var mode by remember { mutableStateOf(if (choosable) null else RainMode.DEFAULT) }
    val chosen = mode
    if (chosen == null) {
        SceneBackground(area.scene, quiet = true) {
            Menu(onClose) { RainModes { mode = it } }
        }
        return
    }
    key(chosen) {
        val loaded by produceState<RainDeck?>(null) {
            value = if (chosen == RainMode.PART5) container.rain.part5() else container.rain.deck(area)
        }
        val deck = loaded
        if (deck == null) {
            SceneBackground(area.scene, quiet = true) { LoadingBird(Modifier.fillMaxSize()) }
        } else {
            val onBack = if (choosable) ({ mode = null }) else onClose
            RainScreen(container, area, chosen, deck, onBack, onClose)
        }
    }
}

@Composable
private fun RainModes(onChoose: (RainMode) -> Unit) {
    ModeCard("🍃", "Mặc định", "Từ vựng rơi, xen câu ngữ pháp.") { onChoose(RainMode.DEFAULT) }
    ModeCard("📝", "Luyện TOEIC Part 5", "Điền câu từ 10 đề Part 5, có giải thích khi bạn muốn xem.") { onChoose(RainMode.PART5) }
}

@Composable
private fun ModeCard(icon: String, title: String, text: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().hardShadow(),
        shape = PixelShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)),
    ) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(icon, style = MaterialTheme.typography.headlineSmall)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun RainScreen(
    container: AppContainer,
    area: Area,
    mode: RainMode,
    deck: RainDeck,
    onBack: () -> Unit,
    onClose: () -> Unit,
) {
    val part5 = mode == RainMode.PART5
    val settings by container.settings.settings.collectAsState(Settings())
    val bestFlow = remember(mode) { if (part5) container.settings.bestPart5 else container.settings.bestRain(area) }
    val best by bestFlow.collectAsState(0)
    val progress by container.settings.part5.collectAsState(Part5Progress())
    val chirp = LocalChirp.current
    val voice = area.scene.mascot.voice
    val scope = rememberCoroutineScope()

    var phase by remember { mutableStateOf(RainScreenPhase.INTRO) }
    val preview = remember(deck) { deck.deal() }
    var game by remember { mutableStateOf(RainGame(emptyList())) }
    var view by remember { mutableStateOf(RainView()) }
    var paused by remember { mutableStateOf(false) }
    var newBest by remember { mutableStateOf(false) }
    var reviewed by remember { mutableIntStateOf(0) }
    var time by remember { mutableStateOf(0f) }
    var explaining by remember { mutableStateOf(false) }

    fun start() {
        scope.launch {
            // Part 5 dựng lại ván mỗi lần để câu vừa sai được rơi trước.
            game = RainGame((if (part5) container.rain.part5() else deck).deal())
            view = RainView.of(game, time)
            newBest = false
            reviewed = 0
            explaining = false
            phase = RainScreenPhase.PLAYING
        }
    }

    /** Part 5 ghi kết quả ngay từng câu, thoát giữa ván vẫn nhớ. */
    fun saveAnswer(finished: RainGame) {
        if (!part5) return
        val (question, ok) = finished.answers.last()
        scope.launch { container.settings.recordPart5(question.itemId, ok) }
    }

    fun finish(finished: RainGame) {
        chirp(Cue.DONE, voice)
        phase = RainScreenPhase.OVER
        scope.launch {
            if (part5) {
                newBest = container.settings.recordPart5Score(finished.points)
            } else {
                newBest = container.settings.recordRain(area, finished.points)
                reviewed = container.progress.reviewSoon(finished.answers.filter { !it.second }.map { it.first.itemId })
            }
        }
    }

    fun next() {
        val event = game.proceed() ?: return
        explaining = false
        if (event == RainEvent.Over) finish(game)
        view = RainView.of(game, time)
    }

    fun choose(option: Int) {
        if (paused) return
        when (game.choose(option)) {
            RainEvent.Correct -> {
                chirp(Cue.CORRECT, voice)
                saveAnswer(game)
            }
            RainEvent.Wrong -> {
                chirp(Cue.WRONG, voice)
                saveAnswer(game)
            }
            RainEvent.ReadingCorrect, RainEvent.ReadingWrong -> {
                chirp(if (game.success) Cue.CORRECT else Cue.WRONG, voice)
                val question = game.question
                if (!question.sentence) question.reading?.let { reading ->
                    // Tiếng Trung đọc chữ Hán: đưa pinyin cho bộ đọc sẽ bị đánh vần.
                    val text = if (area.japanese) reading else Furigana.spokenFor(question.word, area.speech)
                    container.speaker.speak(text, area.speech)
                }
            }
            else -> return
        }
        view = RainView.of(game, time)
    }

    BackHandler { if (phase == RainScreenPhase.PLAYING) paused = true else onBack() }

    LaunchedEffect(phase, paused, game) {
        if (phase != RainScreenPhase.PLAYING || paused) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (isActive) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1e9f).coerceAtMost(0.05f)
            last = now
            time += dt
            for (event in game.update(dt)) {
                when (event) {
                    RainEvent.Missed -> {
                        chirp(Cue.WRONG, voice)
                        saveAnswer(game)
                    }
                    RainEvent.Over -> finish(game)
                    else -> Unit
                }
            }
            view = RainView.of(game, time)
        }
    }

    SceneBackground(area.scene, quiet = true) {
        when (phase) {
            RainScreenPhase.INTRO -> Menu(onBack) {
                if (part5) {
                    Part5Intro(area, best, progress, preview.size, ::start)
                } else {
                    RainIntro(area, best, preview.size >= 4, settings.parts.has(area, grammarPart(area)), ::start)
                }
            }
            RainScreenPhase.OVER -> Menu(onBack) {
                RainResults(game, area, best, newBest, reviewed, settings.showFurigana, onClose, ::start)
            }
            RainScreenPhase.PLAYING -> Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                val reading = explaining && view.revealing && view.question?.held == true
                Hud(view, onPause = { paused = true })
                Box(
                    Modifier.fillMaxWidth().weight(1f).padding(horizontal = 10.dp)
                        .pixelFrame(),
                ) {
                    Field(view, area, settings.showFurigana)
                    val question = view.question
                    if (reading && question != null) {
                        Explanation(question, view.chosen, Modifier.matchParentSize())
                    }
                }
                if (!reading) Options(view, settings.showFurigana, ::choose)
                if (view.question?.held == true) {
                    // Luôn giữ chỗ cho hai nút để khung trời không co giãn.
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp).height(56.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (view.revealing) {
                            OutlinedButton(
                                { explaining = !explaining },
                                Modifier.weight(1f),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface),
                            ) { Text(if (explaining) "Ẩn giải thích" else "Xem giải thích") }
                            Button(::next, Modifier.weight(1f)) {
                                Text(if (view.hearts <= 0) "Xem kết quả" else "Câu tiếp theo")
                            }
                        }
                    }
                }
            }
        }
    }

    if (paused) {
        AlertDialog(
            onDismissRequest = { paused = false },
            icon = { Bird(area.scene.mascot, Modifier.size(56.dp), pose = Pose.TILT) },
            title = { Text("Tạm dừng") },
            text = { Text("Thoát thì lượt chơi này không được tính điểm.") },
            confirmButton = { TextButton({ paused = false }) { Text("Chơi tiếp") } },
            dismissButton = {
                TextButton({
                    paused = false
                    onBack()
                }) { Text("Thoát") }
            },
        )
    }
}

@Composable
private fun Menu(onClose: () -> Unit, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClose) { Icon(AppIcons.Close, "Đóng") }
            Text("Chữ rơi", style = MaterialTheme.typography.titleLarge)
        }
        content()
    }
}

@Composable
private fun Hud(view: RainView, onPause: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        IconButton(onPause) { Icon(AppIcons.Pause, "Tạm dừng") }
        Text(
            buildString { repeat(RainRules.HEARTS) { append(if (it < view.hearts) "❤" else "♡") } },
            style = MaterialTheme.typography.titleLarge,
            color = Color(0xFFE0475B),
        )
        Text("${view.points} điểm", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        val multiplier = RainRules.multiplier(view.combo)
        if (multiplier > 1) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.padding(end = 8.dp),
            ) {
                Text("×$multiplier", Modifier.padding(horizontal = 12.dp, vertical = 4.dp), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** Khung trời và thẻ nghĩa đang rơi. */
@Composable
private fun Field(view: RainView, area: Area, furigana: Boolean) {
    val scenery = LocalExtraColors.current.scenery
    val success = LocalExtraColors.current.success
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = with(density) { maxWidth.toPx() }
        val height = with(density) { maxHeight.toPx() }
        val ground = with(density) { 44.dp.toPx() }
        PixelSky(view.time, scenery.night, scenery.festive, 44.dp, Modifier.fillMaxSize())

        val question = view.question ?: return@BoxWithConstraints
        var card by remember { mutableStateOf(IntSize.Zero) }
        // Thẻ vừa chạm đáy thì nằm trên mặt đất.
        val travel = (height - ground - card.height).coerceAtLeast(0f)
        val x = (view.lane * width - card.width / 2f).coerceIn(8f, (width - card.width - 8f).coerceAtLeast(8f))
        val y = view.fall * travel
        // Câu có giải thích đứng yên để đọc: không nổ, không rung.
        val burst = view.correct && !question.held
        val pop by animateFloatAsState(if (burst) 1f else 0f, tween(if (burst) 450 else 0), label = "pop")
        val shake = if (view.revealing && !view.correct && !question.held) {
            sin(view.time * 45f) * with(density) { 6.dp.toPx() }
        } else {
            0f
        }
        val danger = view.phase == RainPhase.FALLING && view.fall > 0.7f
        val (fill, ink) = when {
            view.correct -> success.strong to success.onStrong
            view.revealing -> colors.errorContainer to colors.onErrorContainer
            view.phase == RainPhase.READING -> colors.primaryContainer to colors.onPrimaryContainer
            else -> colors.surface to colors.onSurface
        }
        Surface(
            modifier = Modifier
                .offset { IntOffset((x + shake).toInt(), y.toInt()) }
                .widthIn(max = maxWidth * if (question.sentence) 0.94f else 0.78f)
                .hardShadow()
                .onSizeChanged { card = it }
                .graphicsLayer {
                    scaleX = 1f + pop * 0.35f
                    scaleY = 1f + pop * 0.35f
                    alpha = 1f - pop
                },
            shape = PixelShape,
            color = fill,
            contentColor = ink,
            border = BorderStroke(3.dp, if (danger) colors.error else colors.onSurface.copy(alpha = 0.75f)),
        ) {
            Column(
                Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (view.phase == RainPhase.READING && question.sentence) {
                    // Không hiện lại câu: câu đã điền sẽ lộ cách nối.
                    RubyText(question.title.orEmpty(), furigana, style = MaterialTheme.typography.headlineSmall, centered = true)
                    Text("nối với dạng nào?", style = MaterialTheme.typography.labelLarge)
                    return@Column
                }
                if (view.phase == RainPhase.READING) {
                    Text(question.meaning, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                    Text(question.plain, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                    Text("đọc thế nào?", style = MaterialTheme.typography.labelLarge)
                    return@Column
                }
                Text(
                    question.label ?: if (scenery.festive) "🎄" else if (area.japanese) "🌸" else if (area == Area.ZH) "🏮" else "🍃",
                    style = MaterialTheme.typography.labelLarge,
                )
                if (question.sentence) {
                    // Đang hỏi cách nối thì giữ chỗ trống, như trên.
                    val filled = view.revealing && !view.askedReading
                    RubyText(
                        if (filled) question.filled else question.meaning,
                        furigana,
                        style = MaterialTheme.typography.titleMedium,
                        centered = true,
                    )
                } else {
                    Text(
                        question.meaning,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    if (view.revealing && (!view.correct || view.askedReading)) {
                        Spacer(Modifier.height(4.dp))
                        RubyText(question.word, true, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
        if (burst) {
            Text(
                "+${view.gained}",
                Modifier.offset { IntOffset((x + card.width / 2f).toInt(), (y - pop * 120f).toInt()) }
                    .graphicsLayer { alpha = 1f - pop * 0.6f },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = success.strong,
            )
        }
    }
}

/** Bốn từ để chạm, lưới 2×2. */
@Composable
private fun Options(view: RainView, furigana: Boolean, onChoose: (Int) -> Unit) {
    val question = view.question ?: return
    val success = LocalExtraColors.current.success
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val reading = view.askedReading && question.readings != null
        val items = if (reading) question.readings!! else question.options
        val answer = if (reading) question.readingAnswer else question.answer
        val chosen = if (reading) view.readingChosen else view.chosen
        // Đang hỏi chữ thì giấu furigana, để bước hỏi cách đọc còn ý nghĩa.
        val ruby = furigana && (question.sentence || question.readings == null)
        // Cách nối dài hơn từ nên dùng chữ nhỏ hơn.
        val small = question.held || (reading && question.sentence)
        val optionStyle = if (small) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall
        items.withIndex().chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { (i, option) ->
                    val (fill, ink) = when {
                        !view.revealing && reading -> colors.primaryContainer to colors.onPrimaryContainer
                        !view.revealing -> colors.secondaryContainer to colors.onSecondaryContainer
                        i == answer -> success.strong to success.onStrong
                        i == chosen -> colors.error to colors.onError
                        else -> colors.surfaceContainer to colors.onSurfaceVariant
                    }
                    Surface(
                        onClick = { onChoose(i) },
                        enabled = view.choosing,
                        modifier = Modifier.weight(1f).heightIn(min = 76.dp).hardShadow(),
                        shape = PixelShape,
                        color = fill,
                        contentColor = ink,
                        border = BorderStroke(3.dp, colors.onSurface.copy(alpha = 0.7f)),
                    ) {
                        Box(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                            val text = if (question.held) "(${'A' + i}) $option" else option
                            RubyText(text, ruby, style = optionStyle, centered = true)
                        }
                    }
                }
            }
        }
    }
}

// ---------- Mở đầu và kết quả ----------

@Composable
private fun RainIntro(area: Area, best: Int, ready: Boolean, grammar: Boolean, onStart: () -> Unit) {
    AppCard(tree = 2) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Bird(area.scene.mascot, Modifier.size(64.dp), pose = Pose.HAPPY, awake = true)
            Column(Modifier.weight(1f)) {
                Text("Chữ rơi", style = MaterialTheme.typography.titleLarge)
                Text(
                    if (best > 0) "Kỷ lục: $best điểm" else "Chưa có kỷ lục",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Rule("🌸", "Nghĩa tiếng Việt rơi từ trên xuống. Chạm vào từ đúng ở bên dưới trước khi nó chạm đất.")
        if (area.japanese) Rule("あ", "Chọn đúng chữ thì nghĩa dừng lại, chọn tiếp cách đọc để được thêm điểm. Sai cách đọc chỉ mất chuỗi, không mất tim.")
        if (area == Area.ZH) Rule("ā", "Chọn đúng chữ thì nghĩa dừng lại, chọn tiếp pinyin đúng thanh để được thêm điểm. Sai thanh chỉ mất chuỗi, không mất tim.")
        if (grammar && area == Area.JA) Rule("📘", "Xen giữa là câu ngữ pháp có chỗ trống: chọn mẫu đúng, rồi chọn cách nối của mẫu đó.")
        if (grammar && area == Area.EN) Rule("📘", "Xen giữa là câu ngữ pháp có chỗ trống: chọn đáp án đúng.")
        Rule("📚", "Từ đã học rơi trước, hết thì tới từ chưa học.")
        Rule("⚡", "Chạm càng sớm càng nhiều điểm. Đúng liền 3 câu thì điểm nhân lên, tối đa ×${RainRules.MAX_MULTIPLIER}.")
        Rule("❤", "Có ${RainRules.HEARTS} tim. Chạm sai hoặc để nghĩa rơi chạm đất thì mất một tim.")
        Rule("🌱", "Từ trả lời sai được hẹn ôn lại vào ngày mai.")
    }
    if (!ready) AppCard { Text("Chưa đủ từ để chơi. Học thêm vài từ rồi quay lại nhé.") }
    BigButton("Bắt đầu", onStart, enabled = ready, accent = area.accent)
}

@Composable
private fun Part5Intro(area: Area, best: Int, progress: Part5Progress, total: Int, onStart: () -> Unit) {
    AppCard(tree = 2) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Bird(area.scene.mascot, Modifier.size(64.dp), pose = Pose.HAPPY, awake = true)
            Column(Modifier.weight(1f)) {
                Text("TOEIC Part 5", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Đã đúng ${progress.right.size}/$total câu · còn sai ${progress.wrong.size}" +
                        if (best > 0) " · kỷ lục $best điểm" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Rule("📝", "Câu có chỗ trống rơi xuống trong ${RainRules.PART5_FALL_TIME.toInt()} giây. Chọn A, B, C hoặc D.")
        Rule("💡", "Trả lời xong, bấm \"Xem giải thích\" nếu muốn đọc, rồi bấm \"Câu tiếp theo\".")
        Rule("❤", "Có ${RainRules.HEARTS} tim. Chọn sai hoặc để câu rơi chạm đất thì mất một tim.")
        Rule("🌱", "Câu còn sai rơi trước ở ván sau, rồi tới câu chưa làm.")
    }
    BigButton("Bắt đầu", onStart, enabled = total > 0, accent = area.accent)
}

/** Một câu Part 5 làm sai ở màn kết quả; giải thích bấm mới mở. */
@Composable
private fun Part5Review(question: RainQuestion) {
    var open by remember(question.itemId) { mutableStateOf(false) }
    Column {
        question.label?.let { Text(it, style = MaterialTheme.typography.labelLarge) }
        Text(question.filled, style = MaterialTheme.typography.titleMedium)
        Text("Đáp án: ${'A' + question.answer}. ${question.word}", style = MaterialTheme.typography.bodyMedium)
        TextButton({ open = !open }) { Text(if (open) "Ẩn giải thích" else "Xem giải thích") }
        if (open) ExplanationBlocks(question, chosen = null)
    }
}

private fun grammarPart(area: Area) = if (area == Area.EN) StudyPart.PRACTICE else StudyPart.GRAMMAR

@Composable
private fun Rule(icon: String, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(icon, style = MaterialTheme.typography.titleMedium)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun RainResults(
    game: RainGame,
    area: Area,
    best: Int,
    newBest: Boolean,
    reviewed: Int,
    furigana: Boolean,
    onClose: () -> Unit,
    onAgain: () -> Unit,
) {
    val correct = game.answers.count { it.second }
    AppCard(tree = 3) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Bird(area.scene.mascot, Modifier.size(72.dp), pose = Pose.HAPPY, awake = true)
            Text("Hết tim rồi!", style = MaterialTheme.typography.titleMedium)
            Text("${game.points} điểm", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Text(
                if (newBest) "🎉 Kỷ lục mới!" else "Kỷ lục: $best điểm",
                style = MaterialTheme.typography.titleSmall,
                color = if (newBest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("câu đúng", "$correct/${game.answers.size}", Modifier.weight(1f))
            StatTile("chuỗi dài nhất", "${game.bestCombo}", Modifier.weight(1f))
        }
    }
    val wrong = game.answers.filter { !it.second }.map { it.first }.distinctBy { it.itemId }
    if (wrong.any { it.held }) {
        AppCard {
            Text("Câu cần xem lại", style = MaterialTheme.typography.titleMedium)
            wrong.forEach { Part5Review(it) }
        }
    } else if (wrong.isNotEmpty()) {
        AppCard {
            Text("Từ cần xem lại", style = MaterialTheme.typography.titleMedium)
            if (reviewed > 0) {
                Text(
                    "$reviewed từ sẽ được ôn lại vào ngày mai.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            wrong.forEach { q ->
                if (q.sentence) {
                    Column {
                        RubyText(q.filled, true, style = MaterialTheme.typography.titleMedium)
                        q.title?.let { RubyText(it, true, style = MaterialTheme.typography.labelLarge) }
                        RubyText(q.fullMeaning, true, style = MaterialTheme.typography.bodyMedium)
                    }
                    return@forEach
                }
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    RubyText(q.word, true, style = MaterialTheme.typography.titleMedium)
                    Text(q.fullMeaning, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
    BigButton("Chơi lại", onAgain, accent = area.accent)
    OutlinedButton(onClose, Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = MaterialTheme.shapes.medium) {
        Text("Về khu học")
    }
    Spacer(Modifier.height(16.dp))
}
