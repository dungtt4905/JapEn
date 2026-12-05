package com.funnylanguage.app.ui.game

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.funnylanguage.app.domain.AdventureRules
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/** Số điểm ảnh theo chiều ngang của bản đồ. */
private const val COLUMNS = 72
/** Khoảng cách dọc (điểm ảnh) giữa hai chặng. */
private const val NODE_GAP = 26
private const val MARGIN_BOTTOM = 26
private const val MARGIN_TOP = 40

/** Vị trí các chặng trên bản đồ (đơn vị điểm ảnh), chặng 0 ở dưới cùng, đi dần lên. */
private object MapLayout {
    fun rows(nodes: Int) = MARGIN_BOTTOM + MARGIN_TOP + (nodes - 1) * NODE_GAP
    fun nodeY(stage: Float, rows: Int) = rows - MARGIN_BOTTOM - stage * NODE_GAP
    fun stageAt(wy: Float, rows: Int) = (rows - MARGIN_BOTTOM - wy) / NODE_GAP
    fun pathX(stage: Float) = COLUMNS / 2f + sin(stage * 0.85f) * 17f + sin(stage * 0.31f + 1f) * 4f
}

/**
 * Bản đồ pixel của trò "Hành trình": con đường uốn lượn qua các vùng, chặng đã qua màu vàng kèm sao,
 * chặng kế tiếp nhấp nháy, chặng chưa mở là đá xám, phía trên cùng chìm trong sương. [bird] là vị trí chim
 * (số chặng, có thể lẻ khi đang đi). Lần đầu hiện, bản đồ cuộn tới chặng [focus].
 */
@Composable
fun AdventureMap(
    nodes: Int,
    cleared: Int,
    open: Boolean,
    stars: List<Int>,
    bird: Float,
    time: Float,
    focus: Int,
    scroll: ScrollState,
    onNode: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val holder = remember { arrayOfNulls<MapScene>(1) }
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val cell = with(density) { maxWidth.toPx() } / COLUMNS
        val viewHeight = with(density) { maxHeight.toPx() }
        val rows = MapLayout.rows(nodes)
        val contentHeight = with(density) { (rows * cell).toDp() }

        LaunchedEffect(cell, viewHeight) {
            val target = MapLayout.nodeY(focus.toFloat(), rows) * cell - viewHeight * 0.6f
            scroll.scrollTo(target.roundToInt().coerceAtLeast(0))
        }

        Canvas(Modifier.fillMaxSize()) {
            val viewRows = ceil(size.height / cell).toInt() + 2
            val start = floor(scroll.value / cell).toInt()
            val scene = holder[0]?.takeIf { it.h == viewRows } ?: MapScene(COLUMNS, viewRows).also { holder[0] = it }
            scene.render(start, rows, nodes, cleared, open, stars, bird, time)
            drawImage(
                scene.image,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(COLUMNS, viewRows),
                dstOffset = IntOffset(0, (start * cell - scroll.value).roundToInt()),
                dstSize = IntSize(size.width.roundToInt(), (viewRows * cell).roundToInt()),
                filterQuality = FilterQuality.None,
            )
        }
        Box(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Box(
                Modifier.fillMaxWidth().height(contentHeight).pointerInput(nodes, rows, cell) {
                    detectTapGestures { pos ->
                        val wx = pos.x / cell
                        val wy = pos.y / cell
                        val nearest = (0 until nodes).minByOrNull {
                            hypot(wx - MapLayout.pathX(it.toFloat()), wy - MapLayout.nodeY(it.toFloat(), rows))
                        } ?: return@detectTapGestures
                        val distance = hypot(wx - MapLayout.pathX(nearest.toFloat()), wy - MapLayout.nodeY(nearest.toFloat(), rows))
                        if (distance < 8f) onNode(nearest)
                    }
                },
            )
        }
    }
}

private fun c(v: Long) = v.toInt()

private class MapBiome(
    val ground: Int,
    val speck: Int,
    val accent: Int,
    val path: Int,
    val edge: Int,
)

