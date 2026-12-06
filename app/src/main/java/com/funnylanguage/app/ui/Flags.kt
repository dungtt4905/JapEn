package com.funnylanguage.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.domain.Area

/** Biểu tượng khu học: núi Phú Sĩ (Nhật), Big Ben (Anh), tàu container (Logistics), hai người ở văn phòng (BJT), chùa (Trung). */
@Composable
fun FlagIcon(area: Area, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(7.dp)
    Canvas(
        modifier.size(width = 48.dp, height = 32.dp).clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), shape),
    ) {
        when (area) {
            Area.JA -> fuji()
            Area.BJT -> office()
            Area.ZH -> pagoda()
            Area.EN -> bigBen()
            Area.LOGI -> cargo()
            else -> unionJack()
        }
    }
}

/** Núi Phú Sĩ phủ tuyết, mặt trời đỏ và dãy núi xa. */
private fun DrawScope.fuji() {
    scale(size.width / 48f, size.height / 32f, pivot = Offset.Zero) {
        drawRect(Color(0xFFCDE9F7), size = Size(48f, 32f))
        drawCircle(Color(0xFFE53935), radius = 4f, center = Offset(37f, 8f))
        val back = Path().apply {
            moveTo(0f, 32f); lineTo(0f, 26f); lineTo(8f, 21f); lineTo(16f, 28f); lineTo(16f, 32f); close()
        }
        drawPath(back, Color(0xFF7FA6C9))
        val mountain = Path().apply {
            moveTo(5f, 32f); lineTo(19f, 10f); lineTo(23f, 8f); lineTo(27f, 10f); lineTo(43f, 32f); close()
        }
        drawPath(mountain, Color(0xFF3F5F8F))
        val snow = Path().apply {
            moveTo(19f, 10f); lineTo(23f, 8f); lineTo(27f, 10f); lineTo(30f, 15f)
            lineTo(27f, 13.5f); lineTo(24.5f, 16f); lineTo(22f, 13.5f); lineTo(19.5f, 16f); lineTo(16.5f, 15f); close()
        }
        drawPath(snow, Color.White)
    }
}

/** Tháp đồng hồ Big Ben lúc hoàng hôn. */
private fun DrawScope.bigBen() {
    scale(size.width / 48f, size.height / 32f, pivot = Offset.Zero) {
        drawRect(Color(0xFFF3C58B), size = Size(48f, 32f))
        drawRect(Color(0xFFFFE2B8), size = Size(48f, 14f))
        val stone = Color(0xFF8D6E4B)
        val dark = Color(0xFF5D4630)
        drawRect(Color(0xFFB39266), topLeft = Offset(26f, 22f), size = Size(22f, 10f))
        drawRect(Color(0xFFB39266), topLeft = Offset(0f, 24f), size = Size(16f, 8f))
        drawRect(stone, topLeft = Offset(17f, 14f), size = Size(10f, 18f))
        drawRect(dark, topLeft = Offset(16f, 11f), size = Size(12f, 4f))
        val roof = Path().apply { moveTo(17f, 11f); lineTo(22f, 1f); lineTo(27f, 11f); close() }
        drawPath(roof, dark)
        drawCircle(Color(0xFFFFF8E1), radius = 3.6f, center = Offset(22f, 18f))
        drawCircle(dark, radius = 3.6f, center = Offset(22f, 18f), style = Stroke(0.9f))
        drawLine(dark, Offset(22f, 18f), Offset(22f, 15.6f), 0.8f)
        drawLine(dark, Offset(22f, 18f), Offset(23.8f, 18.8f), 0.8f)
        drawRect(dark, topLeft = Offset(20.3f, 25f), size = Size(1.2f, 4f))
        drawRect(dark, topLeft = Offset(22.7f, 25f), size = Size(1.2f, 4f))
    }
}

