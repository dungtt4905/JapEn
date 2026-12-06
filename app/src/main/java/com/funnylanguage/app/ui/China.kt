package com.funnylanguage.app.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

// Khu tiếng Trung: đỏ son và vàng kim, núi non mờ sương, chùa tháp, đèn lồng, trúc.

internal const val CHINA_PIXEL = false

private val LanternRed = Color(0xFFD42B2B)
private val Gold = Color(0xFFE6B422)
private val RoofDark = Color(0xFF3A2A2A)

private val DayChina = DayScenery.copy(
    skyTop = Color(0xFFFFD9C2),
    skyBottom = Color(0xFFFFF4E0),
    orb = Color(0xFFE8453C),
    farHill = Color(0xFFB9CDB8),
    farTree = Color(0xFF6E9A7A),
    nearTree = Color(0xFF3E6F57),
    ground = Color(0xFF2F5B46),
    branch = Color(0xFF6B3A24),
    leaf = Color(0xFF4F8A5B),
    text = Color(0xFF4A0E0E),
    // Hoa mai đỏ.
    sakura = Color(0xFFD9435A),
    mountain = Color(0xFF8DA79F),
    water = Color(0xFF9CCFD0),
    wood = Color(0xFFE6C48C),
    grain = Color(0xFFC59A63),
)

private val NightChina = NightScenery.copy(
    skyTop = Color(0xFF1B0F1F),
    skyBottom = Color(0xFF4C1C24),
    farHill = Color(0xFF3A2A30),
    farTree = Color(0xFF2E3A32),
    nearTree = Color(0xFF22302A),
    ground = Color(0xFF18221E),
    leaf = Color(0xFF5C8A5E),
    text = Color(0xFFFFE9D6),
    sakura = Color(0xFFC23B52),
    mountain = Color(0xFF3F3550),
    snow = Color(0xFFD7CCD8),
)

fun chinaScenery(night: Boolean): Scenery = if (night) NightChina else DayChina

val ChinaLightAccent = Accent(Color(0xFFB3262B), Color.White, Color(0xFFFFDAD4), Color(0xFF410004))
val ChinaDarkAccent = Accent(Color(0xFFFFB3AA), Color(0xFF690005), Color(0xFF8C1D1F), Color(0xFFFFDAD4))

internal fun ColorScheme.china(night: Boolean): ColorScheme = if (night) {
    copy(
        primary = Color(0xFFFFB3AA), onPrimary = Color(0xFF690005),
        primaryContainer = Color(0xFF8C1D1F), onPrimaryContainer = Color(0xFFFFDAD4),
        secondary = Color(0xFFEBC15A), onSecondary = Color(0xFF3F2E00),
        secondaryContainer = Color(0xFF584400), onSecondaryContainer = Color(0xFFFFE08C),
        tertiary = Color(0xFF9ED7B8), onTertiary = Color(0xFF00382A),
        tertiaryContainer = Color(0xFF174F3C), onTertiaryContainer = Color(0xFFBDEBD2),
        background = Color(0xFF1A1011), onBackground = Color(0xFFF1DFDB),
        surface = Color(0xFF1A1011), onSurface = Color(0xFFF1DFDB),
        surfaceVariant = Color(0xFF534341), onSurfaceVariant = Color(0xFFD8C2BE),
        surfaceContainerLowest = Color(0xFF120A0B), surfaceContainerLow = Color(0xFF2A1A1B),
        surfaceContainer = Color(0xFF362324), surfaceContainerHigh = Color(0xFF412C2D),
        surfaceContainerHighest = Color(0xFF503839),
        outline = Color(0xFFA08C89), outlineVariant = Color(0xFF634544),
    )
} else {
    copy(
        primary = Color(0xFFB3262B), onPrimary = Color.White,
        primaryContainer = Color(0xFFFFDAD4), onPrimaryContainer = Color(0xFF410004),
        secondary = Color(0xFF7A5900), onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFE7A8), onSecondaryContainer = Color(0xFF261A00),
        tertiary = Color(0xFF2F6B52), onTertiary = Color.White,
        tertiaryContainer = Color(0xFFBDEBD2), onTertiaryContainer = Color(0xFF002115),
        background = Color(0xFFFFF5E8), onBackground = Color(0xFF2A1613),
        surface = Color(0xFFFFF5E8), onSurface = Color(0xFF2A1613),
        surfaceVariant = Color(0xFFF2DDD2), onSurfaceVariant = Color(0xFF55403A),
        surfaceContainerLowest = Color(0xFFFFFAF2), surfaceContainerLow = Color(0xFFFBE8D8),
        surfaceContainer = Color(0xFFF6DCC8), surfaceContainerHigh = Color(0xFFF8E1CF),
        surfaceContainerHighest = Color(0xFFEFCFB8),
        outline = Color(0xFF8C706A), outlineVariant = Color(0xFFE2BBA8),
    )
}

