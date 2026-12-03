package com.funnylanguage.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/** Màu đèn vàng ấm, cũng là bóng đầu tiên của dây đèn. */
internal val LAMP = Color(0xFFFFD98A)
private val BULBS = listOf(LAMP, Color(0xFFFF9EBB), Color(0xFF8FE3DA), Color(0xFFFFB066))

/** Màu bóng của dây đèn theo giao diện. */
internal fun Scenery.bulbs(): List<Color> = if (festive) FESTIVE_BULBS else BULBS

private val WIRE = Color(0xFF7C8F86)
private val FIREFLY = Color(0xFFF1FF9E)

/**
 * Lớp đèn và hiệu ứng: chạy ban đêm và ở giao diện Giáng sinh; ban ngày thường không vẽ gì.
 * [draw] nhận thời gian chạy lặp từ 0 đến 1.
 */
@Composable
fun NightLayer(modifier: Modifier, draw: DrawScope.(Float) -> Unit) {
    val scenery = LocalExtraColors.current.scenery
    if (!scenery.night && !scenery.festive) return
    val time = loop(9_000)
    Canvas(modifier.graphicsLayer()) { draw(time.value) }
}

/** Một đốm sáng có quầng. */
internal fun DrawScope.glow(color: Color, center: Offset, radius: Float, alpha: Float) {
    drawCircle(color, radius * 3.6f, center, alpha = alpha * 0.13f)
    drawCircle(color, radius * 2f, center, alpha = alpha * 0.28f)
    drawCircle(color, radius, center, alpha = alpha)
}

/** Dây đèn võng xuống [sag] giữa [from] và [to], [count] bóng nhấp nháy lệch nhau. */
fun DrawScope.stringLights(
    from: Offset,
    to: Offset,
    sag: Float,
    count: Int,
    t: Float,
    alpha: Float = 1f,
    bulbs: List<Color>,
) {
    val control = Offset((from.x + to.x) / 2, maxOf(from.y, to.y) + sag * 2)
    val wire = Path().apply {
        moveTo(from.x, from.y)
        quadraticTo(control.x, control.y, to.x, to.y)
    }
    drawPath(wire, WIRE, alpha = 0.7f * alpha, style = Stroke(1.dp.toPx()))
    repeat(count) { index ->
        val u = (index + 0.5f) / count
        val v = 1 - u
        val on = from * (v * v) + control * (2 * v * u) + to * (u * u)
        val bright = 0.62f + 0.38f * abs(wave(t + index * 0.137f, 2))
        val bulb = on + Offset(0f, 4.dp.toPx())
        val color = bulbs[index % bulbs.size]
        drawCircle(color, 8.dp.toPx(), bulb, alpha = 0.2f * bright * alpha)
        drawOval(
            color,
            topLeft = bulb + Offset(-2.2.dp.toPx(), -3.dp.toPx()),
            size = Size(4.4.dp.toPx(), 6.dp.toPx()),
            alpha = bright * alpha,
        )
    }
}

/** Đom đóm bay lượn chậm khắp khung, mỗi con sáng tắt một nhịp. */
fun DrawScope.fireflies(t: Float) {
    FIREFLIES.forEachIndexed { index, (x, y) ->
        val at = Offset(
            size.width * x + wave(t + index * 0.21f) * 22.dp.toPx(),
            size.height * y + wave(t + index * 0.37f, 2) * 14.dp.toPx(),
        )
        val bright = 0.15f + 0.7f * (wave(t + index * 0.29f, 2 + index % 3) + 1) / 2
        glow(FIREFLY, at, 1.7.dp.toPx(), bright)
    }
}

/** Vị trí gốc theo tỷ lệ, tập trung ở hai mép và nửa dưới để ít che chữ. */
private val FIREFLIES = listOf(
    0.05f to 0.22f, 0.94f to 0.16f, 0.08f to 0.55f, 0.92f to 0.47f, 0.5f to 0.66f,
    0.18f to 0.82f, 0.74f to 0.78f, 0.4f to 0.9f, 0.9f to 0.9f, 0.62f to 0.95f,
)
