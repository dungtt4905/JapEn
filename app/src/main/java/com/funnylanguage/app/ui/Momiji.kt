package com.funnylanguage.app.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin

// Momiji (lá phong mùa thu): phong cảnh và màu của khu tiếng Nhật khi học N1.

private val DayMomiji = DayScenery.copy(
    skyTop = Color(0xFFFFD3A1),
    skyBottom = Color(0xFFFFF1D8),
    farHill = Color(0xFFE5AC60),
    farTree = Color(0xFFD9772F),
    nearTree = Color(0xFFB5451F),
    ground = Color(0xFF8C3B1C),
    branch = Color(0xFF5E3A22),
    leaf = Color(0xFFE8782A),
    text = Color(0xFF4A1D0A),
    // Ở cảnh Momiji, màu "sakura" là màu đỏ chính của lá phong.
    sakura = Color(0xFFD0391F),
    mountain = Color(0xFF8E7A9E),
    water = Color(0xFF9CC7D0),
    wood = Color(0xFFD9A972),
    grain = Color(0xFFBB8A55),
)

private val NightMomiji = NightScenery.copy(
    skyTop = Color(0xFF1A1030),
    skyBottom = Color(0xFF4A2430),
    farHill = Color(0xFF4A2A1C),
    farTree = Color(0xFF3C2016),
    nearTree = Color(0xFF30160F),
    ground = Color(0xFF24100A),
    leaf = Color(0xFFB0602A),
    text = Color(0xFFF8E6D8),
    sakura = Color(0xFFB4432D),
    mountain = Color(0xFF40304F),
    snow = Color(0xFFC9BFD3),
)

fun momijiScenery(night: Boolean): Scenery = if (night) NightMomiji else DayMomiji

val MomijiLightAccent = Accent(Color(0xFFB23A17), Color.White, Color(0xFFFFD9C7), Color(0xFF3B0D00))
val MomijiDarkAccent = Accent(Color(0xFFFFB59A), Color(0xFF5E1600), Color(0xFF802A0C), Color(0xFFFFDBCF))

private fun ColorScheme.autumn(night: Boolean): ColorScheme = if (night) {
    copy(
        primary = Color(0xFFFFB59A), onPrimary = Color(0xFF5C1A00),
        primaryContainer = Color(0xFF7D2D0C), onPrimaryContainer = Color(0xFFFFDBCB),
        secondaryContainer = Color(0xFF55430F), onSecondaryContainer = Color(0xFFFBE3B0),
        background = Color(0xFF17100C), onBackground = Color(0xFFEFE0D6),
        surface = Color(0xFF17100C), onSurface = Color(0xFFEFE0D6),
        surfaceVariant = Color(0xFF52443A), onSurfaceVariant = Color(0xFFD8C2B2),
        surfaceContainerLowest = Color(0xFF100A07), surfaceContainerLow = Color(0xFF2B1D14),
        surfaceContainer = Color(0xFF37251A), surfaceContainerHigh = Color(0xFF412C1F),
        surfaceContainerHighest = Color(0xFF503828),
        outline = Color(0xFFA08C7E), outlineVariant = Color(0xFF634634),
    )
} else {
    copy(
        primary = Color(0xFF9A3B12), onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFDBCB), onPrimaryContainer = Color(0xFF3A0B00),
        secondaryContainer = Color(0xFFFBE3B0), onSecondaryContainer = Color(0xFF2A1D00),
        background = Color(0xFFFAF0E1), onBackground = Color(0xFF2A1A10),
        surface = Color(0xFFFAF0E1), onSurface = Color(0xFF2A1A10),
        surfaceVariant = Color(0xFFEAD3BB), onSurfaceVariant = Color(0xFF4F3B2D),
        surfaceContainerLowest = Color(0xFFFDF5EA), surfaceContainerLow = Color(0xFFF7E3CA),
        surfaceContainer = Color(0xFFF1D6B6), surfaceContainerHigh = Color(0xFFF4DCBF),
        surfaceContainerHighest = Color(0xFFEAC8A4),
        outline = Color(0xFF8A6F5C), outlineVariant = Color(0xFFD9AD85),
    )
}

/**
 * Đổi màu giao diện và phong cảnh theo [scene]; chỉ cảnh Momiji đổi, cảnh khác giữ nguyên.
 * Giao diện Giáng sinh phủ lên mọi mùa nên không đổi sang màu thu.
 */
