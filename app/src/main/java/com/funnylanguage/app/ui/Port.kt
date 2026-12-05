package com.funnylanguage.app.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlin.math.floor
import kotlin.math.roundToInt

// Cảnh cảng biển của khu Logistics, vẽ kiểu pixel: mọi hình là ô vuông trên một lưới,
// toạ độ tính bằng ô, gốc ở góc dưới bên trái vùng vẽ, y hướng lên.

/** Màu container: cam, đỏ, xanh dương, xanh lá, vàng, xanh ngọc. */
internal val CONTAINER_COLORS = listOf(
    Color(0xFFE8711C), Color(0xFFC62828), Color(0xFF1E5AA8), Color(0xFF2E7D32), Color(0xFFF2B705), Color(0xFF00838F),
)
private val CRANE = Color(0xFFE0A100)
private val CRANE_DARK = Color(0xFF8C6400)
private val HULL = Color(0xFF263238)
private val HULL_RED = Color(0xFFB3261E)
private val BRIDGE = Color(0xFFECEFF1)
private val CONCRETE = Color(0xFF9AA4AD)
private val WARNING = Color(0xFFFFD54F)

private fun seaColor(night: Boolean) = if (night) Color(0xFF173A5E) else Color(0xFF3E8EC4)
private fun foamColor(night: Boolean) = if (night) Color(0xFF2F5C88) else Color(0xFF9CD3F0)

/** Bút vẽ trên lưới pixel: [unit] là cạnh một ô, [left] và [bottom] là gốc toạ độ. */
internal class Pixels(val scope: DrawScope, val unit: Float, val left: Float, val bottom: Float, val alpha: Float = 1f) {
    /** Hình chữ nhật [w] × [h] ô, góc dưới trái ở ô ([x], [y]). */
    fun box(x: Float, y: Float, w: Float, h: Float, color: Color, fade: Float = 1f) {
        val px = snap(left + x * unit)
        val py = snap(bottom - (y + h) * unit)
        scope.drawRect(
            color,
            topLeft = Offset(px, py),
            size = Size(snap(left + (x + w) * unit) - px, snap(bottom - y * unit) - py),
            alpha = (alpha * fade).coerceIn(0f, 1f),
        )
    }

    fun dot(x: Float, y: Float, color: Color, fade: Float = 1f) = box(x, y, 1f, 1f, color, fade)

    /** Container nằm ngang: thân, gân dọc tối hơn, viền trên sáng. */
    fun container(x: Float, y: Float, w: Float, h: Float, color: Color, fade: Float = 1f) {
        box(x, y, w, h, color, fade)
        box(x, y + h - 1f, w, 1f, Color.White, fade * 0.22f)
        var rib = x + 1f
        while (rib < x + w - 1f) {
            box(rib, y, 1f, h - 1f, Color.Black, fade * 0.18f)
            rib += 2f
        }
    }

    private fun snap(v: Float) = floor(v)
}

/** Số ô theo chiều ngang của vùng rộng [width]. */
private fun cells(width: Float, unit: Float) = (width / unit).roundToInt()

/**
 * Cảnh chân trang: biển, cầu cảng, tàu container cập cảng, hai cẩu giàn và các chồng container.
 * [tall] là chiều cao vùng cảnh; ban đêm thêm đèn cẩu, cửa sổ tàu và đèn cột trên cầu cảng.
 */