private val BIOMES = arrayOf(
    // Đồng cỏ.
    MapBiome(c(0xFF7CC46E), c(0xFF64AE5E), c(0xFFFFE07A), c(0xFFE2C48E), c(0xFFB89A66)),
    // Rừng anh đào.
    MapBiome(c(0xFF9BCF84), c(0xFFF4B6CB), c(0xFFFBD3E1), c(0xFFE8CFA0), c(0xFFC0A276)),
    // Bờ biển.
    MapBiome(c(0xFFF2DDA4), c(0xFFE2C784), c(0xFFFFFFFF), c(0xFFB07A4E), c(0xFF8A5A36)),
    // Núi đá.
    MapBiome(c(0xFF9AA58E), c(0xFF7E8A74), c(0xFFB9C0B0), c(0xFFC9B99A), c(0xFF9E8F72)),
    // Xứ tuyết.
    MapBiome(c(0xFFEFF5FB), c(0xFFD4E2EE), c(0xFFFFFFFF), c(0xFFC7D6E6), c(0xFFA9BCD3)),
)
private const val BEACH = 2

private val MAP_BAYER = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)
private fun bayer(x: Int, y: Int) = (MAP_BAYER[(y and 3) * 4 + (x and 3)] + 0.5f) / 16f

private fun noise(i: Int): Float {
    val v = sin(i * 12.9898f) * 43758.547f
    return v - floor(v)
}

private const val WHITE = -1

/** Hình chim 7×6 nhìn sang phải: G thân, H đỉnh đầu sáng, L cánh, B bụng, W mắt trắng, K con ngươi, O mỏ, Y chân. */
private val BIRD = listOf(
    "..HHH..",
    ".GGGWK.",
    "GGGGGGO",
    "GLLBBB.",
    ".GBBB..",
    "..Y.Y..",
)

private class MapScene(val w: Int, val h: Int) {
    private val buf = IntArray(w * h)
    private val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val image = bitmap.asImageBitmap()

    private fun set(x: Int, y: Int, color: Int) {
        if (x in 0 until w && y in 0 until h) buf[y * w + x] = color
    }

    private fun biomeIndex(stage: Float): Int {
        val b = floor(stage.coerceAtLeast(0f) / AdventureRules.STAGES_PER_BIOME).toInt()
        return b % BIOMES.size
    }

    private fun shore(wy: Int) = 50f + sin(wy * 0.12f) * 3f

    fun render(start: Int, rows: Int, nodes: Int, cleared: Int, open: Boolean, stars: List<Int>, bird: Float, time: Float) {
        val wave = floor(time * 2f).toInt()
        for (r in 0 until h) {
            val wy = start + r
            val s = MapLayout.stageAt(wy.toFloat(), rows)
            val bf = s.coerceAtLeast(0f) / AdventureRules.STAGES_PER_BIOME
            val bi = floor(bf).toInt()
            val frac = bf - bi
            val fog = ((s - (nodes - 1) - 0.4f) / 1.2f).coerceIn(0f, 1f)
            val px = MapLayout.pathX(s)
            val future = s > cleared + 0.05f
            for (x in 0 until w) {
                var b = bi
                if (frac > 0.88f && (frac - 0.88f) / 0.12f > bayer(x, wy)) b = bi + 1
                val biomeIdx = b % BIOMES.size
                val biome = BIOMES[biomeIdx]
                val n = noise(x * 73 + wy * 151)
                var color = when {
                    n > 0.985f -> biome.accent
                    n > 0.93f -> biome.speck
                    else -> biome.ground
                }
                if (biomeIdx == BEACH) {
                    val edge = shore(wy)
                    when {
                        x > edge + 1 -> color = if ((wy + wave) % 7 == 0 && noise(x + wy * 3) > 0.5f) c(0xFFBFE8F7) else c(0xFF4FB3E0)
                        x > edge -> color = WHITE
                    }
                }
                val d = abs(x + 0.5f - px)
                if (d <= 2.3f) {
                    if (!future) color = biome.path
                    else if (wy % 4 < 2) color = blend(biome.path, biome.ground)
                } else if (d <= 3.3f && !future) {
                    color = biome.edge
                }
                if (fog > 0f && bayer(x, wy) < fog) color = c(0xFFE8EEF3)
                buf[r * w + x] = color
            }
        }
        decorations(start, rows, nodes)
        drawNodes(start, rows, nodes, cleared, open, stars, time)
        drawBird(start, rows, bird, time)
        bitmap.setPixels(buf, 0, w, 0, 0, w, h)
    }