@Composable
fun SeasonTheme(scene: Scene, content: @Composable () -> Unit) {
    val extra = LocalExtraColors.current
    val colors = MaterialTheme.colorScheme
    val autumn = scene == Scene.MOMIJI && !extra.scenery.festive
    val harbor = scene == Scene.PORT
    val china = scene == Scene.CHINA && !extra.scenery.festive
    val night = extra.scenery.night
    val type = MaterialTheme.typography
    // Cấu trúc giữ nguyên ở mọi cảnh để đổi cấp độ không làm mất trạng thái màn hình.
    CompositionLocalProvider(
        LocalExtraColors provides when {
            autumn -> extra.copy(scenery = momijiScenery(night))
            china -> extra.copy(scenery = chinaScenery(night))
            else -> extra
        },
    ) {
        MaterialTheme(
            colorScheme = when {
                autumn -> colors.autumn(night)
                harbor -> colors.harbor(night)
                china -> colors.china(night)
                else -> colors
            },
            typography = if (harbor || (china && CHINA_PIXEL)) type.manifest() else type,
            content = content,
        )
    }
}

/** Nửa phải của viền lá phong bảy thùy: góc (độ, tính từ đỉnh) và độ dài; nửa trái đối xứng. */
private val MAPLE_SIDE = listOf(
    9f to 0.78f, 17f to 0.8f, 25f to 0.5f, 37f to 0.74f, 50f to 1f, 57f to 0.7f, 67f to 0.72f,
    76f to 0.47f, 89f to 0.66f, 101f to 0.84f, 109f to 0.55f, 124f to 0.36f, 143f to 0.56f, 153f to 0.34f,
)

private val MAPLE = listOf(0f to 1.12f) + MAPLE_SIDE + (180f to 0.16f) +
    MAPLE_SIDE.asReversed().map { (degrees, length) -> -degrees to length }

/** Lá phong có cuống; [turn] xoay lá (độ). */
internal fun DrawScope.maple(color: Color, center: Offset, radius: Float, alpha: Float = 1f, turn: Float = 0f) {
    val path = Path()
    MAPLE.forEachIndexed { index, (degrees, length) ->
        val angle = Math.toRadians(degrees.toDouble())
        val x = center.x + (sin(angle) * length * radius).toFloat()
        val y = center.y - (cos(angle) * length * radius).toFloat()
        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    rotate(turn, pivot = center) {
        drawPath(path, color, alpha = alpha)
        drawLine(color, center, center + Offset(radius * 0.08f, radius * 0.85f), radius * 0.1f, StrokeCap.Round, alpha = alpha)
    }
}

/** Ba màu lá phong xen nhau: đỏ, cam, vàng hổ phách. */
internal fun Scenery.mapleColor(index: Int): Color = when (Math.floorMod(index, 3)) {
    0 -> sakura
    1 -> leaf
    else -> if (night) Color(0xFFB98A2E) else Color(0xFFF2A81D)
}

/** Điểm trang trí của khu Nhật: hoa anh đào (N2), lá phong (N1) hoặc holly (Giáng sinh). */
internal fun DrawScope.flora(
    scene: Scene,
    scenery: Scenery,
    center: Offset,
    radius: Float,
    alpha: Float = 1f,
    index: Int = 0,
) {
    if (scenery.festive) {
        holly(scenery, center, radius * 0.8f, alpha)
    } else if (scene == Scene.MOMIJI) {
        maple(scenery.mapleColor(index), center, radius * 1.15f, alpha, turn = (index * 47 % 90 - 45).toFloat())
    } else {
        blossom(scenery.sakura, center, radius, alpha)
    }
}

/** Cây phong: tán tròn ba màu, rắc thêm vài chiếc lá. */
internal fun DrawScope.mapleTree(scenery: Scenery, x: Float, base: Float, height: Float, alpha: Float = 1f, index: Int = 0) {
    roundTree(scenery.mapleColor(index), scenery.branch, x, base, height, alpha)
    listOf(-0.34f to 0.62f, -0.12f to 0.9f, 0.2f to 0.82f, 0.36f to 0.54f, 0.02f to 0.66f, -0.4f to 0.08f)
        .forEachIndexed { i, (dx, up) ->
            maple(
                scenery.mapleColor(index + 1 + i % 2),
                Offset(x + dx * height, base - up * height),
                height * 0.1f,
                alpha,
                turn = (i * 53 % 100 - 50).toFloat(),
            )
        }
}
