package com.funnylanguage.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.R
import kotlin.math.cos
import kotlin.math.sin

/** Tổ chim bao quanh [content] (vòng đếm ngược), chim Kotori đậu ở vành dưới. */
@Composable
fun BirdNest(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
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
        Image(
            painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.align(Alignment.BottomCenter).offset(y = 20.dp).size(96.dp),
        )
    }
}

/** Thanh tiến độ của phiên học, chim đi dọc theo phần đã làm. [fraction] từ 0 đến 1. */
@Composable
fun BirdProgress(fraction: Float, modifier: Modifier = Modifier) {
    val shown by animateFloatAsState(fraction.coerceIn(0f, 1f), label = "bird")
    BoxWithConstraints(modifier.fillMaxWidth().height(30.dp)) {
        RoundedProgress(fraction, Modifier.align(Alignment.BottomCenter))
        // Hình vector chừa lề quanh chim: bù lại để chim đứng sát thanh và không tràn hai đầu.
        val x = (maxWidth - 28.dp) * shown - 8.dp
        Image(
            painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.offset(x = x, y = (-9).dp)
                .wrapContentSize(Alignment.TopStart, unbounded = true)
                .size(44.dp),
        )
    }
}

private const val TWIGS = 64
private const val TURN = (2 * Math.PI).toFloat()
