package com.funnylanguage.app.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.settings.Settings
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.readingLabel
import com.funnylanguage.app.domain.ChunkedSentence
import com.funnylanguage.app.domain.Cue
import com.funnylanguage.app.domain.ScrambleRules
import com.funnylanguage.app.ui.AppCard
import com.funnylanguage.app.ui.AppIcons
import com.funnylanguage.app.ui.BigButton
import com.funnylanguage.app.ui.Bird
import com.funnylanguage.app.ui.FuriganaToggle
import com.funnylanguage.app.ui.LoadingBird
import com.funnylanguage.app.ui.LocalChirp
import com.funnylanguage.app.ui.LocalExtraColors
import com.funnylanguage.app.ui.Pose
import com.funnylanguage.app.ui.RoundedProgress
import com.funnylanguage.app.ui.RubyText
import com.funnylanguage.app.ui.SceneBackground
import com.funnylanguage.app.ui.StatTile
import com.funnylanguage.app.ui.accent
import com.funnylanguage.app.ui.scene
import com.funnylanguage.app.ui.session.speakAloud
import com.funnylanguage.app.ui.voice
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Gold = Color(0xFFF2C14E)
private val OnGold = Color(0xFF3B2A00)

@Composable
fun ScrambleRoute(container: AppContainer, area: Area, onClose: () -> Unit) {
    val sentences by produceState<List<ChunkedSentence>?>(null, area) { value = container.scramble.sentences(area) }
    val list = sentences
    if (list == null) {
        SceneBackground(area.scene, quiet = true) { LoadingBird(Modifier.fillMaxSize()) }
        return
    }
    val game = remember(list) { ScrambleGame(list) }
    ScrambleScreen(container, area, game, enough = list.size >= 5, onClose = onClose)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScrambleScreen(container: AppContainer, area: Area, game: ScrambleGame, enough: Boolean, onClose: () -> Unit) {
    val settings by container.settings.settings.collectAsState(Settings())
    val best by container.settings.bestScramble(area).collectAsState(0)
    val scene = area.scene
    val chirp = LocalChirp.current
    val voice = scene.mascot.voice
    val scope = rememberCoroutineScope()
    var paused by remember { mutableStateOf(false) }
    var newBest by remember { mutableStateOf(false) }
    var reviewed by remember { mutableIntStateOf(0) }
    val playing = game.phase in setOf(ScramblePhase.PLAYING, ScramblePhase.SOLVED, ScramblePhase.MISSED)

    BackHandler { if (playing) paused = true else onClose() }

    // Đồng hồ chỉ chạy khi đang xếp và không mở hộp hỏi thoát.
    LaunchedEffect(game.phase, paused) {
        if (game.phase != ScramblePhase.PLAYING || paused) return@LaunchedEffect
        var last = withFrameMillis { it }
        while (true) {
            val now = withFrameMillis { it }
            game.tick(now - last)
            last = now
        }
    }
    LaunchedEffect(game.mistakes) { if (game.mistakes > 0) chirp(Cue.WRONG, voice) }
    LaunchedEffect(game.phase) {
        when (game.phase) {
            ScramblePhase.SOLVED -> {
                chirp(Cue.CORRECT, voice)
                delay(1_200)
                game.next()
            }
            ScramblePhase.OVER -> {
                chirp(Cue.DONE, voice)
                newBest = container.settings.recordScramble(area, game.score)
                reviewed = container.progress.reviewSoon(game.missed.map { it.source.itemId })
            }
            else -> Unit
        }
    }

    SceneBackground(scene, quiet = true) {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            topBar = {
                TopAppBar(
                    title = { if (playing) Hud(game) else Text("Xếp câu tốc độ") },
                    navigationIcon = {
                        IconButton({ if (playing) paused = true else onClose() }) { Icon(AppIcons.Close, "Đóng") }
                    },
                    actions = {
                        if (area.ruby) {
                            FuriganaToggle(settings.showFurigana, area.readingLabel) { scope.launch { container.settings.setShowFurigana(it) } }
                        }
                        Spacer(Modifier.width(8.dp))
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                )
            },
        ) { padding ->
            Column(
                Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when (game.phase) {
                    ScramblePhase.INTRO -> Intro(area, best, enough) {
                        newBest = false
                        reviewed = 0
                        game.start()
                    }
                    ScramblePhase.OVER -> Results(game, area, best, newBest, reviewed, settings.showFurigana, container, onClose) {
                        newBest = false
                        reviewed = 0
                        game.start()
                    }
                    else -> Play(game, area, settings.showFurigana, container)
                }
            }
        }
    }

    if (paused) {
        AlertDialog(
            onDismissRequest = { paused = false },
            icon = { Bird(scene.mascot, Modifier.size(56.dp), pose = Pose.TILT) },
            title = { Text("Tạm dừng") },
            text = { Text("Đồng hồ đang dừng. Thoát thì ván này không được tính điểm.") },
            confirmButton = { TextButton({ paused = false }) { Text("Chơi tiếp") } },
            dismissButton = {
                TextButton({
                    paused = false
                    onClose()
                }) { Text("Thoát") }
            },
        )
    }
}

/** Đồng hồ, điểm và combo trên thanh tiêu đề. */
@Composable
private fun Hud(game: ScrambleGame) {
    val seconds = ((game.remaining + 999) / 1000).toInt()
    val low = game.remaining < 15_000
    Column(Modifier.padding(end = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "${seconds}s",
                style = MaterialTheme.typography.titleMedium,
                color = if (low) MaterialTheme.colorScheme.error else Color.Unspecified,
            )
            Text("${game.score} điểm", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            val multiplier = ScrambleRules.multiplier(game.combo)
            if (multiplier > 1) {
                Surface(shape = RoundedCornerShape(50), color = Gold, contentColor = OnGold) {
                    Text(
                        "Combo ×$multiplier",
                        Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
        RoundedProgress(
            game.remaining / ScrambleRules.START_MILLIS.toFloat(),
            color = if (low) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun Intro(area: Area, best: Int, enough: Boolean, onStart: () -> Unit) {
    AppCard(tree = 2) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Bird(area.scene.mascot, Modifier.size(64.dp), pose = Pose.HAPPY)
            Column(Modifier.weight(1f)) {
                Text("Xếp câu tốc độ", style = MaterialTheme.typography.titleLarge)
                Text(
                    if (best > 0) "Kỷ lục: $best điểm" else "Chưa có kỷ lục",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Rule("⏱", "Có ${ScrambleRules.START_MILLIS / 1000} giây. Xếp đúng một câu được cộng giờ, sai bị trừ ${ScrambleRules.WRONG_MILLIS / 1000} giây.")
        Rule("🔥", "Đúng ngay lần đầu liên tiếp thì điểm được nhân, tối đa ×${ScrambleRules.MAX_MULTIPLIER}.")
        Rule("🧩", "Càng chơi câu càng nhiều mảnh, có mảnh mồi không thuộc câu, rồi ẩn luôn bản dịch.")
        Rule("⭐", "Câu vàng: chỉ được kiểm tra một lần, không gợi ý, nhưng điểm ×3.")
        Rule("🎧", "Kẹt thì nghe đọc cả câu hoặc mở một mảnh, đổi lại bị trừ giờ.")
        Rule("🌱", "Câu sai sẽ hẹn từ của câu đó ôn lại vào ngày mai.")
    }
    if (!enough) {
        AppCard {
            Text("Chưa đủ câu ví dụ để chơi. Học thêm vài từ rồi quay lại nhé.")
        }
    }
    BigButton("Bắt đầu", onStart, enabled = enough, accent = area.accent)
}

@Composable
private fun Rule(icon: String, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(icon, style = MaterialTheme.typography.titleMedium)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Play(game: ScrambleGame, area: Area, furigana: Boolean, container: AppContainer) {
    val board = game.board ?: return
    val puzzle = board.puzzle
    val sentence = puzzle.sentence
    val context = LocalContext.current
    val success = LocalExtraColors.current.success
    val colors = MaterialTheme.colorScheme
    val done = game.phase != ScramblePhase.PLAYING

    // Rung khung câu khi xếp sai.
    val shake = remember { Animatable(0f) }
    LaunchedEffect(game.mistakes) {
        if (game.mistakes == 0) return@LaunchedEffect
        shake.snapTo(1f)
        shake.animateTo(0f, spring(dampingRatio = 0.2f, stiffness = Spring.StiffnessMedium))
    }

    if (puzzle.golden) {
        Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = Gold, contentColor = OnGold) {
            Text(
                "⭐ Câu vàng · chỉ kiểm tra một lần · điểm ×3",
                Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }

    // Bản dịch: ẩn ở mức khó, mở thì mất giờ.
    if (game.translationShown || done) {
        Text(sentence.source.translation, style = MaterialTheme.typography.titleMedium)
    } else {
        OutlinedButton(
            game::showTranslation,
            Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = MaterialTheme.shapes.medium,
        ) { Text("Xem nghĩa câu (−${ScrambleRules.TRANSLATION_MILLIS / 1000} giây)") }
    }

    // Khung câu: các ô theo thứ tự, chạm mảnh đã đặt để gỡ ra.
    AppCard(
        Modifier.graphicsLayer { translationX = shake.value * 18.dp.toPx() * if (game.mistakes % 2 == 0) 1 else -1 },
        color = if (game.phase == ScramblePhase.SOLVED) success.soft else colors.surfaceContainerLow,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Xếp thành câu",
                Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                color = colors.primary,
            )
            Bird(
                area.scene.mascot,
                Modifier.size(36.dp),
                pose = when (game.phase) {
                    ScramblePhase.SOLVED -> Pose.HAPPY
                    ScramblePhase.MISSED -> Pose.TILT
                    else -> if (board.attempts > 0) Pose.TILT else Pose.PERCH
                },
                awake = true,
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.Bottom,
        ) {
            val firstEmpty = board.placed.indexOfFirst { it == null }
            board.placed.indices.forEach { slot ->
                val piece = board.piece(slot)
                when {
                    game.phase == ScramblePhase.MISSED -> Piece(
                        puzzle.answer[slot], furigana,
                        color = if (slot in board.locked) success.soft else colors.errorContainer,
                        contentColor = if (slot in board.locked) success.onSoft else colors.onErrorContainer,
                    )
                    piece == null -> EmptySlot(active = slot == firstEmpty)
                    slot in board.locked || game.phase == ScramblePhase.SOLVED -> Piece(
                        piece.text, furigana, color = success.soft, contentColor = success.onSoft,
                    )
                    else -> Piece(
                        piece.text, furigana,
                        color = colors.secondaryContainer,
                        contentColor = colors.onSecondaryContainer,
                        onClick = { game.tapSlot(slot) },
                    )
                }
            }
            if (sentence.tail.isNotEmpty()) {
                Text(sentence.tail, Modifier.padding(bottom = 10.dp), style = MaterialTheme.typography.titleLarge)
            }
        }
        if (board.attempts > 0 && game.phase == ScramblePhase.PLAYING) {
            val left = ScrambleRules.MAX_ATTEMPTS - board.attempts
            Text(
                "Mảnh xanh đã đúng chỗ. Còn $left lần thử.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        AnimatedVisibility(
            game.phase == ScramblePhase.SOLVED,
            enter = fadeIn(tween(150)) + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "+${game.lastPoints} điểm",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = success.strong,
                )
                Text("+${game.lastBonus / 1000} giây", style = MaterialTheme.typography.titleSmall, color = success.strong)
            }
        }
    }

    when (game.phase) {
        ScramblePhase.PLAYING -> {
            // Khay mảnh: chạm để đặt vào ô trống đầu tiên.
            FlowRow(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                itemVerticalAlignment = Alignment.Bottom,
            ) {
                board.pool.forEach { piece ->
                    Piece(
                        piece.text, furigana,
                        color = colors.primaryContainer,
                        contentColor = colors.onPrimaryContainer,
                        elevated = true,
                        onClick = { game.tapPiece(piece.id) },
                    )
                }
            }
            if (!puzzle.golden) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        {
                            if (game.listen()) {
                                speakAloud(context, container.speaker, sentence.source.text, sentence.source.language)
                            }
                        },
                        Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Icon(AppIcons.VolumeUp, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Nghe (−${ScrambleRules.LISTEN_MILLIS / 1000}s)")
                    }
                    OutlinedButton(
                        game::revealPiece,
                        Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = MaterialTheme.shapes.medium,
                    ) { Text("Mở 1 mảnh (−${ScrambleRules.LISTEN_MILLIS / 1000}s)") }
                }
            }
        }
        ScramblePhase.MISSED -> {
            AppCard(color = colors.surfaceContainer) {
                Text("Câu đúng", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RubyText(sentence.source.text, furigana, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    IconButton({ speakAloud(context, container.speaker, sentence.source.text, sentence.source.language) }) {
                        Icon(AppIcons.VolumeUp, "Nghe câu")
                    }
                }
            }
            BigButton("Câu tiếp", game::next, accent = area.accent)
        }
        else -> Unit
    }
}

/** Một mảnh câu. Không có [onClick] thì chỉ để xem. */
@Composable
private fun Piece(
    text: String,
    furigana: Boolean,
    color: Color,
    contentColor: Color,
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val chirp = LocalChirp.current
    val content = @Composable {
        Box(
            Modifier.heightIn(min = 46.dp).widthIn(min = 44.dp).padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            RubyText(text, furigana, style = MaterialTheme.typography.titleMedium.copy(color = contentColor))
        }
    }
    val shape = RoundedCornerShape(12.dp)
    if (onClick == null) {
        Surface(shape = shape, color = color, contentColor = contentColor, content = content)
    } else {
        Surface(
            onClick = onClick,
            shape = shape,
            color = color,
            contentColor = contentColor,
            shadowElevation = if (elevated) 2.dp else 0.dp,
            border = if (elevated) BorderStroke(1.dp, contentColor.copy(alpha = 0.15f)) else null,
            content = content,
        )
    }
}

/** Ô trống viền nét đứt; ô sẽ nhận mảnh kế tiếp có viền đậm hơn. */
@Composable
private fun EmptySlot(active: Boolean) {
    val color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    Box(
        Modifier.size(width = 56.dp, height = 46.dp).drawBehind {
            drawRoundRect(
                color = color,
                cornerRadius = CornerRadius(12.dp.toPx()),
                style = Stroke(
                    width = (if (active) 2.dp else 1.5.dp).toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())),
                ),
            )
        },
    )
}

@Composable
private fun Results(
    game: ScrambleGame,
    area: Area,
    best: Int,
    newBest: Boolean,
    reviewed: Int,
    furigana: Boolean,
    container: AppContainer,
    onClose: () -> Unit,
    onAgain: () -> Unit,
) {
    val context = LocalContext.current
    val hop = remember { Animatable(0f) }
    LaunchedEffect(newBest) {
        if (!newBest) return@LaunchedEffect
        hop.snapTo(1f)
        hop.animateTo(0f, spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessLow))
    }
    AppCard(tree = 3) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Bird(
                area.scene.mascot,
                Modifier.size(72.dp).graphicsLayer { translationY = -hop.value * 24.dp.toPx() },
                pose = Pose.HAPPY,
                awake = true,
            )
            Text("Hết giờ!", style = MaterialTheme.typography.titleMedium)
            Text("${game.score} điểm", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Text(
                if (newBest) "🎉 Kỷ lục mới!" else "Kỷ lục: $best điểm",
                style = MaterialTheme.typography.titleSmall,
                color = if (newBest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("câu đúng", "${game.solved}", Modifier.weight(1f))
            StatTile("combo dài nhất", "${game.bestCombo}", Modifier.weight(1f))
            StatTile("câu sai", "${game.missed.size}", Modifier.weight(1f))
        }
    }
    if (game.missed.isNotEmpty()) {
        AppCard {
            Text("Câu cần xem lại", style = MaterialTheme.typography.titleMedium)
            if (reviewed > 0) {
                Text(
                    "$reviewed mục sẽ được ôn lại vào ngày mai.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            game.missed.distinctBy { it.source.text }.forEach { sentence ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        RubyText(sentence.source.text, furigana, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            sentence.source.translation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton({ speakAloud(context, container.speaker, sentence.source.text, sentence.source.language) }) {
                        Icon(AppIcons.VolumeUp, "Nghe câu")
                    }
                }
            }
        }
    }
    BigButton("Chơi lại", onAgain, accent = area.accent)
    OutlinedButton(onClose, Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = MaterialTheme.shapes.medium) {
        Text("Về khu học")
    }
}
