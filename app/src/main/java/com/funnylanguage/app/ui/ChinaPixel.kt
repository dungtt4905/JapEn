package com.funnylanguage.app.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max

// Bản pixel của khu tiếng Trung. Bật/tắt bằng CHINA_PIXEL trong China.kt; bản mượt vẫn còn nguyên ở đó.

private val RED_WALL = Color(0xFFB3262B)
private val ROOF = Color(0xFF3A2A2A)
private val STONE = Color(0xFF6B5B5B)
private val GOLD = Color(0xFFE6B422)

/** Vẽ ảnh pixel từ [rows]; [color] đổi ký tự thành màu, null là ô trống. */
private fun DrawScope.sprite(rows: List<String>, left: Float, top: Float, cell: Float, alpha: Float, color: (Char) -> Color?) {
    rows.forEachIndexed { r, line ->
        line.forEachIndexed { c, ch ->
            val paint = color(ch) ?: return@forEachIndexed
            val x = floor(left + c * cell)
            val y = floor(top + r * cell)
            drawRect(paint, Offset(x, y), Size(floor(left + (c + 1) * cell) - x, floor(top + (r + 1) * cell) - y), alpha = alpha)
        }
    }
}

private val LANTERN_SPRITES = listOf(
    // 0 tròn
    listOf("...g...", "..ggg..", ".rrlrr.", "rrrlrrr", "rrrlrrr", "rrrlrrr", ".rrlrr.", "..ggg..", "...g...", "...g..."),
    // 1 trụ dài
    listOf(".ggg.", "rrlrr", "rrlrr", "rrlrr", "rrlrr", "rrlrr", "rrlrr", ".ggg.", "..g..", "..g.."),
    // 2 lục giác cung đình
    listOf("...g...", "..grg..", ".grlrg.", "grrlrrg", "grrlrrg", ".grlrg.", "..grg..", "...g...", "...g...", "..ggg.."),
    // 3 hồ lô
    listOf("..rrr..", ".rrlrr.", ".rrrrr.", "..ggg..", ".rrrrr.", "rrlrrrr", "rrrrrrr", "rrrrrrr", ".rrrrr.", "...g..."),
)

/** Đèn lồng pixel kiểu [design], [r] là bán kính thân, tâm ở [center]. */
internal fun DrawScope.pixelLantern(design: Int, center: Offset, r: Float, alpha: Float, body: Color) {
    val rows = LANTERN_SPRITES[Math.floorMod(design, LANTERN_SPRITES.size)]
    val cell = max(1.5f, r * 0.26f)
    val light = lerp(body, Color.White, 0.45f)
    sprite(rows, center.x - rows[0].length * cell / 2, center.y - 4.5f * cell, cell, alpha) {
        when (it) {
            'r' -> body
            'l' -> light
            'g' -> GOLD
            else -> null
        }
    }
}

/** Chùa pixel: đế đá, các tầng tường đỏ cửa vàng, mái đen cong hai đầu, chóp vàng. */
internal fun DrawScope.pixelPagoda(x: Float, base: Float, height: Float, tiers: Int, alpha: Float) {
    val u = max(2f, floor(height / (tiers * 7f + 6f)))
    val p = Pixels(this, u, x - 8.5f * u, base, alpha)
    p.box(0f, 0f, 17f, 2f, STONE)
    for (i in 0 until tiers) {
        val w = 13 - 2 * i
        val half = (w - 1) / 2
        val y = 2f + i * 7f
        val wallHalf = (w - 5) / 2
        p.box(8f - wallHalf, y, (w - 4).toFloat(), 4f, RED_WALL)
        p.box(8f + wallHalf, y, 1f, 4f, Color.Black, 0.22f)
        p.box(8f, y + 1f, 1f, 2f, GOLD)
        p.box(8f - half - 1, y + 4f, (w + 2).toFloat(), 1f, ROOF)
        p.box(8f - half, y + 5f, w.toFloat(), 1f, ROOF)
        p.box(8f - half + 2, y + 6f, (w - 4).toFloat(), 1f, ROOF)
        p.dot(8f - half - 2, y + 5f, ROOF)
        p.dot(8f + half + 2, y + 5f, ROOF)
    }
    val top = 2f + tiers * 7f
    p.box(8f, top, 1f, 3f, GOLD)
    p.dot(8f, top + 3f, GOLD)
}

/** Núi đá vôi pixel: các cột 3dp, đỉnh nhọn từng bậc. */
internal fun DrawScope.pixelKarst(color: Color, base: Float, height: Float, alpha: Float) {
    val u = 3.dp.toPx()
    val w = size.width
    val peaks = listOf(0.08f to 0.7f, 0.22f to 1f, 0.36f to 0.55f, 0.54f to 0.85f, 0.72f to 0.5f, 0.88f to 0.95f)
    var x = 0f
    while (x < w) {
        var top = 0f
        peaks.forEach { (at, tall) ->
            val peak = height * tall
            top = max(top, peak - abs(x - at * w) * peak / (0.1f * w))
        }
        val snapped = floor(top / u) * u
        if (snapped > 0f) drawRect(color, Offset(x, base - snapped), Size(u, snapped), alpha = alpha)
        x += u
    }
}

/** Đồi pixel: đường cong bậc thang từ [left] qua [middle] đến [right]. */
internal fun DrawScope.pixelHill(color: Color, left: Float, middle: Float, right: Float, alpha: Float) {
    val u = 3.dp.toPx()
    var x = 0f
    while (x < size.width) {
        val t = (x + u / 2) / size.width
        val y = (1 - t) * (1 - t) * left + 2 * (1 - t) * t * middle + t * t * right
        val top = floor(y / u) * u
        drawRect(color, Offset(x, top), Size(u, size.height - top), alpha = alpha)
        x += u
    }
}