    /** Trung bình hai màu (để vẽ đường mờ cho đoạn chưa đi). */
    private fun blend(a: Int, b: Int): Int = ((a and 0xFEFEFE) + (b and 0xFEFEFE)) / 2 or (0xFF shl 24)

    private fun decorations(start: Int, rows: Int, nodes: Int) {
        val j0 = start / 7 - 2
        val j1 = (start + h) / 7 + 2
        for (j in j0..j1) for (side in 0..1) {
            val seed = j * 2 + side + 5000
            if (noise(seed) < 0.45f) continue
            val ox = if (side == 0) (3 + noise(seed + 1) * 16).toInt() else (w - 3 - noise(seed + 1) * 16).toInt()
            val oy = j * 7 + (noise(seed + 2) * 4).toInt()
            val s = MapLayout.stageAt(oy.toFloat(), rows)
            if (s > nodes - 0.6f || abs(ox - MapLayout.pathX(s)) < 9) continue
            val y = oy - start
            val kind = noise(seed + 3)
            when (biomeIndex(s)) {
                0 -> if (kind < 0.6f) roundTree(ox, y, c(0xFF4E9A52), c(0xFF6DBA62), c(0xFF3B7A42)) else bush(ox, y)
                1 -> if (kind < 0.7f) roundTree(ox, y, c(0xFFF4A6C2), c(0xFFFBD0DF), c(0xFFD9839F)) else bush(ox, y)
                2 -> if (ox < shore(oy) - 4) { if (kind < 0.55f) palm(ox, y) else rock(ox, y, c(0xFFB9AA8E)) }
                3 -> if (kind < 0.55f) rock(ox, y, c(0xFF8A8F86)) else pine(ox, y, false)
                else -> pine(ox, y, true)
            }
        }
    }

    private fun trunk(x: Int, y: Int, height: Int) {
        for (k in 0 until height) set(x, y - k, c(0xFF7A5442))
    }

    private fun roundTree(x: Int, base: Int, leaf: Int, light: Int, dark: Int) {
        trunk(x, base, 3)
        val cy = base - 5
        for (dy in -3..3) for (dx in -3..3) {
            if (dx * dx + dy * dy > 10) continue
            val color = when {
                dy >= 2 || (dx >= 2 && dy >= 0) -> dark
                dx + dy <= -3 -> light
                else -> leaf
            }
            set(x + dx, cy + dy, color)
        }
    }

    private fun bush(x: Int, base: Int) {
        for (dx in -2..2) set(x + dx, base, c(0xFF3B7A42))
        for (dx in -1..1) set(x + dx, base - 1, c(0xFF5AA55A))
        set(x - 1, base - 1, c(0xFFFF8AA8))
    }

    private fun pine(x: Int, base: Int, snow: Boolean) {
        trunk(x, base, 2)
        for (j in 0 until 7) {
            val y = base - 2 - j
            val half = (6 - j) / 2
            for (dx in -half..half) {
                val color = when {
                    snow && (j == 6 || j % 3 == 0 && abs(dx) == half) -> WHITE
                    dx < 0 -> c(0xFF56966A)
                    else -> c(0xFF3F7A55)
                }
                set(x + dx, y, color)
            }
        }
    }

    private fun rock(x: Int, base: Int, color: Int) {
        val dark = blend(color, c(0xFF4A4A4A))
        for (dx in -2..2) set(x + dx, base, dark)
        for (dx in -2..1) set(x + dx, base - 1, color)
        for (dx in -1..0) set(x + dx, base - 2, blend(color, WHITE))
    }

    private fun palm(x: Int, base: Int) {
        for (k in 0 until 6) set(x + k / 3, base - k, c(0xFF9A6A3E))
        val top = base - 6
        val leaf = c(0xFF3E9A4E)
        for (k in -3..3) set(x + 1 + k, top - if (abs(k) == 3) 0 else 1, leaf)
        set(x + 1, top - 2, leaf)
        set(x, top, c(0xFF7A4E2A))
    }

