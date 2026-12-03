package com.funnylanguage.app.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

// Cảnh đứng yên của giao diện Giáng sinh: trời tuyết (lớp xa), rừng thông phủ tuyết (lớp giữa) và đồ vật.
// Tuyết rơi và đèn nhấp nháy (lớp trước) ở ChristmasEffects.kt.

/** Màu quả châu treo cây, xen kẽ đỏ, vàng, kem. */
internal fun baubleColor(index: Int): Color = when (Math.floorMod(index, 3)) {
    0 -> Color(0xFFE0525C)
    1 -> Xmas.Gold
    else -> Xmas.Cream
}

/** Trời tuyết xanh nhạt, sáng dần về chân trời, có mặt trời mùa đông. [stars] tắt khi đang học. */
internal fun DrawScope.winterSky(scenery: Scenery, stars: Boolean) {
    drawRect(Brush.verticalGradient(listOf(scenery.skyTop, scenery.skyBottom)))
    if (!stars) return
    val moon = Offset(size.width * 0.84f, size.height * 0.12f)
    val radius = 17.dp.toPx()
    drawCircle(
        Brush.radialGradient(listOf(scenery.orb.copy(alpha = 0.22f), Color.Transparent), moon, radius * 4f),
        radius * 4f,
        moon,
    )
    drawCircle(scenery.orb, radius, moon)
    if (!scenery.night) return
    listOf(Triple(-0.3f, -0.2f, 0.2f), Triple(0.35f, 0.25f, 0.15f), Triple(-0.1f, 0.45f, 0.1f))
        .forEach { (x, y, r) ->
            drawCircle(Color(0xFFE5CD8E), radius * r, moon + Offset(x * radius, y * radius), alpha = 0.6f)
        }
    STARS.forEachIndexed { index, (x, y) ->
        drawCircle(
            Xmas.Cream,
            (0.8f + index % 3 * 0.45f).dp.toPx(),
            Offset(size.width * x, size.height * y),
            alpha = 0.3f + index % 4 * 0.13f,
        )
    }
}

/**
 * Chân trang cao [tall]: hai lớp rừng thông trên đồi tuyết, cabin sáng đèn, cây Noel, quà và người tuyết.
 * Khu Nhật giữ núi và cổng torii. [alpha] làm mờ cả lớp để không lấn nội dung.
 */
internal fun DrawScope.winter(scene: Scene, scenery: Scenery, tall: Float, alpha: Float) {
    val w = size.width
    val h = size.height
    val japanese = scene == Scene.JAPAN || scene == Scene.MOMIJI
    if (japanese) fuji(scenery.mountain, scenery.snow, w * 0.66f, h - tall * 0.3f, tall * 0.78f, alpha)

    hill(scenery.farHill, h - tall * 0.42f, h - tall * 0.66f, h - tall * 0.36f, alpha)
    forestRow(scenery.farTree, scenery.snow, h - tall * 0.34f, tall * 0.34f, 26.dp.toPx(), 0.5f, alpha * 0.85f)
    hill(scenery.farTree, h - tall * 0.3f, h - tall * 0.4f, h - tall * 0.26f, alpha)
    forestRow(scenery.nearTree, scenery.snow, h - tall * 0.18f, tall * 0.46f, 44.dp.toPx(), 0.8f, alpha)
    hill(scenery.ground, h - tall * 0.1f, h - tall * 0.26f, h - tall * 0.14f, alpha)

    if (japanese) torii(w * 0.4f, h - tall * 0.13f, tall * 0.28f, alpha) else {
        cabin(scenery, w * 0.55f, h - tall * 0.13f, tall * 0.24f, alpha)
    }
    christmasTree(scenery, w * 0.86f, h - tall * 0.06f, tall * 0.6f, alpha)
    gift(w * 0.74f, h - tall * 0.06f, tall * 0.1f, Xmas.Berry, Xmas.Gold, alpha)
    gift(w * 0.955f, h - tall * 0.04f, tall * 0.08f, Xmas.Gold, Xmas.Berry, alpha)
    snowman(scenery, w * 0.17f, h - tall * 0.07f, tall * 0.3f, alpha)
}

/** Một hàng thông dọc chiều ngang, cao thấp xen kẽ, đỉnh phủ tuyết. */
private fun DrawScope.forestRow(
    color: Color,
    snow: Color,
    base: Float,
    height: Float,
    gap: Float,
    snowAlpha: Float,
    alpha: Float,
) {
    var x = gap * 0.3f
    var index = 0
    while (x < size.width + gap / 2) {
        val tall = height * ROW_HEIGHTS[index % ROW_HEIGHTS.size]
        val foot = base + (index % 3) * 2.dp.toPx()
        pine(color, x, foot, tall, alpha)
        snowCap(snow, x, foot - tall, tall, alpha * snowAlpha * 0.6f)
        x += gap * (0.8f + index % 4 * 0.14f)
        index++
    }
}

