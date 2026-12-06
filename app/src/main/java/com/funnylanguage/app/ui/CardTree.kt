package com.funnylanguage.app.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/** Số kiểu cây của mỗi khu. */
private const val DESIGNS = 5

/**
 * Cây chìm ở góc dưới bên phải một khối. Mỗi khu có năm kiểu, chọn theo [variant]; các khối liền
 * nhau nên dùng số liên tiếp để khác nhau, từ vòng thứ hai cây thấp hơn một chút.
 *
 * Khu Nhật: anh đào cổ thụ, anh đào rủ, cành hoa chìa ngang, đôi anh đào non, chậu bonsai;
 * cảnh Momiji dùng cùng dáng cây với lá phong.
 * Khu Anh: sồi, đôi thông, liễu, cành quả mọng, táo.
 *
 * Vẽ mờ và nằm sau chữ; ban đêm treo vài đốm đèn. Cảnh khác thì không vẽ gì.
 */
fun DrawScope.cardTree(scene: Scene, scenery: Scenery, variant: Int = 0) {
    val japanese = scene == Scene.JAPAN || scene == Scene.MOMIJI
    // Giáng sinh để trống thân khối cho chữ và số liệu dễ đọc.
    if (scene == Scene.PORT) {
        portStack(scenery, variant)
        return
    }
    if (scene == Scene.CHINA) {
        if (!scenery.festive) chinaCard(scenery, variant)
        return
    }
    if (scenery.festive) return
    if (!japanese && scene != Scene.EUROPE) return
    val design = Math.floorMod(variant, DESIGNS)
    val round = Math.floorMod(Math.floorDiv(variant, DESIGNS), 2)
    // Khối thấp thì cây thấp theo, khối cao cũng không cho cây quá lớn.
    val height = minOf(size.height * 0.84f, 118.dp.toPx()) * (1f - 0.14f * round)
    val brush = TreeBrush(
        scope = this,
        scene = scene,
        scenery = scenery,
        height = height,
        base = Offset(size.width - height * 0.3f, size.height + 4.dp.toPx()),
        alpha = if (scenery.night) 0.27f else 0.25f,
    )
    val lamps = if (japanese) brush.japanese(design) else brush.european(design)
    if (scenery.night) lamps.forEach { (x, y) -> glow(LAMP, brush.at(x, y), 1.6.dp.toPx(), 0.55f) }
}


/** Dụng cụ vẽ một cây: toạ độ tính theo chiều cao cây, gốc ở chân thân, y hướng lên. */
private class TreeBrush(
    val scope: DrawScope,
    val scene: Scene,
    val scenery: Scenery,
    val height: Float,
    val base: Offset,
    val alpha: Float,
) {
    fun at(x: Float, y: Float) = base + Offset(x * height, -y * height)

    /** Cành cong từ ([fx], [fy]) qua điểm uốn ([bx], [by]) đến ([tx], [ty]). */
    fun limb(fx: Float, fy: Float, bx: Float, by: Float, tx: Float, ty: Float, width: Float, color: Color = scenery.branch) {
        val from = at(fx, fy)
        val bend = at(bx, by)
        val to = at(tx, ty)
        val path = Path().apply {
            moveTo(from.x, from.y)
            quadraticTo(bend.x, bend.y, to.x, to.y)
        }
        scope.drawPath(path, color, alpha = alpha, style = Stroke(width * height, cap = StrokeCap.Round))
    }

    fun puff(color: Color, x: Float, y: Float, radius: Float, strength: Float = 0.7f) {
        scope.drawCircle(color, radius * height, at(x, y), alpha = alpha * strength)
    }

    fun flower(x: Float, y: Float, radius: Float, extra: Float = 0.08f) {
        scope.flora(scene, scenery, at(x, y), radius * height, alpha + extra, shade(x, y))
    }

    fun blade(x: Float, y: Float, dx: Float, dy: Float, color: Color = scenery.nearTree, extra: Float = 0f) {
        scope.leaf(color, at(x, y), dx * height, -dy * height, alpha + extra)
    }

    /** Chùm hoa: quầng hồng, một bông lớn và một bông nhỏ. */
    fun cluster(x: Float, y: Float, radius: Float) {
        puff(crown(x, y), x, y, radius * 1.5f, 0.45f)
        flower(x, y, radius)
        flower(x + radius, y + radius * 0.8f, radius * 0.6f, 0.05f)
    }

    fun petals(vararg spots: Pair<Float, Float>) {
        spots.forEach { (x, y) ->
            if (scene == Scene.MOMIJI) flower(x, y, 0.04f, 0.05f)
            else blade(x, y, 0.06f, -0.03f, scenery.sakura, 0.05f)
        }
    }

    /** Màu lá phong khác nhau theo vị trí, cố định giữa các lần vẽ. */
    private fun shade(x: Float, y: Float) = ((x + y) * 37).toInt()

    /** Màu tán cây của khu Nhật tại một vị trí. */
    fun crown(x: Float, y: Float): Color =
        if (scene == Scene.MOMIJI) scenery.mapleColor(shade(x, y)) else scenery.sakura
}

