package com.funnylanguage.app.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp

// Các nét vẽ cảnh vật dùng chung cho banner, nền và thẻ.

/** Đồi cong trải hết chiều ngang, hai đầu cao [left] và [right], điểm điều khiển ở [middle]. */
internal fun DrawScope.hill(color: Color, left: Float, middle: Float, right: Float = left, alpha: Float = 1f) {
    val path = Path().apply {
        moveTo(0f, left)
        quadraticTo(size.width * 0.5f, middle, size.width, right)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(path, color, alpha = alpha)
}

/** Cây thông ba tầng, gốc ở ([x], [base]). */
internal fun DrawScope.pine(color: Color, x: Float, base: Float, height: Float, alpha: Float = 1f) {
    val half = height * 0.3f
    val path = Path()
    listOf(0f to 1f, 0.22f to 0.82f, 0.44f to 0.62f).forEach { (lift, width) ->
        val bottom = base - height * lift
        path.moveTo(x - half * width, bottom)
        path.lineTo(x, bottom - height * 0.56f)
        path.lineTo(x + half * width, bottom)
        path.close()
    }
    drawPath(path, color, alpha = alpha)
}

/** Cây tán tròn (sồi, hoặc anh đào khi tán màu hồng). */
internal fun DrawScope.roundTree(crown: Color, trunk: Color, x: Float, base: Float, height: Float, alpha: Float = 1f) {
    drawLine(trunk, Offset(x, base), Offset(x, base - height * 0.55f), height * 0.1f, StrokeCap.Round, alpha = alpha)
    val r = height * 0.24f
    drawCircle(crown, r, Offset(x - r * 0.8f, base - height * 0.55f), alpha = alpha)
    drawCircle(crown, r, Offset(x + r * 0.8f, base - height * 0.55f), alpha = alpha)
    drawCircle(crown, r * 1.25f, Offset(x, base - height * 0.74f), alpha = alpha)
}

/** Chiếc lá từ [from] vươn đi một đoạn ([dx], [dy]). */
internal fun DrawScope.leaf(color: Color, from: Offset, dx: Float, dy: Float, alpha: Float = 1f) {
    val tip = from + Offset(dx, dy)
    val middle = from + Offset(dx / 2, dy / 2)
    val side = Offset(-dy * 0.4f, dx * 0.4f)
    val path = Path().apply {
        moveTo(from.x, from.y)
        quadraticTo(middle.x + side.x, middle.y + side.y, tip.x, tip.y)
        quadraticTo(middle.x - side.x, middle.y - side.y, from.x, from.y)
        close()
    }
    drawPath(path, color, alpha = alpha)
}

/** Hoa anh đào năm cánh. */
internal fun DrawScope.blossom(color: Color, center: Offset, radius: Float, alpha: Float = 1f) {
    repeat(5) { index ->
        rotate(index * 72f, pivot = center) {
            drawOval(
                color,
                topLeft = center + Offset(-radius * 0.42f, -radius),
                size = Size(radius * 0.84f, radius * 1.05f),
                alpha = alpha,
            )
        }
    }
    drawCircle(Color(0xFFFFD166), radius * 0.24f, center, alpha = alpha)
}

/** Núi Phú Sĩ với đỉnh tuyết, chân ở [base]. */
internal fun DrawScope.fuji(mountain: Color, snow: Color, x: Float, base: Float, height: Float, alpha: Float = 1f) {
    val half = height * 1.45f
    val top = base - height
    val body = Path().apply {
        moveTo(x - half, base)
        quadraticTo(x - half * 0.4f, base - height * 0.45f, x - height * 0.2f, top)
        lineTo(x + height * 0.2f, top)
        quadraticTo(x + half * 0.4f, base - height * 0.45f, x + half, base)
        close()
    }
    drawPath(body, mountain, alpha = alpha)
    val cap = Path().apply {
        moveTo(x - height * 0.2f, top)
        lineTo(x + height * 0.2f, top)
        lineTo(x + height * 0.46f, top + height * 0.34f)
        lineTo(x + height * 0.24f, top + height * 0.24f)
        lineTo(x + height * 0.06f, top + height * 0.38f)
        lineTo(x - height * 0.16f, top + height * 0.24f)
        lineTo(x - height * 0.46f, top + height * 0.34f)
        close()
    }
    drawPath(cap, snow, alpha = alpha)
}

/** Cổng torii đỏ. */
internal fun DrawScope.torii(x: Float, base: Float, height: Float, alpha: Float = 1f) {
    val red = Color(0xFFC8443A)
    val half = height * 0.5f
    val thick = height * 0.1f
    drawLine(red, Offset(x - half * 0.7f, base), Offset(x - half * 0.62f, base - height), thick, alpha = alpha)
    drawLine(red, Offset(x + half * 0.7f, base), Offset(x + half * 0.62f, base - height), thick, alpha = alpha)
    val roof = Path().apply {
        moveTo(x - half * 1.15f, base - height * 1.08f)
        quadraticTo(x, base - height * 0.9f, x + half * 1.15f, base - height * 1.08f)
    }
    drawPath(roof, red, alpha = alpha, style = androidx.compose.ui.graphics.drawscope.Stroke(thick * 1.3f))
    drawLine(
        red,
        Offset(x - half * 0.8f, base - height * 0.74f),
        Offset(x + half * 0.8f, base - height * 0.74f),
        thick * 0.75f,
        alpha = alpha,
    )
}

/** Hàng rào gỗ kiểu đồng quê châu Âu. */
internal fun DrawScope.fence(wood: Color, from: Float, to: Float, base: Float, alpha: Float = 1f) {
    val height = 18.dp.toPx()
    var x = from
    while (x <= to) {
        drawLine(wood, Offset(x, base), Offset(x, base - height), 4.dp.toPx(), StrokeCap.Round, alpha = alpha)
        x += 18.dp.toPx()
    }
    listOf(0.7f, 0.35f).forEach {
        drawLine(wood, Offset(from, base - height * it), Offset(to, base - height * it), 3.dp.toPx(), alpha = alpha)
    }
}

/** Bụi tre vài thân. */
internal fun DrawScope.bamboo(color: Color, x: Float, base: Float, height: Float, alpha: Float = 1f) {
    listOf(0f to 1f, 11.dp.toPx() to 0.74f, -10.dp.toPx() to 0.58f).forEach { (shift, scale) ->
        val stem = x + shift
        val top = base - height * scale
        drawLine(color, Offset(stem, base), Offset(stem, top), 4.dp.toPx(), StrokeCap.Round, alpha = alpha)
        listOf(0.35f, 0.65f, 0.95f).forEach { at ->
            val y = base - (base - top) * at
            leaf(color, Offset(stem, y), 15.dp.toPx(), -7.dp.toPx(), alpha)
        }
    }
}