/** Đèn lồng đỏ treo từ ([center].x, [center].y - [radius]), có nắp vàng và tua rua. */
internal fun DrawScope.lantern(center: Offset, radius: Float, alpha: Float = 1f, body: Color = LanternRed) {
    if (CHINA_PIXEL) return pixelLantern(0, center, radius, alpha, body)
    val cord = radius * 0.5f
    drawLine(Gold, center + Offset(0f, -radius - cord), center + Offset(0f, -radius), radius * 0.08f, alpha = alpha)
    drawOval(
        body,
        topLeft = center + Offset(-radius * 0.85f, -radius * 0.8f),
        size = Size(radius * 1.7f, radius * 1.6f),
        alpha = alpha,
    )
    // Vân dọc cho đèn có khối.
    drawOval(
        androidx.compose.ui.graphics.lerp(body, Color.White, 0.35f),
        topLeft = center + Offset(-radius * 0.38f, -radius * 0.8f),
        size = Size(radius * 0.76f, radius * 1.6f),
        alpha = alpha * 0.6f,
    )
    drawRect(Gold, center + Offset(-radius * 0.35f, -radius * 0.92f), Size(radius * 0.7f, radius * 0.2f), alpha = alpha)
    drawRect(Gold, center + Offset(-radius * 0.35f, radius * 0.72f), Size(radius * 0.7f, radius * 0.2f), alpha = alpha)
    drawLine(Gold, center + Offset(0f, radius * 0.92f), center + Offset(0f, radius * 1.5f), radius * 0.1f, StrokeCap.Round, alpha = alpha)
}

/** Chùa nhiều tầng, gốc giữa ở ([x], [base]); mái cong vút hai đầu. */
internal fun DrawScope.pagoda(x: Float, base: Float, height: Float, tiers: Int = 3, alpha: Float = 1f) {
    if (CHINA_PIXEL) return pixelPagoda(x, base, height, tiers, alpha)
    val tierHeight = height / (tiers + 0.9f)
    val body = Color(0xFFB3262B)
    for (i in 0 until tiers) {
        val wide = height * (0.36f - i * 0.07f)
        val bottom = base - i * tierHeight
        val wall = wide * 0.62f
        drawRect(body, Offset(x - wall / 2, bottom - tierHeight * 0.78f), Size(wall, tierHeight * 0.78f), alpha = alpha)
        // Cửa sổ vàng.
        drawRect(Gold, Offset(x - wall * 0.1f, bottom - tierHeight * 0.58f), Size(wall * 0.2f, tierHeight * 0.34f), alpha = alpha)
        val roof = Path().apply {
            moveTo(x - wide * 0.62f, bottom - tierHeight * 0.64f)
            quadraticTo(x - wide * 0.3f, bottom - tierHeight * 0.74f, x, bottom - tierHeight * 1.0f)
            quadraticTo(x + wide * 0.3f, bottom - tierHeight * 0.74f, x + wide * 0.62f, bottom - tierHeight * 0.64f)
            quadraticTo(x + wide * 0.3f, bottom - tierHeight * 0.66f, x, bottom - tierHeight * 0.7f)
            quadraticTo(x - wide * 0.3f, bottom - tierHeight * 0.66f, x - wide * 0.62f, bottom - tierHeight * 0.64f)
            close()
        }
        drawPath(roof, RoofDark, alpha = alpha)
    }
    val topY = base - tiers * tierHeight
    drawLine(Gold, Offset(x, topY - tierHeight * 0.1f), Offset(x, topY - tierHeight * 0.6f), height * 0.02f, StrokeCap.Round, alpha = alpha)
    drawCircle(Gold, height * 0.025f, Offset(x, topY - tierHeight * 0.62f), alpha = alpha)
}

