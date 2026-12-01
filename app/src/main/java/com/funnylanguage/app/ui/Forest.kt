package com.funnylanguage.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Màu của phong cảnh: ban ngày ở chế độ sáng, ban đêm ở chế độ tối. */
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
    val sakura: Color,
    val mountain: Color,
    val snow: Color,
    val water: Color,
    /** Nền biển gỗ, chữ trên biển và vân gỗ. */
    val wood: Color,
    val onWood: Color,
    val grain: Color,
    /** Giáng sinh: có tuyết rơi, cây thông trang trí và chim đội mũ. */
    val festive: Boolean = false,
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
    sakura = Color(0xFFF7A8C0),
    mountain = Color(0xFF7F9CC4),
    snow = Color(0xFFFFFFFF),
    water = Color(0xFF8FD0E8),
    wood = Color(0xFFE2BE8C),
    onWood = Color(0xFF2E1C08),
    grain = Color(0xFFC59A63),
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
    sakura = Color(0xFFB96C8A),
    mountain = Color(0xFF314A6B),
    snow = Color(0xFFBFCBDD),
    water = Color(0xFF2C5F77),
    wood = Color(0xFF5A4029),
    onWood = Color(0xFFF6E6CC),
    grain = Color(0xFF745538),
)

/**
 * Đầu màn hình chính: tên app, ngày, lời chào, chim Kotori đậu trên cành và hai bạn chim bay qua.
 * [pose] của Kotori theo việc đã làm hôm nay.
 */
@Composable
fun ForestHeader(
    date: String,
    greeting: String,
    pose: Pose,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scenery = LocalExtraColors.current.scenery
    Box(
        modifier.fillMaxWidth().heightIn(min = 134.dp).clip(MaterialTheme.shapes.extraLarge)
            .clickable(
                onClickLabel = when {
                    scenery.festive -> "Chuyển sang chế độ sáng"
                    scenery.night -> "Chuyển sang giao diện Giáng sinh"
                    else -> "Chuyển sang chế độ tối"
                },
                onClick = onToggleTheme,
            ),
    ) {
        Canvas(Modifier.matchParentSize()) { forest(scenery) }
        NightLayer(Modifier.matchParentSize()) { t ->
            val w = size.width
            stringLights(Offset(0f, 0f), Offset(w * 0.5f, 1.dp.toPx()), 8.dp.toPx(), 8, t, bulbs = scenery.bulbs())
            stringLights(Offset(w * 0.5f, 1.dp.toPx()), Offset(w, 0f), 8.dp.toPx(), 8, t + 0.4f, bulbs = scenery.bulbs())
            // Vài con đom đóm quanh rừng; Giáng sinh thì tuyết rơi, cây thông nhấp nháy.
            if (scenery.festive) {
                treeLights(w * TREE_X, size.height * TREE_BASE, size.height * TREE_HEIGHT, t)
                twinkles(t, 0.7f)
                snowfall(scenery.snow, t, count = 22, strength = 0.8f)
            } else {
                fireflies(t)
            }
        }
        if (!scenery.night) Bird(
            BirdKind.MEJIRO,
            Modifier.align(Alignment.TopCenter).offset(x = 6.dp, y = 6.dp).size(28.dp),
            pose = Pose.FLY,
            phase = 1,
            sings = true,
        )
        if (!scenery.night) Bird(
            BirdKind.ROBIN,
            Modifier.align(Alignment.TopEnd).offset(x = (-26).dp, y = 10.dp).size(32.dp),
            pose = Pose.FLY,
            mirrored = true,
            phase = 3,
            sings = true,
        )
        Bird(
            BirdKind.KOTORI,
            Modifier.align(Alignment.BottomEnd).offset(x = (-30).dp, y = (-22).dp).size(66.dp),
            pose = pose,
            sings = true,
        )
        // Chừa chỗ bên phải cho chim.
        Column(Modifier.padding(start = 20.dp, top = 14.dp, end = 112.dp, bottom = 30.dp)) {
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

/** Chim trong vòng tròn rừng, dùng khi chúc mừng. */
@Composable
fun BirdBadge(modifier: Modifier = Modifier, size: Dp = 96.dp, kind: BirdKind = LocalScene.current.mascot) {
    val scenery = LocalExtraColors.current.scenery
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier.matchParentSize().clip(CircleShape)
                .background(Brush.verticalGradient(listOf(scenery.nearTree, scenery.ground))),
            contentAlignment = Alignment.Center,
        ) {
            Bird(kind, Modifier.size(size * 0.8f), pose = Pose.HAPPY, awake = true)
        }
        FestiveBurst(Modifier.matchParentSize())
    }
}

private fun DrawScope.forest(scenery: Scenery) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(scenery.skyTop, scenery.skyBottom)))

    val orb = Offset(w * 0.67f, h * 0.24f)
    drawCircle(scenery.orb, 13.dp.toPx(), orb)
    if (scenery.night) {
        // Che một phần để thành trăng khuyết.
        drawCircle(scenery.skyTop, 11.dp.toPx(), orb + Offset(6.dp.toPx(), -4.dp.toPx()))
        STARS.forEach { (x, y) -> drawCircle(scenery.orb, 1.3.dp.toPx(), Offset(w * x, h * y)) }
    }

    hill(scenery.farHill, h * 0.72f, h * 0.52f)
    FAR_TREES.forEach { (x, height) -> pine(scenery.farTree, w * x, h * 0.84f, h * height) }
    NEAR_TREES.forEach { (x, height) -> pine(scenery.nearTree, w * x, h * 0.95f, h * height) }
    hill(scenery.ground, h * 0.88f, h * 0.96f)
    if (scenery.festive) {
        christmasTree(scenery, w * TREE_X, h * TREE_BASE, h * TREE_HEIGHT)
        gift(w * TREE_X - h * 0.2f, h * 0.97f, h * 0.13f, Xmas.Berry, Xmas.Gold)
        gift(w * TREE_X + h * 0.19f, h * 0.98f, h * 0.1f, Xmas.Gold, Xmas.Berry)
    }

    // Cành cây chìa ra từ mép phải, ngay dưới chân Kotori.
    val perch = h - 22.dp.toPx()
    val start = Offset(w + 4.dp.toPx(), perch - 3.dp.toPx())
    val end = Offset(w - 128.dp.toPx(), perch + 5.dp.toPx())
    drawLine(scenery.branch, start, end, 7.dp.toPx(), StrokeCap.Round)
    leaf(scenery.leaf, end, -20.dp.toPx(), -9.dp.toPx())
    leaf(scenery.leaf, end + Offset(14.dp.toPx(), 0f), -6.dp.toPx(), 15.dp.toPx())
}

// Cây thông Noel ở banner: vị trí ngang, gốc và chiều cao.
private const val TREE_X = 0.64f
private const val TREE_BASE = 0.96f
private const val TREE_HEIGHT = 0.45f

// Vị trí theo tỷ lệ chiều ngang và chiều cao.
private val STARS = listOf(0.45f to 0.40f, 0.57f to 0.14f, 0.76f to 0.40f, 0.93f to 0.15f)
private val FAR_TREES = listOf(0.06f to 0.30f, 0.17f to 0.22f, 0.44f to 0.24f, 0.57f to 0.34f, 0.97f to 0.40f)
private val NEAR_TREES = listOf(0.02f to 0.22f, 0.31f to 0.18f, 0.67f to 0.36f, 0.87f to 0.58f)