/** Bụi trúc pixel: ba thân có đốt tối và lá hai bên. */
internal fun DrawScope.pixelBamboo(color: Color, x: Float, base: Float, height: Float, alpha: Float) {
    val u = 2.dp.toPx()
    val dark = lerp(color, Color.Black, 0.3f)
    listOf(0f to 1f, 11.dp.toPx() to 0.74f, -10.dp.toPx() to 0.58f).forEach { (shift, scale) ->
        val p = Pixels(this, u, x + shift - u, base, alpha)
        val rows = floor(height * scale / u)
        p.box(0f, 0f, 2f, rows, color)
        var node = 4f
        while (node < rows) {
            p.box(0f, node, 2f, 1f, dark)
            node += 5f
        }
        listOf(0.35f, 0.65f, 0.95f).forEachIndexed { i, at ->
            val y = floor(rows * at)
            if (i % 2 == 0) {
                p.dot(2f, y, color); p.dot(3f, y + 1, color); p.dot(4f, y + 1, color)
            } else {
                p.dot(-1f, y, color); p.dot(-2f, y + 1, color); p.dot(-3f, y + 1, color)
            }
        }
    }
}

/** Nền trời tô thành các dải màu. */
internal fun DrawScope.pixelSky(top: Color, bottom: Color, alpha: Float) {
    val bands = 7
    val step = size.height / bands
    repeat(bands) { i ->
        val y = floor(i * step)
        drawRect(lerp(top, bottom, i / (bands - 1f)), Offset(0f, y), Size(size.width, floor((i + 1) * step) - y + 1f), alpha = alpha)
    }
}

/** Viền thân trúc kiểu pixel: ô 4dp, góc cắt bậc thang, đốt tối cách đều. */
internal fun DrawScope.pixelBambooBorder(stem: Color, node: Color) {
    val u = 4.dp.toPx()
    val w = size.width
    val h = size.height
    val light = lerp(stem, Color.White, 0.28f)
    drawRect(stem, Offset(2 * u, 0f), Size(w - 4 * u, u))
    drawRect(stem, Offset(2 * u, h - u), Size(w - 4 * u, u))
    drawRect(stem, Offset(0f, 2 * u), Size(u, h - 4 * u))
    drawRect(stem, Offset(w - u, 2 * u), Size(u, h - 4 * u))
    listOf(Offset(u, u), Offset(w - 2 * u, u), Offset(u, h - 2 * u), Offset(w - 2 * u, h - 2 * u)).forEach {
        drawRect(stem, it, Size(u, u))
    }
    // Vệt sáng mảnh phía trong, rồi đốt.
    drawRect(light, Offset(2 * u, u * 0.5f), Size(w - 4 * u, u * 0.25f), alpha = 0.8f)
    drawRect(light, Offset(u * 0.5f, 2 * u), Size(u * 0.25f, h - 4 * u), alpha = 0.8f)
    val step = 12 * u
    var x = 2 * u + step * 0.5f
    while (x < w - 3 * u) {
        drawRect(node, Offset(floor(x / u) * u, 0f), Size(u, u))
        drawRect(node, Offset(floor(x / u) * u, h - u), Size(u, u))
        x += step
    }
    var y = 2 * u + step * 0.5f
    while (y < h - 3 * u) {
        drawRect(node, Offset(0f, floor(y / u) * u), Size(u, u))
        drawRect(node, Offset(w - u, floor(y / u) * u), Size(u, u))
        y += step
    }
}

private val PANDA_SPRITE = listOf(
    "..bbb......bbb..",
    ".bbbbb....bbbbb.",
    ".bbbbwwwwwwbbbb.",
    "..bwwwwwwwwwwb..",
    ".wwwwwwwwwwwwww.",
    ".wbbbbwwwwbbbbw.",
    ".wbbebbwwbbebbw.",
    ".wbbbbwwwwbbbbw.",
    ".wwwwwwbbwwwwww.",
    ".wpwwwwwwwwwwpw.",
    "..wwwwwwwwwwww..",
    ".bbwwwwwwwwwwbb.",
    ".bbbwwwwwwwwbbb.",
    ".bbbwwwwwwwwbbb.",
    "..bbwwwwwwwwbb..",
    "..bbbb....bbbb..",
)

/** Gấu trúc pixel 16×16 trong khung chim (23..85 × 20..82). */
internal fun DrawScope.pandaPixel(eyesClosed: Boolean) {
    val black = Color(0xFF2B2D33)
    val white = Color(0xFFFFFFFC)
    val cell = 62f / 16f
    val closed = eyesClosed
    sprite(PANDA_SPRITE, 23f, 20f, cell, 1f) {
        when (it) {
            'b' -> black
            'w' -> white
            'p' -> Color(0xFFFF9FB5)
            'e' -> if (closed) black else white
            else -> null
        }
    }
    if (closed) {
        listOf(4, 11).forEach { c ->
            drawRect(white, Offset(23f + c * cell, 20f + 6 * cell + cell * 0.38f), Size(cell, cell * 0.28f))
        }
    } else {
        listOf(4, 11).forEach { c ->
            // Con ngươi nhỏ nằm lệch vào trong cho mắt long lanh.
            drawRect(black, Offset(23f + c * cell + cell * 0.25f, 20f + 6 * cell + cell * 0.3f), Size(cell * 0.5f, cell * 0.5f))
        }
    }
}
