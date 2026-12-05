package com.funnylanguage.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/** Tổ chim bao quanh [content] (vòng đếm ngược), chim của khu đang học đậu ở vành dưới. */
@Composable
fun BirdNest(modifier: Modifier = Modifier, pose: Pose = Pose.PERCH, content: @Composable BoxScope.() -> Unit) {
    val scenery = LocalExtraColors.current.scenery
    val twigs = listOf(scenery.branch, scenery.branch.copy(alpha = 0.7f), scenery.leaf)
    Box(modifier.size(304.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val radius = size.minDimension / 2 - 14.dp.toPx()
            repeat(TWIGS) { index ->
                val angle = index * TURN / TWIGS
                // Lệch vào ra và xoay khác nhau cho giống cành đan, nhưng lần vẽ nào cũng như nhau.
                val shift = (index * 7 % 11 - 5).dp.toPx()
                val tilt = (index * 5 % 9 - 4) * 0.09f
                val middle = center + Offset(cos(angle), sin(angle)) * (radius + shift)
                val along = Offset(-sin(angle + tilt), cos(angle + tilt)) * 17.dp.toPx()
                // Phần lớn là cành nâu, thỉnh thoảng chen một lá.
                val color = if (index % 13 == 0) twigs[2] else twigs[index % 2]
                drawLine(color, middle - along, middle + along, 3.5.dp.toPx(), StrokeCap.Round)
            }
        }
        content()
        Bird(
            LocalScene.current.mascot,
            Modifier.align(Alignment.BottomCenter).offset(y = 8.dp).size(64.dp),
            pose = pose,
            sings = true,
        )
    }
}

/** Tổ nhỏ có hai quả trứng, dùng làm hình minh họa. */
@Composable
fun SmallNest(modifier: Modifier = Modifier) {
    val scenery = LocalExtraColors.current.scenery
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val egg = Size(w * 0.28f, h * 0.38f)
        drawOval(Color(0xFFF7F1E1), Offset(w * 0.22f, h * 0.28f), egg)
        drawOval(Color(0xFFCDEBE6), Offset(w * 0.5f, h * 0.24f), egg)
        drawArc(scenery.branch, 0f, 180f, true, Offset(w * 0.08f, h * 0.24f), Size(w * 0.84f, h * 0.66f))
        listOf(0.62f to 0.5f, 0.72f to 0.62f, 0.8f to 0.56f).forEach { (y, shift) ->
            drawLine(
                scenery.grain,
                Offset(w * (shift - 0.36f), h * y),
                Offset(w * (shift + 0.2f), h * (y - 0.05f)),
                h * 0.05f,
                StrokeCap.Round,
            )
        }
    }
}

/** Thanh tiến độ của phiên học, chim đi dọc theo phần đã làm. [fraction] từ 0 đến 1. */
@Composable
fun BirdProgress(fraction: Float, modifier: Modifier = Modifier) {
    val shown by animateFloatAsState(fraction.coerceIn(0f, 1f), label = "bird")
    BoxWithConstraints(modifier.fillMaxWidth().height(36.dp)) {
        RoundedProgress(
            fraction,
            Modifier.align(Alignment.BottomCenter),
            color = sceneAccent()?.strong ?: MaterialTheme.colorScheme.primary,
        )
        val size = 32.dp
        Bird(
            LocalScene.current.mascot,
            // Bụng chim đè nhẹ lên thanh.
            Modifier.offset(x = (maxWidth - size) * shown, y = 30.dp - size * BIRD_BOTTOM)
                .wrapContentSize(Alignment.TopStart, unbounded = true)
                .size(size),
        )
    }
}

private const val TWIGS = 64
private const val TURN = (2 * Math.PI).toFloat()
