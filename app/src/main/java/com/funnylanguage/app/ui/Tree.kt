package com.funnylanguage.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.TreeStage

val TreeStage.label: String
    get() = when (this) {
        TreeStage.SEED -> "Hạt giống"
        TreeStage.SPROUT -> "Mầm"
        TreeStage.SAPLING -> "Cây non"
        TreeStage.TREE -> "Cây lớn"
    }

/** Tên giai đoạn và số ngày còn lại để lên giai đoạn kế. */
fun treeProgress(streakDays: Int): String {
    val stage = TreeStage.of(streakDays)
    val next = stage.next ?: return "${stage.label} đã trưởng thành"
    return "${stage.label} · còn ${next.fromDays - streakDays} ngày nữa thành ${next.label.lowercase()}"
}

/** Cây của khu [area]: cây lớn ở khu Nhật nở hoa anh đào (N1: lá phong đỏ), ở khu Anh kết quả vàng. */
@Composable
fun TreeIcon(area: Area, stage: TreeStage, modifier: Modifier = Modifier) {
    val current = LocalExtraColors.current.scenery
    val autumn = area.scene == Scene.MOMIJI && !current.festive
    val scenery = if (autumn) momijiScenery(current.night) else current
    val bloom = when {
        // Giáng sinh: quả châu đỏ ở khu Nhật, vàng ở khu khác.
        current.festive && area.japanese -> baubleColor(0)
        autumn -> scenery.sakura
        area == Area.JA -> Color(0xFFFF9DBB)
        area == Area.BJT -> Color(0xFF8FB4FF)
        area == Area.LOGI -> Color(0xFFFF8A3D)
        else -> Color(0xFFFFC233)
    }
    Canvas(modifier.semantics { contentDescription = stage.label }) {
        // Vẽ trên lưới 24×24.
        val unit = size.minDimension / 24f
        scale(unit, pivot = Offset.Zero) { tree(stage, scenery.leaf, scenery.branch, bloom) }
    }
}

private fun DrawScope.tree(stage: TreeStage, leaf: Color, wood: Color, bloom: Color) {
    drawOval(wood, topLeft = Offset(4f, 19f), size = Size(16f, 4f))
    fun trunk(top: Float, width: Float) = drawLine(wood, Offset(12f, 20.5f), Offset(12f, top), width, StrokeCap.Round)
    when (stage) {
        TreeStage.SEED -> drawOval(bloom, topLeft = Offset(9f, 14f), size = Size(6f, 7f))

        TreeStage.SPROUT -> {
            drawLine(leaf, Offset(12f, 20f), Offset(12f, 11f), 2f, StrokeCap.Round)
            blade(leaf, Offset(12f, 12f), Offset(4f, 7f))
            blade(leaf, Offset(12f, 12f), Offset(20f, 5f))
        }

        TreeStage.SAPLING -> {
            trunk(top = 11f, width = 2.4f)
            drawCircle(leaf, 6.5f, Offset(12f, 8.5f))
        }

        TreeStage.TREE -> {
            trunk(top = 11f, width = 3.6f)
            drawCircle(leaf, 5.5f, Offset(7f, 11f))
            drawCircle(leaf, 5.5f, Offset(17f, 11f))
            drawCircle(leaf, 7f, Offset(12f, 7f))
            listOf(Offset(7f, 10f), Offset(11f, 4f), Offset(16f, 7f), Offset(13f, 11f), Offset(19f, 12f))
                .forEach { drawCircle(bloom, 1.5f, it) }
        }
    }
}

/** Một lá nhọn hai đầu, cuống ở [from], ngọn ở [tip]. */
private fun DrawScope.blade(color: Color, from: Offset, tip: Offset) {
    val middle = Offset((from.x + tip.x) / 2, (from.y + tip.y) / 2)
    val side = Offset(-(tip.y - from.y) * 0.45f, (tip.x - from.x) * 0.45f)
    val path = Path().apply {
        moveTo(from.x, from.y)
        quadraticTo(middle.x + side.x, middle.y + side.y, tip.x, tip.y)
        quadraticTo(middle.x - side.x, middle.y - side.y, from.x, from.y)
        close()
    }
    drawPath(path, color)
}