/** Núi đá vôi nhọn kiểu Quế Lâm, các đỉnh cách nhau. */
internal fun DrawScope.karst(color: Color, base: Float, height: Float, alpha: Float = 1f) {
    if (CHINA_PIXEL) return pixelKarst(color, base, height, alpha)
    val w = size.width
    val path = Path().apply {
        moveTo(0f, base)
        listOf(0.06f to 0.7f, 0.2f to 1f, 0.34f to 0.55f, 0.52f to 0.85f, 0.7f to 0.5f, 0.86f to 0.95f, 1f to 0.6f).forEach { (at, tall) ->
            val peak = base - height * tall
            quadraticTo(w * (at - 0.05f), base - height * tall * 0.35f, w * at, peak)
            quadraticTo(w * (at + 0.05f), base - height * tall * 0.35f, w * (at + 0.1f), base)
        }
        lineTo(w, base)
        close()
    }
    drawPath(path, color, alpha = alpha)
}

/** Cảnh chân trang: núi sương, chùa, trúc, hàng đèn lồng. */
internal fun DrawScope.chinaBackdrop(scenery: Scenery, tall: Float, alpha: Float) {
    val w = size.width
    val h = size.height
    karst(scenery.mountain, h - tall * 0.2f, tall * 0.8f, alpha * 0.8f)
    chinaHill(scenery.farHill, h - tall * 0.3f, h - tall * 0.5f, h - tall * 0.2f, alpha * 0.9f)
    pagoda(w * 0.78f, h - tall * 0.12f, tall * 0.78f, 3, alpha)
    chinaBamboo(scenery.nearTree, w * 0.07f, h, tall * 0.85f, alpha)
    chinaBamboo(scenery.farTree, w * 0.2f, h, tall * 0.55f, alpha)
    chinaHill(scenery.ground, h - tall * 0.08f, h - tall * 0.26f, h - tall * 0.12f, alpha)
    lantern(Offset(w * 0.4f, h - tall * 0.5f), tall * 0.08f, alpha)
    lantern(Offset(w * 0.48f, h - tall * 0.42f), tall * 0.065f, alpha)
}

/** Cảnh banner khu tiếng Trung. */
internal fun DrawScope.chinaBanner(scenery: Scenery) {
    val w = size.width
    val h = size.height
    chinaSky(scenery, 1f)
    chinaGlowDisc(if (scenery.night) scenery.orb else Color(0xFFE8453C), Offset(w * 0.5f, h * 0.3f), 17.dp.toPx())
    karst(scenery.mountain, h * 0.85f, h * 0.7f)
    chinaHill(scenery.farHill, h * 0.82f, h * 0.64f, h * 0.86f)
    pagoda(w * 0.3f, h * 0.93f, h * 0.7f, 3)
    chinaBamboo(if (scenery.night) scenery.leaf else scenery.farTree, w * 0.08f, h * 0.95f, h * 0.45f)
    chinaHill(scenery.ground, h * 0.9f, h * 0.84f, h * 0.94f)
    // Đèn lồng treo trên dây ngang, chừa chỗ cho chữ bên trái và hai chú chim bên phải.
    val y = 6.dp.toPx()
    drawLine(scenery.branch, Offset(w * 0.52f, y), Offset(w * 0.9f, y + 6.dp.toPx()), 2.dp.toPx())
    listOf(0.56f to 20f, 0.66f to 16f, 0.76f to 20f).forEachIndexed { i, (at, r) ->
        lantern(Offset(w * at, y + 14.dp.toPx() + r.dp.toPx() * 0.5f + i * 1.5f.dp.toPx()), r.dp.toPx() * 0.7f)
    }
}