    private fun drawNodes(start: Int, rows: Int, nodes: Int, cleared: Int, open: Boolean, stars: List<Int>, time: Float) {
        val pulse = sin(time * 5f) > 0f
        for (i in 0 until nodes) {
            val nx = MapLayout.pathX(i.toFloat()).roundToInt()
            val ny = MapLayout.nodeY(i.toFloat(), rows).roundToInt() - start
            if (ny < -10 || ny > h + 10) continue
            when {
                i < cleared -> {
                    disc(nx, ny, 3.6f, c(0xFFFFC93C), c(0xFFFFF0A0), c(0xFF8A5A1E))
                    for (k in 0..2) {
                        val color = if (k < stars.getOrElse(i) { 0 }) c(0xFFFFD34D) else c(0xFF5E5E5E)
                        val sx = nx - 4 + k * 4
                        val sy = ny + 6
                        set(sx, sy, color); set(sx - 1, sy, color); set(sx + 1, sy, color); set(sx, sy - 1, color); set(sx, sy + 1, color)
                    }
                }
                i == cleared && open -> {
                    if (pulse) disc(nx, ny, 5.6f, c(0xFFFFFFFF), c(0xFFFFFFFF), c(0xFFFFFFFF))
                    disc(nx, ny, 4.2f, c(0xFFE8504F), c(0xFFFF8A80), c(0xFF7A1E24))
                    set(nx, ny, WHITE)
                }
                i == cleared -> {
                    disc(nx, ny, 4.2f, c(0xFF8FA6C4), c(0xFFB8C8DD), c(0xFF3E4E66))
                    // Ổ khoá nhỏ: hôm nay đã hết lượt mở chặng mới.
                    set(nx, ny - 1, c(0xFF3E4E66)); set(nx - 1, ny, c(0xFF3E4E66)); set(nx + 1, ny, c(0xFF3E4E66)); set(nx, ny + 1, c(0xFF3E4E66))
                }
                else -> disc(nx, ny, 3.2f, c(0xFFA3A8AE), c(0xFFC3C8CE), c(0xFF5E636A))
            }
        }
    }

    /** Hình tròn có viền tối và mảng sáng góc trên trái. */
    private fun disc(cx: Int, cy: Int, r: Float, fill: Int, light: Int, outline: Int) {
        val reach = r.toInt() + 1
        for (dy in -reach..reach) for (dx in -reach..reach) {
            val d = hypot(dx.toFloat(), dy.toFloat())
            when {
                d <= r - 1f -> set(cx + dx, cy + dy, if (dx + dy < -r * 0.6f) light else fill)
                d <= r -> set(cx + dx, cy + dy, outline)
            }
        }
    }

    private fun drawBird(start: Int, rows: Int, bird: Float, time: Float) {
        val walking = abs(bird - bird.roundToInt()) > 0.02f
        val hop = if (sin(time * (if (walking) 14f else 3f)) > (if (walking) 0f else 0.7f)) 1 else 0
        val bx = MapLayout.pathX(bird).roundToInt() - 3
        val by = MapLayout.nodeY(bird, rows).roundToInt() - start - 11 - hop
        val colors = mapOf(
            'G' to c(0xFFB5E04A), 'H' to c(0xFFDDF58A), 'L' to c(0xFF4E8A22), 'B' to c(0xFFFFE66B),
            'W' to WHITE, 'K' to c(0xFF1E1E1E), 'O' to c(0xFFFF8A1E), 'Y' to c(0xFFE07A1A),
        )
        // Viền tối một điểm ảnh quanh chim để nổi trên mọi nền.
        val outline = c(0xFF23301A)
        fun filled(row: Int, col: Int) = BIRD.getOrNull(row)?.getOrNull(col)?.let { it != '.' } == true
        for (row in -1..BIRD.size) for (col in -1..BIRD[0].length) {
            if (filled(row, col)) continue
            if (filled(row - 1, col) || filled(row + 1, col) || filled(row, col - 1) || filled(row, col + 1)) {
                set(bx + col, by + row, outline)
            }
        }
        // Bóng dưới chân.
        for (dx in 1..5) set(bx + dx, by + 7, blend(buf.getOrElse((by + 7).coerceIn(0, h - 1) * w + (bx + dx).coerceIn(0, w - 1)) { 0 }, c(0xFF000000)))
        BIRD.forEachIndexed { row, line ->
            line.forEachIndexed { col, ch -> colors[ch]?.let { set(bx + col, by + row, it) } }
        }
    }
}