internal fun DrawScope.portBackdrop(scenery: Scenery, tall: Float, alpha: Float) {
    val unit = 3.dp.toPx()
    val p = Pixels(this, unit, 0f, size.height, alpha)
    val cols = cells(size.width, unit)
    val rows = (tall / unit).roundToInt()
    val night = scenery.night

    // Kho bãi xa phía sau, mờ.
    val sheds = listOf(0.36f to 0.22f, 0.5f to 0.3f, 0.7f to 0.2f, 0.86f to 0.34f)
    sheds.forEach { (x, w) ->
        val h = (rows * 0.26f).roundToInt().toFloat()
        p.box(cols * x, 7f, cols * w * 0.6f, h, scenery.farHill, 0.55f)
        p.box(cols * x, 7f + h, cols * w * 0.6f, 1f, scenery.farTree, 0.55f)
    }

    // Biển và sóng.
    p.box(0f, 0f, cols.toFloat(), 5f, seaColor(night))
    for (x in 0 until cols step 7) p.box(x.toFloat() + (x / 7 % 2) * 3f, 2f + (x / 7 % 2), 3f, 1f, foamColor(night))

    // Cầu cảng.
    val quay = (cols * 0.34f).roundToInt().toFloat()
    p.box(quay, 4f, cols - quay, 3f, CONCRETE)
    p.box(quay, 7f, cols - quay, 1f, WARNING, 0.8f)

    // Tàu container đậu bên trái.
    val shipEnd = quay - 1f
    val shipStart = 1f
    val shipLength = shipEnd - shipStart
    p.box(shipStart + 2f, 1f, shipLength - 2f, 2f, HULL_RED)
    p.box(shipStart, 3f, shipLength, 4f, HULL)
    p.box(shipStart, 6f, shipLength, 1f, Color.White, 0.25f)
    val bridgeX = shipEnd - 7f
    p.box(bridgeX, 7f, 5f, (rows * 0.24f).roundToInt().toFloat(), BRIDGE)
    val deckRows = ((rows * 0.18f) / 3f).toInt().coerceIn(1, 3)
    var x = shipStart + 2f
    var i = 0
    while (x + 6f <= bridgeX - 1f) {
        val stack = 1 + (i * 7 + 3) % deckRows
        repeat(stack) { level -> p.container(x, 7f + level * 3f, 6f, 3f, CONTAINER_COLORS[(i * 5 + level * 2) % CONTAINER_COLORS.size]) }
        x += 6f
        i++
    }

    // Hai cẩu giàn trên mép cầu cảng, cần vươn ra phía tàu.
    val craneTop = (rows * 0.72f).roundToInt().toFloat().coerceAtLeast(16f)
    listOf(quay + 2f, quay + (cols - quay) * 0.32f).forEachIndexed { index, legX ->
        crane(p, legX, 8f, craneTop - index * 3f, reach = 16f + index * 4f, night = night)
    }

    // Các chồng container trên bãi.
    var bx = quay + (cols - quay) * 0.5f
    var k = 0
    val maxStack = ((rows * 0.3f) / 3f).toInt().coerceIn(1, 4)
    while (bx + 8f <= cols) {
        val stack = 1 + (k * 5 + 2) % maxStack
        repeat(stack) { level -> p.container(bx, 8f + level * 3f, 8f, 3f, CONTAINER_COLORS[(k * 3 + level) % CONTAINER_COLORS.size]) }
        bx += 9f
        k++
    }

    if (night) {
        // Cửa sổ cabin tàu và đèn cột trên cầu cảng.
        for (row in 0 until 3) p.box(bridgeX + 1f, 9f + row * 2f, 3f, 1f, LAMP)
        for (lx in (quay + 6).toInt() until cols step 18) {
            p.box(lx.toFloat(), 8f, 1f, 6f, CONCRETE)
            glow(LAMP, Offset(lx * unit + unit / 2, size.height - 14.5f * unit), 5.dp.toPx(), 0.5f * alpha)
        }
    }
}

/** Cẩu giàn: hai chân, dầm ngang, cần vươn sang trái, cabin và dây cáp có khung cẩu. */
private fun crane(p: Pixels, legX: Float, base: Float, top: Float, reach: Float, night: Boolean) {
    val height = top - base
    p.box(legX, base, 1f, height, CRANE)
    p.box(legX + 6f, base, 1f, height, CRANE)
    p.box(legX, base + height * 0.45f, 7f, 1f, CRANE_DARK)
    // Thanh chéo giữa hai chân.
    for (s in 0 until 6) p.dot(legX + 1f + s, base + height * 0.45f + 1f + s * (height * 0.5f / 6f), CRANE_DARK)
    // Cần cẩu.
    p.box(legX - reach, top, reach + 10f, 2f, CRANE)
    p.box(legX + 4f, top + 2f, 2f, 3f, CRANE)
    p.box(legX - 2f, top - 2f, 3f, 2f, CRANE_DARK)
    // Dây cáp và khung cẩu.
    val hook = legX - reach + 3f
    p.box(hook, top - 6f, 1f, 6f, Color(0xFF455A64))
    p.box(hook - 2f, top - 7f, 5f, 1f, CRANE_DARK)
    if (night) p.dot(legX + 5f, top + 5f, Color(0xFFFF5252))
}