/** Chóp tuyết trên ngọn thông, đỉnh ở [top]. */
private fun DrawScope.snowCap(color: Color, x: Float, top: Float, height: Float, alpha: Float) {
    // Tầng trên cùng của [pine] cao 0.56 và rộng 0.186 mỗi bên so với chiều cao cây.
    val peak = top - height * 0.18f
    val drop = height * 0.24f
    val half = height * 0.186f * (drop / (height * 0.56f))
    val path = Path().apply {
        moveTo(x, peak)
        lineTo(x + half, peak + drop)
        quadraticTo(x + half * 0.4f, peak + drop * 0.75f, x, peak + drop * 0.95f)
        quadraticTo(x - half * 0.4f, peak + drop * 0.75f, x - half, peak + drop)
        close()
    }
    drawPath(path, color, alpha = alpha)
}

/** Cây thông Noel: tuyết đọng trên tầng, quả châu và ngôi sao trên ngọn; gốc ở ([x], [base]). */
internal fun DrawScope.christmasTree(scenery: Scenery, x: Float, base: Float, height: Float, alpha: Float = 1f) {
    drawLine(scenery.branch, Offset(x, base), Offset(x, base - height * 0.15f), height * 0.09f, alpha = alpha)
    val foot = base - height * 0.08f
    pine(scenery.leaf, x, foot, height * 0.8f, alpha)
    val half = height * 0.8f * 0.3f
    // Vệt tuyết ở mép dưới mỗi tầng.
    listOf(0f to 1f, 0.22f to 0.82f, 0.44f to 0.62f).forEach { (lift, width) ->
        val y = foot - height * 0.8f * lift
        val edge = Path().apply {
            moveTo(x - half * width, y)
            quadraticTo(x - half * width * 0.5f, y - height * 0.07f, x, y - height * 0.025f)
            quadraticTo(x + half * width * 0.5f, y - height * 0.07f, x + half * width, y)
            quadraticTo(x, y - height * 0.015f, x - half * width, y)
            close()
        }
        drawPath(edge, scenery.snow, alpha = alpha * 0.9f)
    }
    BAUBLE_SPOTS.forEachIndexed { index, (dx, up) ->
        drawCircle(baubleColor(index), height * 0.032f, Offset(x + dx * height, base - up * height), alpha = alpha)
    }
    star(Xmas.Gold, Offset(x, base - height * STAR_UP), height * 0.085f, alpha)
}

/** Ngôi sao năm cánh. */
internal fun DrawScope.star(color: Color, center: Offset, radius: Float, alpha: Float = 1f) {
    val path = Path()
    repeat(10) { index ->
        val angle = Math.toRadians(index * 36.0)
        val length = if (index % 2 == 0) radius else radius * 0.45f
        val x = center.x + (sin(angle) * length).toFloat()
        val y = center.y - (cos(angle) * length).toFloat()
        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color, alpha = alpha)
}

/** Hộp quà vuông cạnh [side] thắt nơ, đáy ở ([x], [base]). */
internal fun DrawScope.gift(x: Float, base: Float, side: Float, box: Color, ribbon: Color, alpha: Float = 1f) {
    val corner = CornerRadius(side * 0.12f)
    drawRoundRect(box, Offset(x - side / 2, base - side * 0.82f), Size(side, side * 0.82f), corner, alpha = alpha)
    drawRoundRect(box, Offset(x - side * 0.58f, base - side), Size(side * 1.16f, side * 0.26f), corner, alpha = alpha)
    drawLine(ribbon, Offset(x, base), Offset(x, base - side), side * 0.16f, alpha = alpha)
    listOf(-1f, 1f).forEach { turn ->
        val knot = Offset(x, base - side)
        drawLine(ribbon, knot, knot + Offset(turn * side * 0.3f, -side * 0.24f), side * 0.14f, StrokeCap.Round, alpha = alpha)
    }
}

