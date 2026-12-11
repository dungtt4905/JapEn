package com.funnylanguage.app.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.settings.Settings
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.ChoiceField
import com.funnylanguage.app.domain.CountField
import com.funnylanguage.app.domain.Cue
import com.funnylanguage.app.domain.FormTask
import com.funnylanguage.app.domain.Furigana
import com.funnylanguage.app.domain.ItemsField
import com.funnylanguage.app.domain.PayTask
import com.funnylanguage.app.domain.SpeechLanguage
import com.funnylanguage.app.domain.TownContent
import com.funnylanguage.app.domain.TownField
import com.funnylanguage.app.domain.TownMoney
import com.funnylanguage.app.domain.TownPlace
import com.funnylanguage.app.domain.TownRules
import com.funnylanguage.app.domain.TownShift
import com.funnylanguage.app.domain.TownState
import com.funnylanguage.app.domain.TownTask
import com.funnylanguage.app.domain.WayTask
import com.funnylanguage.app.platform.Speaker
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
import kotlinx.coroutines.launch

private sealed interface TownView {
    data object Street : TownView
    data object Listening : TownView
    data class Work(val place: TownPlace, val tasks: List<TownTask>) : TownView
    data class Done(val place: TownPlace, val shift: TownShift, val earned: Int, val levelUp: Int?) : TownView
}

private val CUSTOMERS = listOf("👩", "👨", "👵", "👴", "🧑‍💼", "👧", "👦", "🧑‍🎓", "👩‍🦰", "🧔")

/** Màu mái hiên từng nơi (hai sọc). */
private fun TownPlace.awning(): Pair<Color, Color> = when (this) {
    TownPlace.FOOD -> Color(0xFFD9534F) to Color(0xFFFFF4E6)
    TownPlace.SHOP -> Color(0xFF3A8FD9) to Color(0xFFFFFFFF)
    TownPlace.WAY -> Color(0xFF4CAF6A) to Color(0xFFF3FFE8)
    TownPlace.TRAVEL -> Color(0xFF7A5BC7) to Color(0xFFF2ECFF)
    TownPlace.STYLE -> Color(0xFFE58A2E) to Color(0xFFFFF3E2)
    TownPlace.CARE -> Color(0xFF2EAAA0) to Color(0xFFE6FFFB)
    TownPlace.HOTEL -> Color(0xFFB0476E) to Color(0xFFFFEAF2)
}

@Composable
fun TownRoute(container: AppContainer, area: Area, onClose: () -> Unit) {
    val stored by container.settings.town(area).collectAsState(initial = null)
    val settings by container.settings.settings.collectAsState(Settings())
    val state = stored
    if (state == null) {
        SceneBackground(area.scene, quiet = true) { LoadingBird(Modifier.fillMaxSize()) }
        return
    }
    val chirp = LocalChirp.current
    val voice = area.scene.mascot.voice
    val scope = rememberCoroutineScope()
    var view by remember { mutableStateOf<TownView>(TownView.Street) }

    fun start(place: TownPlace) {
        view = TownView.Work(place, TownContent.shift(place, area, state.level(place, area)))
    }

    fun finish(place: TownPlace, shift: TownShift) {
        chirp(Cue.DONE, voice)
        scope.launch {
            val before = state.level(place, area)
            var earned = 0
            val after = container.settings.updateTown(area) {
                earned = TownRules.earned(shift.correct, shift.tasks.size, it.listenOnly)
                it.finishShift(place, shift.correct, shift.tasks.size)
            }
            val level = after.level(place, area)
            view = TownView.Done(place, shift, earned, level.takeIf { it > before })
        }
    }

    SceneBackground(area.scene, quiet = true) {
        when (val current = view) {
            TownView.Street -> StreetView(
                area = area,
                state = state,
                onClose = onClose,
                onListenOnly = { on -> scope.launch { container.settings.updateTown(area) { it.copy(listenOnly = on) } } },
                onUnlock = { place -> scope.launch { container.settings.updateTown(area) { it.unlock(place) ?: it } } },
                onStart = ::start,
                onListening = { view = TownView.Listening },
            )
            TownView.Listening -> ListeningRoute(container, area, state) { view = TownView.Street }
            is TownView.Work -> WorkView(
                container = container,
                area = area,
                place = current.place,
                tasks = current.tasks,
                listenOnly = state.listenOnly,
                furigana = settings.showFurigana,
                onExit = { view = TownView.Street },
                onDone = { finish(current.place, it) },
            )
            is TownView.Done -> DoneView(
                area = area,
                done = current,
                furigana = settings.showFurigana,
                onSpeak = { text ->
                    val language = if (area.japanese) SpeechLanguage.JA else SpeechLanguage.EN
                    container.speaker.speak(Furigana.spokenFor(text, language), language)
                },
                onStreet = { view = TownView.Street },
                onAgain = { start(current.place) },
            )
        }
    }
}