/** Vẽ cây kiểu [design] của khu Nhật, trả về chỗ treo đèn. */
private fun TreeBrush.japanese(design: Int): List<Pair<Float, Float>> = when (design) {
    // Anh đào cổ thụ nghiêng, hoa thành từng chùm.
    0 -> {
        limb(0.08f, 0f, -0.04f, 0.28f, 0.05f, 0.55f, 0.075f)
        limb(0f, 0.3f, -0.2f, 0.52f, -0.46f, 0.55f, 0.035f)
        limb(0.03f, 0.48f, 0f, 0.7f, -0.18f, 0.82f, 0.03f)
        limb(0.04f, 0.5f, 0.2f, 0.66f, 0.26f, 0.8f, 0.028f)
        cluster(-0.46f, 0.57f, 0.085f)
        cluster(-0.27f, 0.58f, 0.065f)
        cluster(-0.18f, 0.84f, 0.1f)
        cluster(0.04f, 0.72f, 0.085f)
        cluster(0.26f, 0.82f, 0.095f)
        petals(-0.62f to 0.3f, -0.5f to 0.1f, -0.78f to 0.18f)
        listOf(-0.4f to 0.5f, -0.16f to 0.76f, 0.22f to 0.74f)
    }

    // Anh đào rủ: các nhành hoa buông xuống.
    1 -> {
        limb(0.14f, 0f, 0.04f, 0.4f, 0.08f, 0.7f, 0.065f)
        listOf(-0.5f to 0.34f, -0.32f to 0.18f, -0.14f to 0.28f, 0.22f to 0.3f).forEachIndexed { index, (x, low) ->
            val top = 0.96f - index % 2 * 0.07f
            limb(0.08f, 0.7f, x * 0.7f, top + 0.16f, x, low, 0.012f)
            listOf(0.2f, 0.52f, 0.84f).forEach { along ->
                flower(x * (0.62f + 0.38f * along), top - (top - low) * along, 0.05f)
            }
        }
        petals(-0.66f to 0.14f, -0.46f to 0.05f)
        listOf(-0.42f to 0.62f, -0.12f to 0.76f, 0.2f to 0.58f)
    }

    // Một cành hoa chìa ngang từ mép phải.
    2 -> {
        limb(0.42f, 0.34f, 0.04f, 0.4f, -0.62f, 0.68f, 0.045f)
        limb(0.06f, 0.43f, -0.1f, 0.24f, -0.34f, 0.2f, 0.022f)
        limb(-0.22f, 0.52f, -0.24f, 0.74f, -0.1f, 0.84f, 0.018f)
        cluster(-0.62f, 0.69f, 0.075f)
        cluster(-0.36f, 0.2f, 0.08f)
        cluster(-0.1f, 0.85f, 0.09f)
        cluster(-0.33f, 0.58f, 0.06f)
        cluster(0.16f, 0.46f, 0.07f)
        petals(-0.8f to 0.36f, -0.66f to 0.08f, -0.08f to 0.06f)
        listOf(-0.46f to 0.6f, -0.16f to 0.3f)
    }

    // Đôi anh đào non, tán tròn.
    3 -> {
        limb(0.12f, 0f, 0.1f, 0.2f, 0.1f, 0.5f, 0.05f)
        limb(-0.42f, 0f, -0.44f, 0.12f, -0.4f, 0.3f, 0.035f)
        listOf(Triple(0.1f, 0.66f, 0.25f), Triple(-0.07f, 0.54f, 0.15f), Triple(0.28f, 0.54f, 0.15f),
            Triple(-0.4f, 0.4f, 0.17f)).forEach { (x, y, r) -> puff(crown(x, y), x, y, r, 0.65f) }
        listOf(0.02f to 0.74f, 0.2f to 0.66f, -0.1f to 0.52f, 0.14f to 0.52f, -0.45f to 0.45f, -0.33f to 0.35f)
            .forEach { (x, y) -> flower(x, y, 0.055f) }
        petals(-0.68f to 0.1f, -0.2f to 0.12f)
        listOf(0.1f to 0.84f, -0.4f to 0.56f)
    }

    // Anh đào bonsai trong chậu.
    else -> {
        scope.drawRoundRect(
            scenery.branch,
            topLeft = at(-0.3f, 0.2f),
            size = Size(0.52f * height, 0.14f * height),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(0.05f * height),
            alpha = alpha + 0.1f,
        )
        limb(-0.04f, 0.2f, 0.18f, 0.34f, -0.04f, 0.46f, 0.07f)
        limb(-0.04f, 0.46f, -0.2f, 0.56f, -0.04f, 0.66f, 0.045f)
        limb(-0.08f, 0.46f, -0.28f, 0.44f, -0.42f, 0.54f, 0.025f)
        cluster(-0.42f, 0.58f, 0.095f)
        cluster(-0.02f, 0.72f, 0.12f)
        cluster(0.17f, 0.58f, 0.075f)
        petals(-0.55f to 0.14f, -0.42f to 0.28f)
        listOf(-0.24f to 0.68f, 0.14f to 0.76f)
    }
}

