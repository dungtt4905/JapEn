package com.funnylanguage.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.domain.Area

/** Cờ của khu học: cờ Nhật Bản cho tiếng Nhật, cờ Liên hiệp Anh cho tiếng Anh. */
@Composable
fun FlagIcon(area: Area, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(7.dp)
    Canvas(
        modifier.size(width = 48.dp, height = 32.dp).clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), shape),
    ) {
        if (area == Area.JA) japan() else unionJack()
    }
}

private fun DrawScope.japan() {
    drawRect(Color.White)
    drawCircle(Color(0xFFBC002D), radius = size.height * 0.3f)
}

private fun DrawScope.unionJack() {
    val blue = Color(0xFF012169)
    val red = Color(0xFFC8102E)
    // Vẽ trên lưới 60×30 theo mẫu chuẩn rồi kéo cho vừa khung.
    scale(size.width / 60f, size.height / 30f, pivot = Offset.Zero) {
        val full = Offset(60f, 30f)
        drawRect(blue, size = androidx.compose.ui.geometry.Size(60f, 30f))
        fun diagonals(color: Color, width: Float) {
            drawLine(color, Offset.Zero, full, width)
            drawLine(color, Offset(60f, 0f), Offset(0f, 30f), width)
        }
        diagonals(Color.White, 6f)
        // Sọc chéo đỏ lệch về một bên ở từng góc.
        val halves = Path().apply {
            listOf(60f to 30f, 0f to 30f, 0f to 0f, 60f to 0f).forEachIndexed { index, (x, y) ->
                moveTo(30f, 15f)
                if (index % 2 == 0) {
                    lineTo(x, 15f)
                    lineTo(x, y)
                } else {
                    lineTo(30f, y)
                    lineTo(x, y)
                }
                close()
            }
        }
        clipPath(halves) { diagonals(red, 4f) }
        drawLine(Color.White, Offset(30f, 0f), Offset(30f, 30f), 10f)
        drawLine(Color.White, Offset(0f, 15f), Offset(60f, 15f), 10f)
        drawLine(red, Offset(30f, 0f), Offset(30f, 30f), 6f)
        drawLine(red, Offset(0f, 15f), Offset(60f, 15f), 6f)
    }
}