/** Hải âu pixel bay ngang trên trời thay cho lá rơi. */
internal fun DrawScope.portGulls(t: Float) {
    val unit = 2.dp.toPx()
    GULLS.forEachIndexed { index, (y, start, speed) ->
        val progress = (start + t * speed) % 1f
        val p = Pixels(this, unit, size.width * (progress * 1.2f - 0.1f), size.height * y, 0.55f)
        val up = (wave(t, 6 + index) > 0)
        val color = Color(0xFF546E7A)
        p.dot(0f, if (up) 1f else 0f, color)
        p.dot(1f, 0f, color)
        p.dot(2f, -1f, color)
        p.dot(3f, 0f, color)
        p.dot(4f, if (up) 1f else 0f, color)
    }
}

private val GULLS = listOf(Triple(0.18f, 0.1f, 1), Triple(0.3f, 0.55f, 1), Triple(0.12f, 0.8f, 2))

/** Container nhỏ treo trên cáp, thay cho cành lá ở thanh trên khi đang học. */
internal fun DrawScope.portGarland(scenery: Scenery, from: Offset, to: Offset, alpha: Float) {
    drawLine(scenery.branch, from, to, 1.5.dp.toPx(), alpha = alpha)
    val unit = 2.dp.toPx()
    repeat(3) { index ->
        val at = from + (to - from) * (0.2f + index * 0.3f)
        drawLine(scenery.branch, at, at + Offset(0f, 5.dp.toPx()), 1.dp.toPx(), alpha = alpha)
        Pixels(this, unit, at.x - 4f * unit, at.y + 5.dp.toPx() + 4f * unit, alpha)
            .container(0f, 0f, 8f, 4f, CONTAINER_COLORS[index * 2 % CONTAINER_COLORS.size])
    }
}

/** Biểu tượng nhỏ trước tiêu đề thẻ: một container. */
internal fun DrawScope.portSprig() {
    val unit = size.minDimension / 12f
    Pixels(this, unit, 0f, size.height - unit * 3f).container(0f, 0f, 12f, 6f, CONTAINER_COLORS[0])
}

/** Chồng container mờ ở góc dưới bên phải một khối, năm kiểu xếp khác nhau. */
internal fun DrawScope.portStack(scenery: Scenery, variant: Int) {
    val unit = 3.dp.toPx()
    val design = Math.floorMod(variant, 5)
    val layout = STACKS[design]
    val width = layout.maxOf { it.first + it.third } * 8f
    val p = Pixels(this, unit, size.width - (width + 2f) * unit, size.height, if (scenery.night) 0.24f else 0.2f)
    layout.forEach { (col, row, span) ->
        p.container(col * 8f, row * 3f, span * 8f, 3f, CONTAINER_COLORS[(design + col + row * 2) % CONTAINER_COLORS.size])
    }
    if (scenery.night) glow(LAMP, Offset(size.width - 6.dp.toPx(), size.height - (layout.maxOf { it.second } + 1) * 3f * unit), 3.dp.toPx(), 0.5f)
}

/** Mỗi kiểu là danh sách (cột, hàng, số cột chiếm): container 20 feet chiếm 1, 40 feet chiếm 2. */
private val STACKS = listOf(
    listOf(Triple(0, 0, 2), Triple(2, 0, 1), Triple(0, 1, 1), Triple(1, 1, 2), Triple(1, 2, 1)),
    listOf(Triple(0, 0, 1), Triple(1, 0, 1), Triple(0, 1, 2), Triple(0, 2, 1)),
    listOf(Triple(0, 0, 2), Triple(0, 1, 2), Triple(0, 2, 2), Triple(2, 0, 1)),
    listOf(Triple(0, 0, 1), Triple(1, 0, 2), Triple(1, 1, 1), Triple(2, 1, 1)),
    listOf(Triple(0, 0, 3), Triple(0, 1, 1), Triple(1, 1, 2), Triple(2, 2, 1)),
)