/** Nhà gỗ nhỏ mái phủ tuyết, cửa sổ hắt đèn vàng; chân ở ([x], [base]). */
internal fun DrawScope.cabin(scenery: Scenery, x: Float, base: Float, height: Float, alpha: Float) {
    val half = height * 0.62f
    val eaves = base - height * 0.56f
    drawRect(scenery.branch, Offset(x - half, eaves), Size(half * 2, base - eaves), alpha = alpha)
    val roof = Path().apply {
        moveTo(x - half * 1.25f, eaves + height * 0.04f)
        lineTo(x, base - height)
        lineTo(x + half * 1.25f, eaves + height * 0.04f)
        close()
    }
    drawPath(roof, scenery.snow, alpha = alpha)
    val window = Offset(x - half * 0.3f, base - height * 0.28f)
    glow(Xmas.Gold, window, height * 0.12f, alpha * 0.8f)
    drawRect(
        Color(0xFFFFDC8A),
        window - Offset(height * 0.12f, height * 0.12f),
        Size(height * 0.24f, height * 0.24f),
        alpha = alpha,
    )
    drawRect(scenery.nearTree, Offset(x + half * 0.25f, base - height * 0.34f), Size(height * 0.2f, height * 0.34f), alpha = alpha)
}

/** Người tuyết đội mũ, quàng khăn đỏ; chân ở ([x], [base]). */
internal fun DrawScope.snowman(scenery: Scenery, x: Float, base: Float, height: Float, alpha: Float) {
    val head = Offset(x, base - height * 0.74f)
    val body = Offset(x, base - height * 0.3f)
    drawCircle(scenery.snow, height * 0.3f, body, alpha = alpha)
    drawCircle(scenery.snow, height * 0.21f, head, alpha = alpha)
    val rim = Stroke(height * 0.02f)
    drawCircle(Xmas.Ice, height * 0.3f, body, alpha = alpha * 0.7f, style = rim)
    drawCircle(Xmas.Ice, height * 0.21f, head, alpha = alpha * 0.7f, style = rim)
    val neck = base - height * 0.55f
    drawLine(scenery.sakura, Offset(x - height * 0.2f, neck), Offset(x + height * 0.2f, neck), height * 0.09f, alpha = alpha)
    drawLine(
        scenery.sakura,
        Offset(x + height * 0.1f, neck),
        Offset(x + height * 0.17f, neck + height * 0.22f),
        height * 0.08f,
        alpha = alpha,
    )
    listOf(-0.07f, 0.07f).forEach {
        drawCircle(Xmas.Coal, height * 0.028f, head + Offset(it * height, -height * 0.04f), alpha = alpha)
    }
    drawLine(Color(0xFFE88A3C), head, head + Offset(height * 0.17f, height * 0.03f), height * 0.05f, alpha = alpha)
    val brim = head.y - height * 0.18f
    drawLine(Xmas.Coal, Offset(x - height * 0.19f, brim), Offset(x + height * 0.19f, brim), height * 0.055f, alpha = alpha)
    drawRect(Xmas.Coal, Offset(x - height * 0.11f, brim - height * 0.17f), Size(height * 0.22f, height * 0.17f), alpha = alpha)
}

/** Nhánh holly: hai lá xanh và ba quả đỏ quanh [center]. */
internal fun DrawScope.holly(scenery: Scenery, center: Offset, radius: Float, alpha: Float = 1f) {
    leaf(scenery.leaf, center, -radius * 1.4f, -radius * 0.5f, alpha)
    leaf(scenery.leaf, center, radius * 1.4f, -radius * 0.5f, alpha)
    listOf(Offset(-0.3f, 0.15f), Offset(0.3f, 0.15f), Offset(0f, -0.3f)).forEach {
        drawCircle(scenery.sakura, radius * 0.34f, center + it * radius, alpha = alpha)
    }
}

/** Vị trí quả châu theo chiều cao cây: lệch ngang và độ cao tính từ gốc. */
internal val BAUBLE_SPOTS = listOf(
    -0.12f to 0.2f, 0.09f to 0.27f, -0.03f to 0.4f, 0.1f to 0.46f, -0.08f to 0.56f, 0.03f to 0.68f,
)

/** Độ cao ngôi sao trên ngọn, theo chiều cao cây. */
internal const val STAR_UP = 0.92f

private val ROW_HEIGHTS = listOf(0.72f, 1f, 0.58f, 0.86f, 0.66f)

/** Sao đứng yên trên nền trời, theo tỷ lệ màn hình. */
private val STARS = listOf(
    0.07f to 0.05f, 0.19f to 0.14f, 0.31f to 0.03f, 0.43f to 0.2f, 0.55f to 0.08f, 0.68f to 0.17f,
    0.93f to 0.27f, 0.11f to 0.29f, 0.37f to 0.34f, 0.62f to 0.31f, 0.79f to 0.4f, 0.24f to 0.47f,
    0.5f to 0.52f, 0.9f to 0.55f, 0.06f to 0.6f, 0.71f to 0.63f,
)
