package com.funnylanguage.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.R

/** Màu của khung cảnh rừng: ban ngày ở chế độ sáng, ban đêm ở chế độ tối. */
data class Scenery(
    val night: Boolean,
    val skyTop: Color,
    val skyBottom: Color,
    /** Mặt trời hoặc mặt trăng. */
    val orb: Color,
    val farHill: Color,
    val farTree: Color,
    val nearTree: Color,
    val ground: Color,
    val branch: Color,
    val leaf: Color,
    val text: Color,
)

val DayScenery = Scenery(
    night = false,
    skyTop = Color(0xFFBFE5F5),
    skyBottom = Color(0xFFEAF6DC),
    orb = Color(0xFFFFD166),
    farHill = Color(0xFFA9D39E),
    farTree = Color(0xFF6FAE75),
    nearTree = Color(0xFF3F8455),
    ground = Color(0xFF2F6B3F),
    branch = Color(0xFF7A5232),
    leaf = Color(0xFF5E9E4C),
    text = Color(0xFF0F3320),
)

val NightScenery = Scenery(
    night = true,
    skyTop = Color(0xFF0C1B33),
    skyBottom = Color(0xFF1B3D45),
    orb = Color(0xFFF3EBC6),
    farHill = Color(0xFF1D4238),
    farTree = Color(0xFF17372C),
    nearTree = Color(0xFF0F2A1F),
    ground = Color(0xFF0A1F15),
    branch = Color(0xFF6B4A33),
    leaf = Color(0xFF3F7A4A),
    text = Color(0xFFEAF3E4),
)

/** Đầu màn hình chính: tên app, ngày, lời chào và chim Kotori đậu trên cành. */
@Composable
fun ForestHeader(date: String, greeting: String, modifier: Modifier = Modifier) {
    val scenery = LocalExtraColors.current.scenery
    Box(modifier.fillMaxWidth().heightIn(min = 134.dp).clip(MaterialTheme.shapes.extraLarge)) {
        Canvas(Modifier.matchParentSize()) { forest(scenery) }
        // Hình vector chừa lề rộng quanh chim nên cho lấn ra ngoài một chút để chân chạm cành.
        Image(
            painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 4.dp).offset(y = 5.dp).size(116.dp),
        )
        // Chừa chỗ bên phải cho chim.
        Column(Modifier.padding(start = 20.dp, top = 14.dp, end = 120.dp, bottom = 14.dp)) {
            Text("Kotori", style = MaterialTheme.typography.headlineMedium, color = scenery.text)
            Text(date, style = MaterialTheme.typography.bodyMedium, color = scenery.text)
            Text(
                greeting,
                Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.titleSmall,
                color = scenery.text,
            )
        }
    }
}

/** Chim Kotori trong vòng tròn bầu trời, dùng khi chúc mừng. */
@Composable
fun BirdBadge(modifier: Modifier = Modifier, size: Dp = 96.dp) {
    val scenery = LocalExtraColors.current.scenery
    Box(
        modifier.size(size).clip(CircleShape)
            .background(Brush.verticalGradient(listOf(scenery.nearTree, scenery.ground))),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.requiredSize(size * 1.4f))
    }
}

private fun DrawScope.forest(scenery: Scenery) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(scenery.skyTop, scenery.skyBottom)))

    val orb = Offset(w * 0.64f, h * 0.22f)
    drawCircle(scenery.orb, 15.dp.toPx(), orb)
    if (scenery.night) {
        // Che một phần để thành trăng khuyết.
        drawCircle(scenery.skyTop, 13.dp.toPx(), orb + Offset(7.dp.toPx(), -5.dp.toPx()))
        STARS.forEach { (x, y) -> drawCircle(scenery.orb, 1.3.dp.toPx(), Offset(w * x, h * y)) }
    }

    hill(scenery.farHill, h * 0.72f, h * 0.52f)
    FAR_TREES.forEach { (x, height) -> pine(scenery.farTree, w * x, h * 0.84f, h * height) }
    NEAR_TREES.forEach { (x, height) -> pine(scenery.nearTree, w * x, h * 0.95f, h * height) }
    hill(scenery.ground, h * 0.88f, h * 0.96f)

    // Cành cây chìa ra từ mép phải, ngay dưới chân chim.
    val perch = h - 25.dp.toPx()
    val start = Offset(w + 4.dp.toPx(), perch - 4.dp.toPx())
    val end = Offset(w - 128.dp.toPx(), perch + 4.dp.toPx())
    drawLine(scenery.branch, start, end, 7.dp.toPx(), StrokeCap.Round)
    leaf(scenery.leaf, end, -20.dp.toPx(), -9.dp.toPx())
    leaf(scenery.leaf, end + Offset(14.dp.toPx(), 0f), -6.dp.toPx(), 15.dp.toPx())
}

/** Đồi cong trải hết chiều ngang, hai đầu cao [edge], điểm điều khiển ở [middle]. */
private fun DrawScope.hill(color: Color, edge: Float, middle: Float) {
    val path = Path().apply {
        moveTo(0f, edge)
        quadraticTo(size.width * 0.5f, middle, size.width, edge)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(path, color)
}

/** Cây thông ba tầng, gốc ở ([x], [base]). */
private fun DrawScope.pine(color: Color, x: Float, base: Float, height: Float) {
    val half = height * 0.3f
    val path = Path()
    listOf(0f to 1f, 0.22f to 0.82f, 0.44f to 0.62f).forEach { (lift, width) ->
        val bottom = base - height * lift
        path.moveTo(x - half * width, bottom)
        path.lineTo(x, bottom - height * 0.56f)
        path.lineTo(x + half * width, bottom)
        path.close()
    }
    drawPath(path, color)
}

/** Chiếc lá từ [from] vươn đi một đoạn ([dx], [dy]). */
private fun DrawScope.leaf(color: Color, from: Offset, dx: Float, dy: Float) {
    val tip = from + Offset(dx, dy)
    val middle = from + Offset(dx / 2, dy / 2)
    val side = Offset(-dy * 0.4f, dx * 0.4f)
    val path = Path().apply {
        moveTo(from.x, from.y)
        quadraticTo(middle.x + side.x, middle.y + side.y, tip.x, tip.y)
        quadraticTo(middle.x - side.x, middle.y - side.y, from.x, from.y)
        close()
    }
    drawPath(path, color)
}

// Vị trí theo tỷ lệ chiều ngang và chiều cao.
private val STARS = listOf(0.45f to 0.12f, 0.52f to 0.34f, 0.76f to 0.10f, 0.86f to 0.30f, 0.93f to 0.15f)
private val FAR_TREES = listOf(0.06f to 0.30f, 0.17f to 0.22f, 0.44f to 0.24f, 0.57f to 0.34f, 0.97f to 0.40f)
private val NEAR_TREES = listOf(0.02f to 0.22f, 0.31f to 0.18f, 0.67f to 0.36f, 0.87f to 0.58f)