/**
 * Banner khu Logistics: trời, biển, tàu container chạy ngang theo [t], cẩu giàn bên phải đang nhấc một
 * container. Cần cẩu nằm ở độ cao [boomTop] để chim đậu đúng chỗ.
 */
internal fun DrawScope.portBanner(scenery: Scenery, t: Float, boomTop: Float) {
    val w = size.width
    val h = size.height
    drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(scenery.skyTop, scenery.skyBottom)))
    val unit = 4.dp.toPx()
    val p = Pixels(this, unit, 0f, h)
    val cols = cells(w, unit)
    val rows = (h / unit).roundToInt()
    val night = scenery.night

    // Mặt trời (hoặc trăng) pixel và mây hoặc sao.
    val sun = if (night) scenery.orb else Color(0xFFFFC93C)
    val sx = cols * 0.44f
    val sy = 13f
    p.box(sx + 1f, sy, 3f, 5f, sun)
    p.box(sx, sy + 1f, 5f, 3f, sun)
    if (night) {
        listOf(0.2f to 5f, 0.34f to 8f, 0.58f to 6f, 0.66f to 10f).forEach { (x, down) ->
            p.dot(cols * x, rows - down, Color.White, 0.5f + 0.5f * wave(t + x, 3).coerceAtLeast(0f))
        }
    } else {
        listOf(0.18f to 7f, 0.6f to 10f).forEachIndexed { index, (x, down) ->
            val drift = ((x * cols + t * cols * (index + 1)) % (cols + 12f)) - 6f
            p.box(drift, rows - down, 8f, 2f, Color.White, 0.85f)
            p.box(drift + 2f, rows - down + 2f, 4f, 1f, Color.White, 0.85f)
        }
    }

    // Đường chân trời: bờ xa với các nhà kho.
    p.box(0f, 8f, cols.toFloat(), 1f, scenery.farHill)
    listOf(0.05f to 5f, 0.13f to 3f, 0.24f to 4f).forEach { (x, hgt) -> p.box(cols * x, 9f, 5f, hgt, scenery.farHill) }

    // Biển.
    p.box(0f, 0f, cols.toFloat(), 8.5f, seaColor(night))
    for (row in 1..6 step 2) {
        val shift = ((t * cols * 2 + row * 5) % 6f)
        var x = -6f + shift
        while (x < cols) {
            p.box(x, row.toFloat(), 2f, 1f, foamColor(night))
            x += 6f
        }
    }

    // Tàu container chạy từ trái sang, qua khỏi mép thì quay lại từ đầu.
    val shipLen = 26f
    val travel = cols * 0.72f + shipLen
    val shipX = -shipLen + (t * travel) % travel
    val bob = if (wave(t, 18) > 0) 0f else 1f
    p.box(shipX + 2f, 2f + bob, shipLen - 3f, 1f, HULL_RED)
    p.box(shipX, 3f + bob, shipLen, 3f, HULL)
    p.box(shipX + shipLen - 5f, 6f + bob, 4f, 5f, BRIDGE)
    if (night) p.box(shipX + shipLen - 4f, 9f + bob, 2f, 1f, LAMP)
    for (c in 0 until 5) {
        val height = 1 + (c * 2 + 1) % 3
        repeat(height) { level ->
            p.container(shipX + 1f + c * 4f, 6f + bob + level * 2f, 4f, 2f, CONTAINER_COLORS[(c + level * 3) % CONTAINER_COLORS.size])
        }
    }

    // Cầu cảng và cẩu giàn bên phải.
    val quay = cols - 34f
    p.box(quay, 6f, cols - quay, 3f, CONCRETE)
    p.box(quay, 9f, cols - quay, 1f, WARNING, 0.9f)
    repeat(2) { level -> p.container(cols - 12f, 10f + level * 2f, 8f, 2f, CONTAINER_COLORS[(level + 2) % CONTAINER_COLORS.size]) }
    val boomRow = (h - boomTop) / unit - 2f
    val legX = cols - 22f
    p.box(legX, 10f, 1f, boomRow - 10f, CRANE)
    p.box(legX + 7f, 10f, 1f, boomRow - 10f, CRANE)
    p.box(legX, 16f, 8f, 1f, CRANE_DARK)
    p.box(quay - 6f, boomRow, cols - quay + 6f, 2f, CRANE)
    p.box(legX + 2f, boomRow + 2f, 3f, 2f, CRANE)
    if (night) p.dot(legX + 3f, boomRow + 4f, Color(0xFFFF5252))
    // Container đang được nhấc, đung đưa nhẹ.
    val hookX = quay - 2f + (wave(t, 4) * 0.8f).roundToInt()
    p.box(hookX + 2f, boomRow - 5f, 1f, 5f, Color(0xFF455A64))
    p.container(hookX - 1f, boomRow - 8f, 7f, 3f, CONTAINER_COLORS[0])
}