/** Đốm trang trí nhỏ: đèn lồng. */
internal fun DrawScope.chinaSprig() {
    lantern(Offset(size.width * 0.5f, size.height * 0.55f), size.minDimension * 0.28f)
}

internal fun DrawScope.chinaFrame(color: Color, alpha: Float = 1f) {
    drawRect(color, Offset.Zero, size, alpha = alpha, style = Stroke(1.dp.toPx()))
}

/**
 * Viền khối kiểu thân trúc: một vòng xanh bo góc [corner] có đốt cách đều và một vệt sáng chạy dọc.
 */
internal fun DrawScope.bambooBorder(stem: Color, node: Color, corner: Float) {
    if (CHINA_PIXEL) return pixelBambooBorder(stem, node)
    val width = 4.dp.toPx()
    val inset = width / 2
    val rect = androidx.compose.ui.geometry.RoundRect(
        inset, inset, size.width - inset, size.height - inset,
        androidx.compose.ui.geometry.CornerRadius(corner - inset),
    )
    val path = Path().apply { addRoundRect(rect) }
    drawPath(path, stem, style = Stroke(width))
    // Vệt sáng mảnh ở phía trong.
    val shine = Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                inset + 1.2.dp.toPx(), inset + 1.2.dp.toPx(),
                size.width - inset - 1.2.dp.toPx(), size.height - inset - 1.2.dp.toPx(),
                androidx.compose.ui.geometry.CornerRadius(corner - inset - 1.2.dp.toPx()),
            ),
        )
    }
    drawPath(shine, Color.White, alpha = 0.22f, style = Stroke(0.8.dp.toPx()))
    // Đốt trúc: vạch ngang thân, cách nhau khoảng 46dp.
    val measure = androidx.compose.ui.graphics.PathMeasure().apply { setPath(path, false) }
    val step = 46.dp.toPx()
    var at = step * 0.5f
    while (at < measure.length) {
        val p = measure.getPosition(at)
        val tangent = measure.getTangent(at)
        val nx = -tangent.y
        val ny = tangent.x
        val half = width * 0.75f
        drawLine(node, Offset(p.x - nx * half, p.y - ny * half), Offset(p.x + nx * half, p.y + ny * half), 1.8.dp.toPx(), StrokeCap.Round)
        at += step
    }
}

private val LANTERN_COLORS = listOf(Color(0xFFD42B2B), Color(0xFFF28C28), Color(0xFFF2C230), Color(0xFFE8527A))

