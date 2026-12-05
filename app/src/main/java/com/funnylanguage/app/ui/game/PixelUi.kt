package com.funnylanguage.app.ui.game

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.ui.LocalExtraColors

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

@Composable
internal fun PixelCard(content: @Composable () -> Unit) {
    Surface(
        Modifier.fillMaxWidth().hardShadow(),
        shape = PixelShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { content() }
    }
}

/** Mỗi câu một ô vuông: xanh đúng, đỏ sai, xám chưa làm. */
@Composable
internal fun StageDots(total: Int, results: List<Boolean>) {
    val success = LocalExtraColors.current.success.strong
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(end = 8.dp)) {
        repeat(total) { i ->
            val color = when (results.getOrNull(i)) {
                true -> success
                false -> MaterialTheme.colorScheme.error
                null -> MaterialTheme.colorScheme.outlineVariant
            }
            Box(Modifier.size(14.dp).background(color, PixelShape).border(2.dp, Color(0x66000000), PixelShape))
        }
    }
}