/** Bảng màu xanh thép và cam an toàn cho các màn của khu Logistics. */
internal fun ColorScheme.harbor(night: Boolean): ColorScheme = if (night) copy(
    primary = Color(0xFFFFB77C), onPrimary = Color(0xFF4C2700),
    primaryContainer = Color(0xFF6C3A00), onPrimaryContainer = Color(0xFFFFDCC2),
    secondary = Color(0xFFA9C7EE), onSecondary = Color(0xFF0E2A48),
    secondaryContainer = Color(0xFF27405E), onSecondaryContainer = Color(0xFFD6E3F7),
    tertiary = Color(0xFFFFD54F), onTertiary = Color(0xFF3B2F00),
    tertiaryContainer = Color(0xFF3A3220), onTertiaryContainer = Color(0xFFFFE8A3),
    background = Color(0xFF0D1520), onBackground = Color(0xFFE1E6EC),
    surface = Color(0xFF0D1520), onSurface = Color(0xFFE1E6EC),
    surfaceVariant = Color(0xFF3B4652), onSurfaceVariant = Color(0xFFC0C8D2),
    surfaceContainerLowest = Color(0xFF080E16), surfaceContainerLow = Color(0xFF15202D),
    surfaceContainer = Color(0xFF1B2836), surfaceContainerHigh = Color(0xFF223142),
    surfaceContainerHighest = Color(0xFF2B3B4E),
    outline = Color(0xFF8A939D), outlineVariant = Color(0xFF3B4652),
) else copy(
    primary = Color(0xFF8A4B00), onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDCC2), onPrimaryContainer = Color(0xFF2E1500),
    secondary = Color(0xFF3D5A80), onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6E3F7), onSecondaryContainer = Color(0xFF0E1D33),
    tertiary = Color(0xFF6B5B00), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFF0B8), onTertiaryContainer = Color(0xFF221B00),
    background = Color(0xFFF2F5F8), onBackground = Color(0xFF1A1C1E),
    surface = Color(0xFFF2F5F8), onSurface = Color(0xFF1A1C1E),
    surfaceVariant = Color(0xFFDDE3EA), onSurfaceVariant = Color(0xFF41484F),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFEBF0F5),
    surfaceContainer = Color(0xFFE4EAF0), surfaceContainerHigh = Color(0xFFDDE4EB),
    surfaceContainerHighest = Color(0xFFD6DEE6),
    outline = Color(0xFF72787E), outlineVariant = Color(0xFFC1C8CF),
)

/** Tiêu đề chữ đơn cách như phiếu kê hàng; chữ thân giữ nguyên để dễ đọc tiếng Việt. */
internal fun Typography.manifest(): Typography {
    val mono = FontFamily.Monospace
    return copy(
        headlineLarge = headlineLarge.copy(fontFamily = mono),
        headlineMedium = headlineMedium.copy(fontFamily = mono),
        headlineSmall = headlineSmall.copy(fontFamily = mono),
        titleLarge = titleLarge.copy(fontFamily = mono),
        titleMedium = titleMedium.copy(fontFamily = mono),
    )
}