// ---------- Con phố ----------

@Composable
private fun StreetView(
    area: Area,
    state: TownState,
    onClose: () -> Unit,
    onListenOnly: (Boolean) -> Unit,
    onUnlock: (TownPlace) -> Unit,
    onStart: (TownPlace) -> Unit,
    onListening: () -> Unit,
) {
    BackHandler(onBack = onClose)
    var asking by remember { mutableStateOf<TownPlace?>(null) }
    var hint by remember { mutableStateOf<String?>(null) }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClose) { Icon(AppIcons.Close, "Đóng") }
            Text("Phố của chim", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            CoinBadge(state.coins)
        }
        Box(Modifier.fillMaxWidth().aspectRatio(2.6f).pixelFrame()) { StreetBanner(Modifier.fillMaxSize()) }
        if (area == Area.EN) {
            Box(Modifier.clickable(onClick = onListening)) {
                PixelCard {
                    Text("🎧 Nghe Part 3 & 4", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Hội thoại và bài nói dài, vừa nghe vừa tra bảng thông tin như đề TOEIC.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        PixelCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Chỉ nghe", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Giấu câu của khách đến khi trả lời xong. Xu nhận được ×${TownRules.LISTEN_MULTIPLIER}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(state.listenOnly, onListenOnly)
            }
        }
        hint?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }
        TownPlace.entries.chunked(2).forEach { pair ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { place ->
                    PlaceCard(area, place, state, Modifier.weight(1f).fillMaxHeight()) {
                        hint = null
                        when {
                            state.isOpen(place) -> onStart(place)
                            state.coins >= place.cost -> asking = place
                            else -> hint = "Cần ${place.cost} 🪙 để mở ${place.title(area)}. Làm thêm vài ca nhé!"
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Text(
            "Mỗi ca ${TownRules.SHIFT} khách. Đúng một khách được ${TownRules.REWARD} 🪙, đúng cả ca thêm ${TownRules.PERFECT_BONUS} 🪙. " +
                "Cứ ${TownRules.SHIFTS_PER_LEVEL} ca ở một nơi thì lên cấp: câu dài hơn, nhiều chi tiết hơn." +
                when (area) {
                    Area.JA -> " Cấp 4 khách nói kính ngữ, phải suy ra đáp án."
                    Area.EN -> " Cấp 4 là đoạn dài, phải suy ra đáp án."
                    else -> ""
                },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
    }
    asking?.let { place ->
        AlertDialog(
            onDismissRequest = { asking = null },
            title = { Text("Mở ${place.title(area)}?") },
            text = { Text("Dùng ${place.cost} 🪙 để mở ${place.icon(area)} ${place.title(area)}. Bạn đang có ${state.coins} 🪙.") },
            confirmButton = {
                TextButton({ onUnlock(place); asking = null }) { Text("Mở") }
            },
            dismissButton = { TextButton({ asking = null }) { Text("Để sau") } },
        )
    }
}

@Composable
private fun CoinBadge(coins: Int) {
    Surface(
        Modifier.padding(end = 8.dp).hardShadow(),
        shape = PixelShape,
        color = Color(0xFFFFF1C2),
        contentColor = Color(0xFF5A4210),
        border = BorderStroke(2.dp, Color(0xFFB8892A)),
    ) {
        Text("🪙 $coins", Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun PlaceCard(area: Area, place: TownPlace, state: TownState, modifier: Modifier, onClick: () -> Unit) {
    val open = state.isOpen(place)
    val (stripe, light) = place.awning()
    Surface(
        modifier.hardShadow().clickable(onClick = onClick),
        shape = PixelShape,
        color = if (open) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)),
    ) {
        Column {
            // Mái hiên sọc kiểu cửa hàng, có mép răng cưa.
            Box(
                Modifier.fillMaxWidth().height(22.dp).drawBehind {
                    val bands = 8
                    val w = size.width / bands
                    val body = size.height * 0.7f
                    for (i in 0 until bands) {
                        val color = if (!open) Color(0xFFB0B4BA).takeIf { i % 2 == 0 } ?: Color(0xFFE2E4E8)
                        else if (i % 2 == 0) stripe else light
                        drawRect(color, Offset(i * w, 0f), Size(w + 1f, body))
                        drawRect(color, Offset(i * w + w * 0.2f, body), Size(w * 0.6f, size.height - body))
                    }
                },
            )
            Column(
                Modifier.fillMaxWidth().padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(place.icon(area), style = MaterialTheme.typography.headlineMedium)
                Text(
                    place.title(area),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                if (open) {
                    val level = state.level(place, area)
                    Text(
                        "Cấp $level" + if (level < TownRules.maxLevel(area)) " · ${state.shiftsAt(place)} ca" else " · tối đa",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        "🔒 ${place.cost} 🪙",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (state.coins >= place.cost) Color(0xFF8A5A00) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Dãy nhà pixel: trời, mái nhà, cửa sổ sáng, vỉa hè và đường. */
@Composable
private fun StreetBanner(modifier: Modifier) {
    Canvas(modifier) {
        val px = size.width / 104f
        fun cell(x: Int, y: Int, w: Int, h: Int, color: Color) =
            drawRect(color, Offset(x * px, y * px), Size(w * px + 0.5f, h * px + 0.5f))
        val rows = (size.height / px).toInt() + 1
        cell(0, 0, 104, rows, Color(0xFF9FD8F5))
        cell(0, 0, 104, 6, Color(0xFF8BCDEF))
        // Mây.
        listOf(10 to 5, 58 to 3, 86 to 7).forEach { (x, y) ->
            cell(x, y, 10, 2, Color.White); cell(x + 2, y - 1, 6, 1, Color.White); cell(x + 1, y + 2, 8, 1, Color(0xFFE3F3FC))
        }
        val ground = rows - 9
        val houses = listOf(
            Triple(2, 14, Color(0xFFE9C46A)), Triple(17, 12, Color(0xFFF4A261)), Triple(30, 16, Color(0xFFA8DADC)),
            Triple(47, 13, Color(0xFFF1B5C4)), Triple(61, 15, Color(0xFFB8E0A2)), Triple(77, 12, Color(0xFFCDB4DB)),
            Triple(90, 13, Color(0xFFFFD6A5)),
        )
        val awnings = TownPlace.entries.map { it.awning().first }
        houses.forEachIndexed { i, (x, w, wall) ->
            val h = 14 + (i * 5) % 7
            val top = ground - h
            cell(x, top, w, h, wall)
            cell(x - 1, top - 2, w + 2, 2, Color(0xFF6B4F3A))
            // Cửa sổ.
            var wy = top + 2
            while (wy < ground - 8) {
                var wx = x + 2
                while (wx + 3 <= x + w - 1) {
                    cell(wx, wy, 3, 3, Color(0xFFFFF3B0)); cell(wx, wy + 1, 3, 1, Color(0xFFF2D06B))
                    wx += 5
                }
                wy += 5
            }
            // Mái hiên sọc và cửa.
            for (s in 0 until w) cell(x + s, ground - 7, 1, 2, if (s % 2 == 0) awnings[i] else Color.White)
            cell(x + w / 2 - 2, ground - 5, 4, 5, Color(0xFF5A3E2B))
        }
        cell(0, ground, 104, 3, Color(0xFFC9C3B8))
        cell(0, ground + 3, 104, rows, Color(0xFF6E7378))
        for (x in 2 until 104 step 10) cell(x, ground + 5, 5, 1, Color(0xFFF3F3F3))
        // Cây và chim nhỏ trên vỉa hè.
        listOf(14, 44, 74).forEach { x ->
            cell(x, ground - 6, 3, 6, Color(0xFF7A5230)); cell(x - 2, ground - 11, 7, 6, Color(0xFF4E9A4A)); cell(x - 1, ground - 12, 5, 1, Color(0xFF66B35E))
        }
        cell(56, ground - 3, 4, 3, Color(0xFF5BB8E8)); cell(59, ground - 3, 1, 1, Color(0xFF1E1E1E)); cell(60, ground - 2, 1, 1, Color(0xFFFF9F2E))
    }
}

// ---------- Một ca làm ----------

@Composable
private fun WorkView(
    container: AppContainer,
    area: Area,
    place: TownPlace,
    tasks: List<TownTask>,
    listenOnly: Boolean,
    furigana: Boolean,
    onExit: () -> Unit,
    onDone: (TownShift) -> Unit,
) {
    BackHandler(onBack = onExit)
    val shift = remember(tasks) { TownShift(tasks) }
    var version by remember { mutableIntStateOf(0) }
    val chirp = LocalChirp.current
    val voice = area.scene.mascot.voice
    val language = if (area.japanese) SpeechLanguage.JA else SpeechLanguage.EN
    fun say(slow: Boolean = false) {
        container.speaker.speak(Furigana.spokenFor(shift.task.speech, language), language, if (slow) Speaker.SLOW_RATE else Speaker.NORMAL_RATE)
    }
    LaunchedEffect(shift.index) { if (!shift.finished) say() }
    if (version < 0 || shift.finished) return
    val index = shift.index
    val task = shift.task
    val answered = shift.answered
    val ok = shift.results.getOrNull(index)

    // Câu trả lời đang nhập của khách hiện tại.
    val form = remember(index) {
        mutableStateListOf<List<Int>>().apply { (task as? FormTask)?.fields?.forEach { add(it.blank()) } }
    }
    val paid = remember(index) { mutableStateListOf<TownMoney>() }
    var spot by remember(index) { mutableIntStateOf(-1) }
    val ready = when (task) {
        is FormTask -> task.fields.zip(form).all { (f, v) ->
            when (f) {
                is ChoiceField -> v[0] >= 0
                is ItemsField -> v.sum() > 0
                is CountField -> true
            }
        }
        is PayTask -> paid.isNotEmpty()
        is WayTask -> spot >= 0
    }
    fun submit() {
        val correct = when (task) {
            is FormTask -> task.isCorrect(form.toList())
            is PayTask -> task.isCorrect(paid.map { it.value })
            is WayTask -> task.isCorrect(spot)
        }
        shift.submit(correct)
        chirp(if (correct) Cue.CORRECT else Cue.WRONG, voice)
        version++
    }
    fun next() {
        shift.next()
        version++
        if (shift.finished) onDone(shift)
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onExit) { Icon(AppIcons.Close, "Về phố") }
            Text(
                "${place.icon(area)} ${place.title(area)}",
                Modifier.weight(1f).padding(end = 8.dp),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            StageDots(shift.tasks.size, shift.results.toList())
        }
        CustomerBubble(
            customer = CUSTOMERS[(index * 3 + place.ordinal) % CUSTOMERS.size],
            task = task,
            hidden = listenOnly && !answered,
            furigana = furigana,
            onReplay = { say() },
            onSlow = { say(slow = true) },
        )
        if (answered) ResultCard(area, task, ok == true)
        when (task) {
            is FormTask -> FormInput(task, form, answered, furigana)
            is PayTask -> PayInput(task, paid, answered)
            is WayTask -> WayInput(task, spot, answered) { spot = it }
        }
        if (!answered) {
            BigButton("Xong", ::submit, enabled = ready, accent = area.accent)
        } else {
            BigButton(if (index + 1 < shift.tasks.size) "Khách tiếp theo" else "Hết ca", ::next, accent = area.accent)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun CustomerBubble(
    customer: String,
    task: TownTask,
    hidden: Boolean,
    furigana: Boolean,
    onReplay: () -> Unit,
    onSlow: () -> Unit,
) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.size(56.dp).background(Color(0xFFF6E7C8), PixelShape).border(3.dp, Color(0xFF8A6A44), PixelShape),
            contentAlignment = Alignment.Center,
        ) { Text(customer, style = MaterialTheme.typography.headlineMedium) }
        Surface(
            Modifier.weight(1f).hardShadow(),
            shape = PixelShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)),
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hidden) {
                    Text("• • •", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Chỉ nghe: câu sẽ hiện sau khi trả lời.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    RubyText(task.speech, furigana, style = MaterialTheme.typography.titleMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallPixelButton("🔊 Nghe lại", onReplay)
                    SmallPixelButton("🐢 Chậm", onSlow)
                }
            }
        }
    }
}

@Composable
private fun SmallPixelButton(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = PixelShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)),
    ) {
        Text(label, Modifier.padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun ResultCard(area: Area, task: TownTask, ok: Boolean) {
    val success = LocalExtraColors.current.success
    Surface(
        Modifier.fillMaxWidth().hardShadow(),
        shape = PixelShape,
        color = if (ok) success.strong else MaterialTheme.colorScheme.errorContainer,
        contentColor = if (ok) success.onStrong else MaterialTheme.colorScheme.onErrorContainer,
        border = BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Bird(area.scene.mascot, Modifier.size(44.dp), pose = if (ok) Pose.HAPPY else Pose.TILT, awake = true)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(if (ok) "Đúng rồi! Khách vui lắm." else "Chưa đúng", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(task.meaning, style = MaterialTheme.typography.bodyMedium)
                if (!ok) Text(task.answerText(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ---------- Phiếu ----------

@Composable
private fun FormInput(task: FormTask, form: MutableList<List<Int>>, answered: Boolean, furigana: Boolean) {
    task.fields.forEachIndexed { i, field ->
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(field.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FieldInput(field, form[i], answered, furigana) { form[i] = it }
        }
    }
}

@Composable
private fun FieldInput(field: TownField, value: List<Int>, answered: Boolean, furigana: Boolean, onChange: (List<Int>) -> Unit) {
    val success = LocalExtraColors.current.success
    val colors = MaterialTheme.colorScheme
    when (field) {
        is ChoiceField -> FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            field.options.forEachIndexed { i, option ->
                val chosen = value[0] == i
                val (fill, ink) = when {
                    answered && i == field.answer -> success.strong to success.onStrong
                    answered && chosen -> colors.error to colors.onError
                    chosen -> colors.primary to colors.onPrimary
                    else -> colors.surface to colors.onSurface
                }
                Surface(
                    onClick = { onChange(listOf(i)) },
                    enabled = !answered,
                    modifier = Modifier.heightIn(min = 44.dp).widthIn(min = 56.dp),
                    shape = PixelShape,
                    color = fill,
                    contentColor = ink,
                    border = BorderStroke(2.dp, colors.onSurface.copy(alpha = 0.6f)),
                ) {
                    Box(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                        RubyText(option, furigana, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
        is CountField -> {
            val wrong = answered && !field.isCorrect(value)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stepper(value[0], field.max, answered) { onChange(listOf(it)) }
                if (answered) {
                    Text(
                        if (wrong) "Đúng là ${field.answer}" else "✓",
                        color = if (wrong) colors.error else success.strong,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        is ItemsField -> {
            val tiles = field.items.indices.toList()
            tiles.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { i ->
                        val count = value[i]
                        val right = field.answer[i]
                        val border = when {
                            answered && count == right && right > 0 -> success.strong
                            answered && count != right -> colors.error
                            count > 0 -> colors.primary
                            else -> colors.onSurface.copy(alpha = 0.5f)
                        }
                        Surface(
                            onClick = { if (count < field.max) onChange(value.toMutableList().also { it[i] = count + 1 }) },
                            enabled = !answered,
                            modifier = Modifier.weight(1f).hardShadow(),
                            shape = PixelShape,
                            color = if (count > 0) colors.primaryContainer else colors.surface,
                            border = BorderStroke(3.dp, border),
                        ) {
                            Column(Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(field.items[i].icon, style = MaterialTheme.typography.headlineSmall)
                                RubyText(field.items[i].name, furigana, style = MaterialTheme.typography.labelLarge, centered = true)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (count > 0 && !answered) {
                                        Text(
                                            "−",
                                            Modifier.clickable { onChange(value.toMutableList().also { it[i] = count - 1 }) }
                                                .padding(horizontal = 8.dp),
                                            style = MaterialTheme.typography.titleLarge,
                                        )
                                    }
                                    Text("×$count", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                if (answered && count != right) {
                                    Text("cần ×$right", style = MaterialTheme.typography.labelMedium, color = colors.error)
                                }
                            }
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            if (!answered) {
                Text(
                    "Chạm món để thêm, chạm − để bớt.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Stepper(value: Int, max: Int, locked: Boolean, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        StepButton("−", !locked && value > 0) { onChange(value - 1) }
        Text("$value", Modifier.width(40.dp), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
        StepButton("+", !locked && value < max) { onChange(value + 1) }
    }
}

@Composable
private fun StepButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(48.dp),
        shape = PixelShape,
        color = if (enabled) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)),
    ) {
        Box(contentAlignment = Alignment.Center) { Text(label, style = MaterialTheme.typography.headlineSmall) }
    }
}

// ---------- Trả tiền ----------

@Composable
private fun PayInput(task: PayTask, paid: MutableList<TownMoney>, answered: Boolean) {
    val total = paid.sumOf { it.value }
    Text(task.hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    PixelCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Đã đưa: ", style = MaterialTheme.typography.titleMedium)
            Text(task.currency.format(total), Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            if (paid.isNotEmpty() && !answered) TextButton({ paid.clear() }) { Text("Xoá hết") }
        }
        if (paid.isEmpty()) {
            Text("Chạm tiền bên dưới để đưa cho nhân viên.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                paid.forEachIndexed { i, money ->
                    MoneyPiece(money, small = true, enabled = !answered) { paid.removeAt(i) }
                }
            }
            if (!answered) Text("Chạm tờ hoặc đồng đã đưa để lấy lại.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (!answered) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            task.money.forEach { money -> MoneyPiece(money, small = false, enabled = true) { paid += money } }
        }
    }
}

@Composable
private fun MoneyPiece(money: TownMoney, small: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val yen = money.label.endsWith("円")
    val (fill, edge) = when {
        money.bill && yen && money.value >= 5000 -> Color(0xFFC9B3E6) to Color(0xFF6E4E9E)
        money.bill -> Color(0xFFB7DFB0) to Color(0xFF3F7A38)
        // Đồng: 10 yên và 1 xu; vàng: 5 và 500 yên; còn lại bạc.
        (yen && money.value == 10) || (!yen && money.value == 1) -> Color(0xFFD99A5B) to Color(0xFF8A5527)
        yen && (money.value == 5 || money.value == 500) -> Color(0xFFF2CF62) to Color(0xFFA0791A)
        else -> Color(0xFFE3E6EA) to Color(0xFF7D848C)
    }
    val shape = if (money.bill) PixelShape else CircleShape
    val modifier = if (money.bill) {
        if (small) Modifier.size(52.dp, 28.dp) else Modifier.size(84.dp, 46.dp)
    } else {
        if (small) Modifier.size(40.dp) else Modifier.size(62.dp)
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = shape,
        color = fill,
        contentColor = Color(0xFF2B2B2B),
        border = BorderStroke(if (small) 2.dp else 3.dp, edge),
    ) {
        Box(contentAlignment = Alignment.Center) {
            // Đồng nhỏ trong khay chỉ ghi số cho vừa.
            Text(
                if (small && !money.bill) money.label.removeSuffix("円") else money.label,
                style = if (small) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

// ---------- Hỏi đường ----------

@Composable
private fun WayInput(task: WayTask, chosen: Int, answered: Boolean, onChoose: (Int) -> Unit) {
    if (!answered) {
        Text(
            "Chim đứng ở dưới, mặt hướng lên. Nghe chỉ đường rồi chạm điểm đến.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    val success = LocalExtraColors.current.success.strong
    val error = MaterialTheme.colorScheme.error
    val primary = MaterialTheme.colorScheme.primary
    // Toạ độ phố: x từ -0.6 đến columns-0.4, y từ -1.2 đến rows-0.4.
    val spanX = task.columns + 0.2f
    val spanY = task.rows + 0.8f
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(spanX / spanY).pixelFrame()) {
        val cellDp = maxWidth / spanX
        Canvas(Modifier.fillMaxSize()) {
            val cell = size.width / spanX
            fun at(x: Float, y: Float) = Offset((x + 0.6f) * cell, (task.rows - 0.4f - y) * cell)
            drawWayMap(task, cell, ::at)
            if (answered) {
                val points = task.route.map { at(it.x.toFloat(), it.y.toFloat()) } +
                    task.spots[task.answer].let { at(it.x, it.y) }
                for (i in 0 until points.size - 1) {
                    drawLine(Color(0xFFFFC93C), points[i], points[i + 1], strokeWidth = cell * 0.12f, cap = StrokeCap.Round)
                }
            }
            drawBirdMarker(at(task.start.x.toFloat(), task.start.y.toFloat()), cell)
        }
        task.spots.forEachIndexed { i, spot ->
            val size = cellDp * 0.4f
            val fill = when {
                answered && i == task.answer -> success
                answered && i == chosen -> error
                i == chosen -> primary
                else -> Color.White
            }
            val ink = if (fill == Color.White) Color(0xFF2B2B2B) else Color.White
            Surface(
                onClick = { onChoose(i) },
                enabled = !answered,
                modifier = Modifier
                    .offset(cellDp * (spot.x + 0.6f) - size / 2, cellDp * (task.rows - 0.4f - spot.y) - size / 2)
                    .size(size),
                shape = CircleShape,
                color = fill,
                contentColor = ink,
                border = BorderStroke(3.dp, Color(0xFF2E3440)),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("${'A' + i}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun DrawScope.drawWayMap(task: WayTask, cell: Float, at: (Float, Float) -> Offset) {
    drawRect(Color(0xFF8FCB72))
    val roofs = listOf(Color(0xFFE76F51), Color(0xFF8AB6D6), Color(0xFFF4A261), Color(0xFFB5838D), Color(0xFF9DB17C), Color(0xFFE9C46A))
    // Khối nhà giữa các con phố.
    for (bx in -1 until task.columns) for (by in -1 until task.rows) {
        if (bx == -1 || by == -1 || bx == task.columns - 1 || by == task.rows - 1) continue
        val corner = at(bx + 0.18f, by + 0.82f)
        val side = cell * 0.64f
        val roof = roofs[((bx * 7 + by * 3) % roofs.size + roofs.size) % roofs.size]
        drawRect(Color(0xFF5A4A3A), corner + Offset(cell * 0.04f, cell * 0.04f), Size(side, side))
        drawRect(roof, corner, Size(side, side))
        drawRect(roof.copy(alpha = 1f).let { Color(it.red * 0.8f, it.green * 0.8f, it.blue * 0.8f) }, corner + Offset(0f, side * 0.5f), Size(side, side * 0.5f))
    }
    // Cây trang trí ở mép.
    for (x in 0 until task.columns - 1) {
        drawCircle(Color(0xFF4E9A4A), cell * 0.16f, at(x + 0.5f, task.rows - 0.6f + 0.25f))
        drawCircle(Color(0xFF4E9A4A), cell * 0.16f, at(x + 0.5f, -0.75f))
    }
    val road = Color(0xFF6E7378)
    val width = cell * 0.32f
    for (x in 0 until task.columns) drawLine(road, at(x.toFloat(), 0f), at(x.toFloat(), (task.rows - 1).toFloat()), width, StrokeCap.Square)
    for (y in 0 until task.rows) drawLine(road, at(0f, y.toFloat()), at((task.columns - 1).toFloat(), y.toFloat()), width, StrokeCap.Square)
    drawLine(road, at(task.start.x.toFloat(), task.start.y.toFloat() - 0.2f), at(task.start.x.toFloat(), 0f), width, StrokeCap.Square)
    // Vạch giữa đường.
    val dash = Color(0xFFE8E8E8)
    for (x in 0 until task.columns) for (y in 0 until task.rows - 1) {
        drawLine(dash, at(x.toFloat(), y + 0.35f), at(x.toFloat(), y + 0.65f), cell * 0.03f)
    }
    for (y in 0 until task.rows) for (x in 0 until task.columns - 1) {
        drawLine(dash, at(x + 0.35f, y.toFloat()), at(x + 0.65f, y.toFloat()), cell * 0.03f)
    }
    // Đánh dấu ngã tư.
    for (x in 0 until task.columns) for (y in 0 until task.rows) {
        drawCircle(Color(0xFF5B6066), width * 0.5f, at(x.toFloat(), y.toFloat()), style = Stroke(cell * 0.02f))
    }
}

/** Chim xanh nhìn lên, kèm mũi tên hướng đi. */
private fun DrawScope.drawBirdMarker(center: Offset, cell: Float) {
    val r = cell * 0.2f
    drawCircle(Color(0xFF23301A), r * 1.15f, center)
    drawCircle(Color(0xFF5BB8E8), r, center)
    drawCircle(Color.White, r * 0.28f, center + Offset(-r * 0.4f, -r * 0.3f))
    drawCircle(Color.White, r * 0.28f, center + Offset(r * 0.4f, -r * 0.3f))
    drawCircle(Color(0xFF1E1E1E), r * 0.13f, center + Offset(-r * 0.4f, -r * 0.35f))
    drawCircle(Color(0xFF1E1E1E), r * 0.13f, center + Offset(r * 0.4f, -r * 0.35f))
    drawCircle(Color(0xFFFF9F2E), r * 0.18f, center + Offset(0f, -r * 0.75f))
}

// ---------- Hết ca ----------

@Composable
private fun DoneView(
    area: Area,
    done: TownView.Done,
    furigana: Boolean,
    onSpeak: (String) -> Unit,
    onStreet: () -> Unit,
    onAgain: () -> Unit,
) {
    BackHandler(onBack = onStreet)
    val shift = done.shift
    val perfect = shift.correct == shift.tasks.size
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        PixelCard {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Bird(area.scene.mascot, Modifier.size(72.dp), pose = if (shift.correct * 2 >= shift.tasks.size) Pose.HAPPY else Pose.TILT, awake = true)
                Text("Hết ca ở ${done.place.title(area)}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Phục vụ đúng ${shift.correct}/${shift.tasks.size} khách", style = MaterialTheme.typography.titleMedium)
                Text("+${done.earned} 🪙", style = MaterialTheme.typography.displaySmall, color = Color(0xFFB8892A), fontWeight = FontWeight.Bold)
                if (perfect) Text("Không sai khách nào: thưởng thêm ${TownRules.PERFECT_BONUS} 🪙", style = MaterialTheme.typography.bodyMedium)
            }
        }
        done.levelUp?.let { level ->
            Surface(
                Modifier.fillMaxWidth().hardShadow(),
                shape = PixelShape,
                color = Color(0xFFF6E7C8),
                contentColor = Color(0xFF4A3420),
                border = BorderStroke(3.dp, Color(0xFF8A6A44)),
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("⬆️", style = MaterialTheme.typography.displaySmall)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("${done.place.title(area)} lên cấp $level!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Khách sẽ nói câu dài hơn, nhiều chi tiết hơn.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        val wrong = shift.tasks.zip(shift.results).filter { !it.second }.map { it.first }
        if (wrong.isNotEmpty()) {
            PixelCard {
                Text("Câu cần nghe lại", style = MaterialTheme.typography.titleMedium)
                wrong.forEach { task ->
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) {
                            RubyText(task.speech, furigana, style = MaterialTheme.typography.bodyLarge)
                            Text(task.meaning, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        SmallPixelButton("🔊") { onSpeak(task.speech) }
                    }
                }
            }
        }
        BigButton("Làm ca nữa", onAgain, accent = area.accent)
        OutlinedButton(onStreet, Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = MaterialTheme.shapes.medium) {
            Text("Về phố")
        }
    }
}