/** Đèn lồng nhiều kiểu: 0 tròn, 1 trụ dài, 2 lục giác cung đình, 3 hồ lô. [center] là tâm thân đèn. */
internal fun DrawScope.lanternDesign(design: Int, center: Offset, r: Float, body: Color, alpha: Float = 1f) {
    if (CHINA_PIXEL) return pixelLantern(design, center, r, alpha, body)
    val light = androidx.compose.ui.graphics.lerp(body, Color.White, 0.4f)
    when (design) {
        1 -> {
            val half = Size(r * 1.25f, r * 2f)
            drawRoundRect(body, center - Offset(half.width / 2, half.height / 2), half, androidx.compose.ui.geometry.CornerRadius(r * 0.5f), alpha = alpha)
            listOf(-0.3f, 0f, 0.3f).forEach {
                drawLine(light, center + Offset(r * it * 1.6f, -r * 0.9f), center + Offset(r * it * 1.6f, r * 0.9f), r * 0.07f, alpha = alpha * 0.7f)
            }
            drawRect(Gold, center + Offset(-r * 0.5f, -r * 1.1f), Size(r, r * 0.2f), alpha = alpha)
            drawRect(Gold, center + Offset(-r * 0.5f, r * 0.9f), Size(r, r * 0.2f), alpha = alpha)
            drawLine(Gold, center + Offset(0f, r * 1.1f), center + Offset(0f, r * 1.8f), r * 0.1f, StrokeCap.Round, alpha = alpha)
        }
        2 -> {
            val path = Path().apply {
                moveTo(center.x, center.y - r * 1.1f)
                lineTo(center.x + r * 0.95f, center.y - r * 0.45f)
                lineTo(center.x + r * 0.95f, center.y + r * 0.45f)
                lineTo(center.x, center.y + r * 1.1f)
                lineTo(center.x - r * 0.95f, center.y + r * 0.45f)
                lineTo(center.x - r * 0.95f, center.y - r * 0.45f)
                close()
            }
            drawPath(path, body, alpha = alpha)
            drawPath(path, Gold, alpha = alpha, style = Stroke(r * 0.12f))
            drawLine(Gold, center + Offset(0f, -r * 1.1f), center + Offset(0f, r * 1.1f), r * 0.08f, alpha = alpha)
            drawCircle(light, r * 0.28f, center, alpha = alpha * 0.8f)
            drawLine(Gold, center + Offset(0f, r * 1.1f), center + Offset(0f, r * 1.9f), r * 0.1f, StrokeCap.Round, alpha = alpha)
            drawLine(Gold, center + Offset(-r * 0.2f, r * 1.9f), center + Offset(r * 0.2f, r * 1.9f), r * 0.12f, StrokeCap.Round, alpha = alpha)
        }
        3 -> {
            drawCircle(body, r * 0.62f, center + Offset(0f, -r * 0.7f), alpha = alpha)
            drawCircle(body, r * 0.92f, center + Offset(0f, r * 0.3f), alpha = alpha)
            drawCircle(light, r * 0.2f, center + Offset(-r * 0.3f, r * 0.05f), alpha = alpha * 0.7f)
            drawLine(Gold, center + Offset(-r * 0.45f, -r * 0.1f), center + Offset(r * 0.45f, -r * 0.1f), r * 0.16f, StrokeCap.Round, alpha = alpha)
            drawLine(Gold, center + Offset(0f, r * 1.2f), center + Offset(0f, r * 1.8f), r * 0.1f, StrokeCap.Round, alpha = alpha)
        }
        else -> lantern(center, r, alpha, body)
    }
}

/** Trời đêm khu tiếng Trung: nền chuyển màu từ tím đen sang đỏ rượu, trăng tròn và vài ngôi sao. */
internal fun DrawScope.chinaNightSky(scenery: Scenery, quiet: Boolean) {
    val w = size.width
    val h = size.height
    chinaSky(scenery, if (quiet) 0.55f else 0.95f)
    if (quiet) return
    chinaGlow(scenery.orb, Offset(w * 0.8f, h * 0.1f), 15.dp.toPx(), 0.9f)
    listOf(0.1f to 0.06f, 0.3f to 0.13f, 0.55f to 0.05f, 0.65f to 0.17f, 0.92f to 0.27f, 0.04f to 0.3f, 0.45f to 0.24f)
        .forEachIndexed { i, (x, y) -> chinaGlow(Color(0xFFFFF1CC), Offset(w * x, h * y), (0.8f + i % 2 * 0.5f).dp.toPx(), 0.75f) }
}

private data class Hung(val x: Float, val drop: Float, val r: Float, val design: Int, val color: Int)

private val HUNG = listOf(
    Hung(0.07f, 96f, 15f, 1, 0), Hung(0.17f, 52f, 11f, 0, 1), Hung(0.91f, 78f, 15f, 2, 0),
    Hung(0.8f, 44f, 11f, 3, 2), Hung(0.5f, 30f, 9f, 0, 3), Hung(0.96f, 190f, 11f, 0, 1),
    Hung(0.03f, 230f, 10f, 3, 3), Hung(0.62f, 36f, 10f, 2, 1),
)

