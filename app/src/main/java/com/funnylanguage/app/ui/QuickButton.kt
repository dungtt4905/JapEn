package com.funnylanguage.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.settings.Music
import com.funnylanguage.app.data.settings.Settings
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val BUTTON = 60.dp
private val PANEL = 272.dp

/**
 * Nút tròn nổi trên mọi màn hình, kéo thả được: bấm để bật tắt nhanh chế độ tối, Giáng sinh,
 * nhạc nền, tiếng chim và tiếng chạm. Không dùng đến một lúc thì mờ đi.
 */
@Composable
fun QuickButton(container: AppContainer) {
    val loaded by container.settings.settings.collectAsState(null)
    val settings: Settings = loaded ?: return
    val music by container.music.music.collectAsState(Music())
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val night = LocalExtraColors.current.scenery.night

    var open by remember { mutableStateOf(false) }
    // Vị trí đang kéo, theo tỷ lệ 0..1 của vùng đặt được; null thì dùng vị trí đã lưu.
    var dragged by remember { mutableStateOf<Offset?>(null) }
    var touched by remember { mutableIntStateOf(0) }
    var awake by remember { mutableStateOf(true) }
    LaunchedEffect(touched, open) {
        awake = true
        delay(3_000)
        if (!open) awake = false
    }
    val fade by animateFloatAsState(if (awake || open) 1f else 0.5f, label = "fade")
    BackHandler(enabled = open) { open = false }

    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(6.dp)) {
        val rangeX = with(density) { (maxWidth - BUTTON).toPx() }.coerceAtLeast(1f)
        val rangeY = with(density) { (maxHeight - BUTTON).toPx() }.coerceAtLeast(1f)
        val at = dragged ?: Offset(settings.quickX, settings.quickY)
        val x = at.x * rangeX
        val y = at.y * rangeY
        val current by rememberUpdatedState(at)

        if (open) {
            // Chạm ra ngoài bảng thì đóng.
            Box(Modifier.fillMaxSize().clickable(interactionSource = null, indication = null) { open = false })
            var panelHeight by remember { mutableIntStateOf(0) }
            val gap = with(density) { 8.dp.toPx() }
            val buttonPx = with(density) { BUTTON.toPx() }
            val panelPx = with(density) { PANEL.toPx() }
            val fullWidth = with(density) { maxWidth.toPx() }
            val panelX = (if (at.x > 0.5f) x + buttonPx - panelPx else x).coerceIn(0f, maxOf(0f, fullWidth - panelPx))
            // Nút ở nửa dưới thì bảng mở lên trên.
            val panelY = if (at.y > 0.5f) y - panelHeight - gap else y + buttonPx + gap
            Card(
                Modifier.offset { IntOffset(panelX.roundToInt(), panelY.roundToInt()) }
                    .width(PANEL)
                    .onSizeChanged { panelHeight = it.height }
                    // Lúc chưa đo xong chiều cao thì ẩn để không nháy sai chỗ.
                    .alpha(if (panelHeight == 0) 0f else 1f),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    QuickRow("Chế độ tối", night && !settings.christmas) {
                        scope.launch { container.settings.setDarkMode(it) }
                    }
                    QuickRow("Giáng sinh", settings.christmas) {
                        scope.launch { container.settings.setChristmas(it) }
                    }
                    QuickRow(
                        "Nhạc nền",
                        music.enabled && music.tracks.isNotEmpty(),
                        enabled = music.tracks.isNotEmpty(),
                    ) { scope.launch { container.music.setEnabled(it) } }
                    if (music.tracks.isEmpty()) {
                        Text(
                            "Chọn file nhạc trong Cài đặt để bật.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    QuickRow("Tiếng chim", settings.birdSounds) {
                        scope.launch { container.settings.setBirdSounds(it) }
                    }
                    QuickRow("Tiếng lá khi chạm", settings.touchSounds) {
                        scope.launch { container.settings.setTouchSounds(it) }
                    }
                }
            }
        }

        Box(
            Modifier
                .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                .size(BUTTON)
                // Làm mờ từng nét vẽ; mờ cả lớp sẽ cắt bóng đổ thành một ô vuông.
                .graphicsLayer {
                    alpha = fade
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                }
                .pointerInput(rangeX, rangeY) {
                    detectDragGestures(
                        onDragStart = {
                            open = false
                            touched++
                        },
                        onDragEnd = {
                            val end = current
                            scope.launch {
                                container.settings.setQuickPosition(end.x, end.y)
                                dragged = null
                            }
                            touched++
                        },
                        onDragCancel = { dragged = null },
                    ) { change, amount ->
                        change.consume()
                        dragged = Offset(
                            (current.x + amount.x / rangeX).coerceIn(0f, 1f),
                            (current.y + amount.y / rangeY).coerceIn(0f, 1f),
                        )
                    }
                }
                // Viền trắng và nền cam hồng để không lẫn với các chú chim trang trí.
                .shadow(if (awake || open) 8.dp else 0.dp, CircleShape)
                .background(Brush.linearGradient(listOf(Color(0xFFFFB02E), Color(0xFFF4527A))), CircleShape)
                .border(3.dp, Color.White, CircleShape)
                .clickable(onClickLabel = "Mở bảng bật tắt nhanh") {
                    open = !open
                    touched++
                }
                .semantics { contentDescription = "Nút bật tắt nhanh" },
            contentAlignment = Alignment.Center,
        ) {
            Bird(
                BirdKind.KOTORI,
                Modifier.size(44.dp),
                pose = if (open) Pose.HAPPY else Pose.PERCH,
                // Mở bảng ban đêm thì chim thức dậy.
                awake = open,
            )
        }
    }
}

@Composable
private fun QuickRow(label: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(Modifier.heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        Switch(checked, onChange, Modifier.semantics { contentDescription = label }, enabled = enabled)
    }
}