/** Vẽ cây kiểu [design] của khu Anh, trả về chỗ treo đèn. */
private fun TreeBrush.european(design: Int): List<Pair<Float, Float>> = when (design) {
    // Cây sồi tán tròn.
    0 -> {
        limb(0.05f, 0f, 0.02f, 0.25f, 0.03f, 0.5f, 0.085f)
        limb(0.03f, 0.3f, -0.1f, 0.42f, -0.22f, 0.52f, 0.035f)
        listOf(Triple(-0.26f, 0.58f, 0.17f), Triple(0.02f, 0.72f, 0.25f), Triple(0.28f, 0.58f, 0.18f),
            Triple(0.02f, 0.5f, 0.16f)).forEach { (x, y, r) -> puff(scenery.leaf, x, y, r) }
        listOf(-0.34f to 0.62f, -0.2f to 0.76f, -0.02f to 0.88f, 0.14f to 0.76f, -0.1f to 0.6f, -0.58f to 0.14f)
            .forEachIndexed { index, (x, y) -> blade(x, y, if (index % 2 == 0) 0.1f else -0.1f, 0.05f) }
        listOf(-0.24f to 0.6f, 0f to 0.86f, 0.2f to 0.6f)
    }

    // Đôi cây thông, một cao một thấp.
    1 -> {
        scope.pine(scenery.nearTree, at(0.08f, 0f).x, base.y, height * 0.98f, alpha + 0.04f)
        scope.pine(scenery.leaf, at(-0.36f, 0f).x, base.y, height * 0.64f, alpha + 0.04f)
        listOf(-0.62f to 0.1f, -0.2f to 0.08f).forEach { (x, y) -> blade(x, y, 0.03f, 0.1f) }
        listOf(0.08f to 0.86f, -0.04f to 0.5f, 0.2f to 0.36f, -0.36f to 0.54f)
    }

    // Cây liễu rủ.
    2 -> {
        limb(0.14f, 0f, 0.02f, 0.34f, 0.08f, 0.68f, 0.07f)
        puff(scenery.leaf, 0.04f, 0.78f, 0.2f, 0.6f)
        listOf(-0.52f to 0.34f, -0.36f to 0.2f, -0.2f to 0.32f, 0.24f to 0.28f).forEachIndexed { index, (x, low) ->
            val top = 0.94f - index % 2 * 0.08f
            limb(0.08f, 0.7f, x * 0.65f, top + 0.18f, x, low, 0.012f, scenery.leaf)
            listOf(0.25f, 0.5f, 0.75f, 1f).forEach { along ->
                val side = if ((along * 4).toInt() % 2 == 0) 0.07f else -0.07f
                blade(x * (0.62f + 0.38f * along), top - (top - low) * along, side, -0.05f, scenery.leaf, 0.05f)
            }
        }
        listOf(-0.4f to 0.64f, 0f to 0.82f, 0.2f to 0.54f)
    }

    // Cành lá có quả mọng chìa từ mép phải.
    3 -> {
        limb(0.42f, 0.3f, 0.02f, 0.38f, -0.6f, 0.62f, 0.04f)
        limb(0.04f, 0.4f, -0.08f, 0.66f, -0.02f, 0.82f, 0.02f)
        limb(-0.2f, 0.46f, -0.26f, 0.26f, -0.4f, 0.18f, 0.018f)
        listOf(-0.6f to 0.62f, -0.44f to 0.56f, -0.28f to 0.5f, -0.1f to 0.43f, 0.12f to 0.38f,
            -0.05f to 0.62f, -0.03f to 0.8f, -0.36f to 0.2f).forEach { (x, y) ->
            blade(x, y, -0.07f, 0.14f)
            blade(x, y, 0.1f, -0.1f, scenery.leaf)
        }
        listOf(-0.5f to 0.5f, -0.46f to 0.45f, -0.55f to 0.43f, 0.04f to 0.72f, 0.09f to 0.68f, -0.28f to 0.18f)
            .forEach { (x, y) -> puff(Color(0xFFD8453C), x, y, 0.032f, 1.8f) }
        listOf(-0.2f to 0.66f, -0.56f to 0.22f)
    }

    // Cây táo.
    else -> {
        limb(0.06f, 0f, 0.1f, 0.2f, 0.02f, 0.44f, 0.08f)
        limb(0.04f, 0.28f, 0.18f, 0.36f, 0.24f, 0.48f, 0.03f)
        listOf(Triple(-0.18f, 0.58f, 0.22f), Triple(0.14f, 0.68f, 0.23f), Triple(0.26f, 0.46f, 0.14f),
            Triple(-0.38f, 0.46f, 0.12f)).forEach { (x, y, r) -> puff(scenery.leaf, x, y, r) }
        listOf(-0.3f to 0.52f, -0.12f to 0.7f, 0.06f to 0.56f, 0.22f to 0.76f, 0.24f to 0.48f, -0.38f to 0.06f)
            .forEach { (x, y) -> puff(Color(0xFFD8453C), x, y, 0.045f, 1.8f) }
        blade(-0.62f, 0.1f, 0.1f, 0.04f)
        listOf(-0.2f to 0.78f, 0.1f to 0.84f, -0.42f to 0.58f)
    }
}