/** Đèn lồng đủ kiểu: một hàng treo đung đưa từ mép trên, và đèn trời bay lên chầm chậm khi không đang học. */
internal fun DrawScope.chinaNightLanterns(scenery: Scenery, t: Float, quiet: Boolean) {
    val w = size.width
    val h = size.height
    HUNG.take(if (quiet) 4 else HUNG.size).forEachIndexed { i, hung ->
        val sway = wave(t + i * 0.13f, 2) * 3.dp.toPx()
        val top = hung.drop.dp.toPx()
        val r = hung.r.dp.toPx()
        val color = LANTERN_COLORS[hung.color]
        val x = w * hung.x
        drawLine(scenery.branch, Offset(x, 0f), Offset(x + sway, top - r), 1.2.dp.toPx(), alpha = 0.7f)
        chinaGlow(color, Offset(x + sway, top), r * 0.9f, 0.5f)
        lanternDesign(hung.design, Offset(x + sway, top), r, color, 0.95f)
    }
    if (quiet) return
    listOf(0.13f, 0.3f, 0.47f, 0.66f, 0.84f, 0.38f, 0.74f).forEachIndexed { i, fx ->
        val p = (i * 0.19f + t) % 1f
        val y = h * (1.08f - p * 1.2f)
        val x = w * fx + wave(p, 2 + i % 2) * 14.dp.toPx()
        val r = (5 + i % 3 * 1.5f).dp.toPx()
        val fade = minOf(1f, p * 6f, (1f - p) * 5f)
        val color = if (i % 2 == 0) Color(0xFFFFB347) else Color(0xFFFF7A59)
        chinaGlow(color, Offset(x, y), r * 1.1f, 0.55f * fade)
        if (CHINA_PIXEL) pixelLantern(1, Offset(x, y), r * 1.3f, 0.95f * fade, color)
        else drawRoundRect(color, Offset(x - r * 0.7f, y - r), Size(r * 1.4f, r * 2f), androidx.compose.ui.geometry.CornerRadius(r * 0.35f), alpha = 0.95f * fade)
    }
}

/**
 * Hình chìm ở góc phải một khối của khu tiếng Trung, thay cho cây anh đào của khu Nhật. Năm kiểu chọn
 * theo [variant]: chùa kèm đèn, chùm đèn treo, chùa nhỏ giữa trúc, dây đèn võng, chùa cao. Vẽ mờ, nằm sau chữ.
 */
internal fun DrawScope.chinaCard(scenery: Scenery, variant: Int) {
    val design = Math.floorMod(variant, 5)
    val round = Math.floorMod(Math.floorDiv(variant, 5), 2)
    val height = minOf(size.height * 0.84f, 118.dp.toPx()) * (1f - 0.14f * round)
    val alpha = if (scenery.night) 0.3f else 0.26f
    val w = size.width
    val h = size.height
    val lamps = ArrayList<Pair<Offset, Color>>()
    fun hang(x: Float, top: Float, drop: Float, r: Float, kind: Int, color: Int) {
        val c = Offset(x, top + drop)
        val body = LANTERN_COLORS[color]
        drawLine(scenery.branch, Offset(x, top), Offset(x, c.y - r), 1.dp.toPx(), alpha = alpha)
        lanternDesign(kind, c, r, body, alpha)
        lamps += c to body
    }
    when (design) {
        0 -> {
            pagoda(w - height * 0.34f, h + 2.dp.toPx(), height * 0.95f, 3, alpha)
            hang(w - height * 0.78f, 0f, height * 0.42f, height * 0.11f, 0, 0)
        }
        1 -> {
            hang(w - height * 0.22f, 0f, height * 0.5f, height * 0.15f, 2, 0)
            hang(w - height * 0.58f, 0f, height * 0.3f, height * 0.12f, 0, 1)
            hang(w - height * 0.9f, 0f, height * 0.62f, height * 0.13f, 1, 2)
        }
        2 -> {
            chinaBamboo(scenery.nearTree, w - height * 0.12f, h + 4.dp.toPx(), height * 0.8f, alpha)
            pagoda(w - height * 0.55f, h + 2.dp.toPx(), height * 0.7f, 2, alpha)
            hang(w - height * 0.95f, 0f, height * 0.35f, height * 0.1f, 3, 3)
        }
        3 -> {
            val y0 = height * 0.1f
            val from = Offset(w - height * 1.05f, y0)
            val to = Offset(w - height * 0.04f, y0 + height * 0.06f)
            val rope = Path().apply {
                moveTo(from.x, from.y)
                quadraticTo((from.x + to.x) / 2, y0 + height * 0.3f, to.x, to.y)
            }
            drawPath(rope, scenery.branch, alpha = alpha, style = Stroke(1.2.dp.toPx()))
            listOf(0.14f, 0.38f, 0.62f, 0.86f).forEachIndexed { i, f ->
                val x = from.x + (to.x - from.x) * f
                val y = y0 + height * (0.16f - 0.16f * (2 * f - 1) * (2 * f - 1) + 0.06f * f) + height * 0.08f
                val c = Offset(x, y + height * 0.12f)
                val body = LANTERN_COLORS[(i + 1) % 4]
                lanternDesign(i % 4, c, height * 0.09f, body, alpha)
                lamps += c to body
            }
        }
        else -> {
            pagoda(w - height * 0.3f, h + 2.dp.toPx(), height * 1.1f, 4, alpha)
            hang(w - height * 0.7f, 0f, height * 0.28f, height * 0.09f, 0, 1)
            hang(w - height * 0.92f, 0f, height * 0.5f, height * 0.1f, 3, 0)
        }
    }
    if (scenery.night) lamps.forEach { (c, color) -> chinaGlow(color, c, 2.dp.toPx(), 0.5f) }
}