/** Hai đồng nghiệp ngồi bên bàn làm việc với laptop. */
private fun DrawScope.office() {
    scale(size.width / 48f, size.height / 32f, pivot = Offset.Zero) {
        drawRect(Color(0xFFE3EDF7), size = Size(48f, 32f))
        drawRect(Color(0xFFBFD9EE), topLeft = Offset(17f, 3f), size = Size(14f, 9f))
        drawLine(Color.White, Offset(24f, 3f), Offset(24f, 12f), 1f)
        val skin = Color(0xFFF2C6A0)
        // Người trái: vest xanh đậm, tóc đen.
        drawCircle(skin, radius = 3.4f, center = Offset(12f, 11f))
        drawArc(Color(0xFF263238), 180f, 180f, true, Offset(8.6f, 7.4f), Size(6.8f, 5f))
        drawRoundRect(Color(0xFF1F3A68), Offset(6.5f, 14.5f), Size(11f, 10f), CornerRadius(3f, 3f))
        drawLine(Color.White, Offset(12f, 14.8f), Offset(12f, 19f), 1.4f)
        // Người phải: áo đỏ, tóc nâu.
        drawCircle(skin, radius = 3.4f, center = Offset(36f, 11f))
        drawArc(Color(0xFF6D3B1F), 170f, 200f, true, Offset(32.4f, 7f), Size(7.2f, 6f))
        drawRoundRect(Color(0xFFC2185B), Offset(30.5f, 14.5f), Size(11f, 10f), CornerRadius(3f, 3f))
        // Bàn, laptop, tách cà phê.
        drawRect(Color(0xFF8D6E4B), topLeft = Offset(0f, 24f), size = Size(48f, 8f))
        drawRect(Color(0xFF5D4630), topLeft = Offset(0f, 24f), size = Size(48f, 1.6f))
        drawRoundRect(Color(0xFF455A64), Offset(18.5f, 17f), Size(11f, 7f), CornerRadius(1f, 1f))
        drawRect(Color(0xFF90CAF9), topLeft = Offset(19.7f, 18.2f), size = Size(8.6f, 4.6f))
        drawRect(Color(0xFF37474F), topLeft = Offset(17f, 23.6f), size = Size(14f, 1f))
        drawRect(Color.White, topLeft = Offset(33f, 21.4f), size = Size(3f, 2.6f))
    }
}

/** Chùa ba tầng kiểu Trung Hoa: thân đỏ, mái đen cong vểnh. */
private fun DrawScope.pagoda() {
    scale(size.width / 48f, size.height / 32f, pivot = Offset.Zero) {
        drawRect(Color(0xFFFBE7C6), size = Size(48f, 32f))
        drawCircle(Color(0xFFE53935), radius = 3.6f, center = Offset(40f, 7f))
        drawRect(Color(0xFF7CB342), topLeft = Offset(0f, 28f), size = Size(48f, 4f))
        val red = Color(0xFFB71C1C)
        val roofColor = Color(0xFF2E2A28)
        val gold = Color(0xFFF2B01E)
        fun tier(cx: Float, y: Float, halfRoof: Float, halfBody: Float) {
            drawRect(red, topLeft = Offset(cx - halfBody, y), size = Size(halfBody * 2, 5f))
            drawRect(gold, topLeft = Offset(cx - 0.9f, y + 1.4f), size = Size(1.8f, 3.6f))
            val roof = Path().apply {
                moveTo(cx - halfRoof - 2f, y - 3.2f)
                quadraticBezierTo(cx - halfRoof + 1f, y + 0.4f, cx - halfRoof + 3f, y)
                lineTo(cx + halfRoof - 3f, y)
                quadraticBezierTo(cx + halfRoof - 1f, y + 0.4f, cx + halfRoof + 2f, y - 3.2f)
                quadraticBezierTo(cx + halfRoof - 3f, y - 2.6f, cx, y - 5.4f)
                quadraticBezierTo(cx - halfRoof + 3f, y - 2.6f, cx - halfRoof - 2f, y - 3.2f)
                close()
            }
            drawPath(roof, roofColor)
        }
        tier(24f, 23f, 13f, 7f)
        tier(24f, 16f, 10f, 5.4f)
        tier(24f, 9.4f, 7f, 3.6f)
        drawLine(gold, Offset(24f, 1.2f), Offset(24f, 4.2f), 1f)
    }
}

/** Hai container chồng trên boong tàu, nền trời và biển. */
private fun DrawScope.cargo() {
    scale(size.width / 48f, size.height / 32f, pivot = Offset.Zero) {
        drawRect(Color(0xFFBFE3F5), size = Size(48f, 22f))
        drawRect(Color(0xFF1F5F8B), topLeft = Offset(0f, 22f), size = Size(48f, 10f))
        // Thân tàu.
        val hull = Path().apply {
            moveTo(6f, 20f); lineTo(42f, 20f); lineTo(38f, 26f); lineTo(10f, 26f); close()
        }
        drawPath(hull, Color(0xFF263238))
        fun box(x: Float, y: Float, w: Float, color: Color) {
            drawRect(color, topLeft = Offset(x, y), size = Size(w, 6f))
            var rib = x + 2f
            while (rib < x + w - 1f) {
                drawLine(Color.Black.copy(alpha = 0.25f), Offset(rib, y + 1f), Offset(rib, y + 5f), 0.8f)
                rib += 2.5f
            }
        }
        box(9f, 14f, 14f, Color(0xFFE8711C))
        box(24f, 14f, 14f, Color(0xFF2E7D32))
        box(15f, 8f, 14f, Color(0xFFC62828))
    }
}

private fun DrawScope.unionJack() {
    val blue = Color(0xFF012169)
    val red = Color(0xFFC8102E)
    // Vẽ trên lưới 60×30 theo mẫu chuẩn rồi kéo cho vừa khung.
    scale(size.width / 60f, size.height / 30f, pivot = Offset.Zero) {
        val full = Offset(60f, 30f)
        drawRect(blue, size = Size(60f, 30f))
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
