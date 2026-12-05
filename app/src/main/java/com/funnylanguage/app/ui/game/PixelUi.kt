package com.funnylanguage.app.ui.game

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/** Góc gần vuông cho phong cách pixel. */
internal val PixelShape = RoundedCornerShape(3.dp)

/** Bóng đổ cứng lệch xuống phải, không nhoè, như trong game pixel. */
internal fun Modifier.hardShadow(): Modifier = drawBehind {
    val step = 5.dp.toPx()
    drawRect(Color.Black.copy(alpha = 0.3f), topLeft = Offset(step, step), size = size)
}

/** Khung cảnh pixel: cắt góc vuông và viền đậm. */
internal fun Modifier.pixelFrame(): Modifier = this
    .border(4.dp, Color(0xFF2E3440), RectangleShape)
    .padding(4.dp)
    .graphicsLayer { clip = true; shape = RectangleShape }