private fun DrawScope.chinaSky(scenery: Scenery, alpha: Float) {
    if (CHINA_PIXEL) {
        pixelSky(scenery.skyTop, scenery.skyBottom, alpha)
    } else {
        drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(scenery.skyTop, scenery.skyBottom)), alpha = alpha)
    }
}

/** Mặt trời hoặc trăng: tròn thường, hoặc khối vuông bậc thang ở bản pixel. */
private fun DrawScope.chinaGlowDisc(color: Color, center: Offset, radius: Float) {
    if (!CHINA_PIXEL) {
        drawCircle(color, radius, center)
        return
    }
    val u = radius / 4f
    for (row in -4..3) {
        val half = kotlin.math.floor(kotlin.math.sqrt(16.5f - (row + 0.5f) * (row + 0.5f)))
        drawRect(color, Offset(kotlin.math.floor(center.x - half * u), kotlin.math.floor(center.y + row * u)), Size(kotlin.math.floor(half * 2 * u), kotlin.math.floor(u) + 1f))
    }
}

internal fun DrawScope.chinaHill(color: Color, left: Float, middle: Float, right: Float = left, alpha: Float = 1f) {
    if (CHINA_PIXEL) pixelHill(color, left, middle, right, alpha) else hill(color, left, middle, right, alpha)
}

internal fun DrawScope.chinaBamboo(color: Color, x: Float, base: Float, height: Float, alpha: Float = 1f) {
    if (CHINA_PIXEL) pixelBamboo(color, x, base, height, alpha) else bamboo(color, x, base, height, alpha)
}

/** Đốm sáng: tròn có quầng, hoặc ô vuông có quầng vuông ở bản pixel. */
internal fun DrawScope.chinaGlow(color: Color, center: Offset, radius: Float, alpha: Float) {
    if (!CHINA_PIXEL) {
        glow(color, center, radius, alpha)
        return
    }
    listOf(3.2f to 0.12f, 1.9f to 0.25f, 1f to 1f).forEach { (k, a) ->
        val s = kotlin.math.floor(radius * k)
        drawRect(color, Offset(kotlin.math.floor(center.x - s), kotlin.math.floor(center.y - s)), Size(s * 2, s * 2), alpha = (alpha * a).coerceIn(0f, 1f))
    }
}

/** Cánh hoa mai rơi: bông năm cánh, hoặc dấu cộng pixel. */
internal fun DrawScope.chinaPetal(color: Color, center: Offset, radius: Float) {
    if (!CHINA_PIXEL) {
        blossom(color, center, radius, 0.9f)
        return
    }
    val u = radius * 0.5f
    listOf(0f to 0f, 1f to 0f, -1f to 0f, 0f to 1f, 0f to -1f).forEach { (dx, dy) ->
        drawRect(color, Offset(kotlin.math.floor(center.x + dx * u - u / 2), kotlin.math.floor(center.y + dy * u - u / 2)), Size(u, u), alpha = 0.9f)
    }
    drawRect(Color(0xFFFFD166), Offset(kotlin.math.floor(center.x - u / 4), kotlin.math.floor(center.y - u / 4)), Size(u / 2, u / 2))
}
