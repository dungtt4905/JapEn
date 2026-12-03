package com.funnylanguage.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Chuyển động của giao diện Giáng sinh. Mọi hiệu ứng lặp chạy theo nhịp chung của [MotionBeat]: khoảng
// 20 khung mỗi giây, dừng khi app không ở trước mặt hoặc lâu không chạm, đứng yên khi máy tắt chuyển động.

/** Đèn LED nhiều màu, đủ đậm để sáng rõ trên nền tuyết: vàng, đỏ, xanh lá, xanh dương. */
internal val FESTIVE_BULBS = listOf(Color(0xFFFFB81C), Color(0xFFE8343F), Color(0xFF22A45D), Color(0xFF2F86E8))

/**
 * Tuyết rơi: [count] bông ba cỡ, cứ mười một bông có một bông sáu cánh. [t] chạy lặp từ 0 đến 1,
 * [strength] làm mờ cả lớp.
 */
internal fun DrawScope.snowfall(color: Color, t: Float, count: Int = 48, strength: Float = 1f) {
    repeat(count) { index ->
        // Rải đều bằng bội số của các tỷ lệ vô tỷ, cố định giữa các khung hình.
        val x = (index * 0.618034f) % 1f
        val start = (index * 0.754878f + 0.13f) % 1f
        // Tốc độ là số nguyên để vòng lặp liền mạch.
        val speed = if (index % 4 == 0) 2 else 1
        val progress = (start + t * speed) % 1f
        val at = Offset(
            size.width * x + wave(progress, 2 + index % 3) * 14.dp.toPx(),
            size.height * progress,
        )
        if (index % 11 == 4) {
            val radius = (4f + index % 3).dp.toPx()
            rotate(progress * 360f, pivot = at) { snowflake(Xmas.Ice, at, radius, 0.8f * strength) }
        } else {
            val radius = (1f + index % 3 * 0.7f).dp.toPx()
            val alpha = (0.35f + index % 3 * 0.18f) * strength
            // Bóng xanh băng giúp bông tuyết trắng còn thấy trên nền sáng.
            drawCircle(Xmas.Ice, radius * 1.5f, at, alpha = alpha * 0.45f)
            drawCircle(color, radius, at, alpha = alpha)
        }
    }
}

/** Bông tuyết sáu cánh, mỗi cánh có hai nhánh nhỏ. */
private fun DrawScope.snowflake(color: Color, center: Offset, radius: Float, alpha: Float) {
    val width = radius * 0.15f
    repeat(6) { arm ->
        rotate(arm * 60f, pivot = center) {
            val fork = center + Offset(0f, -radius * 0.55f)
            drawLine(color, center, center + Offset(0f, -radius), width, StrokeCap.Round, alpha = alpha)
            listOf(-1f, 1f).forEach { side ->
                val tip = fork + Offset(side * radius * 0.26f, -radius * 0.26f)
                drawLine(color, fork, tip, width, StrokeCap.Round, alpha = alpha)
            }
        }
    }
}

/** Thỉnh thoảng một ngôi sao loé lên rồi tắt; phần lớn thời gian trời yên. */
internal fun DrawScope.twinkles(t: Float, strength: Float = 1f) {
    TWINKLES.forEachIndexed { index, (x, y) ->
        val swell = wave(t + index * 0.173f, 1 + index % 2).coerceAtLeast(0f)
        // Luỹ thừa bậc cao làm quãng sáng ngắn lại.
        val bright = swell * swell * swell * swell
        if (bright > 0.05f) {
            val radius = (3.5f + index % 3 * 1.5f).dp.toPx() * (0.5f + 0.5f * bright)
            val color = if (index % 2 == 0) Xmas.Gold else Color(0xFF6FA8DC)
            sparkle(color, Offset(size.width * x, size.height * y), radius, bright * strength)
        }
    }
}

private fun DrawScope.sparkle(color: Color, center: Offset, radius: Float, alpha: Float) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawCircle(color, radius * 0.8f, center, alpha = alpha * 0.16f)
    drawPath(path, color, alpha = alpha)
}

/** Đèn nhấp nháy dịu trên cây vẽ bằng [christmasTree] cùng vị trí: quả châu sáng lên, sao toả quầng. */
internal fun DrawScope.treeLights(x: Float, base: Float, height: Float, t: Float, strength: Float = 1f) {
    BAUBLE_SPOTS.forEachIndexed { index, (dx, up) ->
        val bright = 0.2f + 0.6f * (wave(t + index * 0.31f, 2 + index % 2) + 1) / 2
        glow(baubleColor(index), Offset(x + dx * height, base - up * height), height * 0.025f, bright * strength)
    }
    val top = Offset(x, base - height * STAR_UP)
    val pulse = (wave(t, 2) + 1) / 2
    drawCircle(Xmas.Gold, height * (0.12f + 0.04f * pulse), top, alpha = (0.12f + 0.12f * pulse) * strength)
}

/** Đèn của cây Noel và cửa sổ cabin trong [winter]. */
internal fun DrawScope.winterLights(tall: Float, t: Float) {
    treeLights(size.width * 0.86f, size.height - tall * 0.06f, tall * 0.6f, t, 0.85f)
}

/**
 * Dây đèn vàng võng thành từng nhịp ngay dưới mép trên của đầu thẻ, sáng dịu lần lượt. Đặt sau chữ;
 * ngoài giao diện Giáng sinh thì không vẽ gì.
 */
@Composable
internal fun Modifier.ledSwag(): Modifier {
    if (!LocalExtraColors.current.scenery.festive) return this
    val time = loop(3_600)
    return drawWithCache {
        val spans = (size.width / 120.dp.toPx()).roundToInt().coerceAtLeast(1)
        val span = size.width / spans
        val top = 1.dp.toPx()
        val sag = 7.dp.toPx()
        val wire = Path()
        val bulbs = ArrayList<Offset>(spans * BULBS_PER_SPAN)
        repeat(spans) { part ->
            val from = Offset(span * part, top)
            val control = Offset(from.x + span / 2, top + sag * 2)
            val to = Offset(from.x + span, top)
            wire.moveTo(from.x, from.y)
            wire.quadraticTo(control.x, control.y, to.x, to.y)
            repeat(BULBS_PER_SPAN) { bulb ->
                val u = (bulb + 0.5f) / BULBS_PER_SPAN
                val v = 1 - u
                bulbs += from * (v * v) + control * (2 * v * u) + to * (u * u) + Offset(0f, 3.dp.toPx())
            }
        }
        val line = Stroke(1.dp.toPx())
        onDrawBehind {
            drawPath(wire, Xmas.Cream, alpha = 0.35f, style = line)
            val t = time.value
            bulbs.forEachIndexed { index, at ->
                val bright = 0.55f + 0.45f * (wave(t - index * 0.11f) + 1) / 2
                glow(FESTIVE_BULBS[index % FESTIVE_BULBS.size], at, 2.4.dp.toPx(), bright)
            }
        }
    }
}

/**
 * Sao và hoa tuyết bung ra một lần khi hoàn thành việc. Không vẽ gì ở giao diện khác hoặc khi máy
 * tắt chuyển động.
 */
@Composable
internal fun FestiveBurst(modifier: Modifier = Modifier) {
    if (!LocalExtraColors.current.scenery.festive || !motionEnabled()) return
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(1_600, easing = LinearOutSlowInEasing)) }
    Canvas(modifier) {
        val t = progress.value
        if (t > 0f && t < 1f) burst(t)
    }
}

/** Một khung của chùm pháo mừng, [t] từ 0 đến 1; các mảnh bay ra rồi rơi nhẹ và mờ dần. */
internal fun DrawScope.burst(t: Float) {
    val reach = size.minDimension * 0.5f + 40.dp.toPx()
    repeat(BURST_PIECES) { index ->
        val angle = index * 6.2832f / BURST_PIECES
        val far = reach * (0.55f + index % 3 * 0.22f) * t
        val at = center + Offset(cos(angle) * far, sin(angle) * far + 30.dp.toPx() * t * t)
        val radius = (4f + index % 3 * 1.5f).dp.toPx()
        val fade = 1f - t * t
        rotate(t * 160f + index * 20f, pivot = at) {
            when (index % 3) {
                0 -> star(Xmas.Gold, at, radius * 1.2f, fade)
                1 -> snowflake(Xmas.Ice, at, radius, fade)
                else -> drawCircle(baubleColor(0), radius * 0.55f, at, alpha = fade)
            }
        }
    }
}

private const val BULBS_PER_SPAN = 4
private const val BURST_PIECES = 18

/** Vị trí sao loé theo tỷ lệ, tránh vùng chữ giữa màn hình. */
private val TWINKLES = listOf(
    0.08f to 0.1f, 0.9f to 0.07f, 0.64f to 0.2f, 0.04f to 0.4f, 0.96f to 0.35f, 0.3f to 0.05f,
    0.94f to 0.66f, 0.06f to 0.72f, 0.5f to 0.9f, 0.8f to 0.82f,
)

/** Vật điểm riêng của từng khối ở màn chính. */
internal enum class BlockCharm { TORII, CABIN, SNOWMAN }

/**
 * Cảnh Giáng sinh trong thân khối: đồi tuyết, thông sáng đèn, [charm], tuyết rơi và vài đốm đèn. Cảnh nằm
 * ở dải đáy và sau chữ; khối cần chừa [BLOCK_SCENE] ở dưới. Ngoài giao diện Giáng sinh thì không vẽ gì.
 */
@Composable
internal fun Modifier.snowyBlock(charm: BlockCharm): Modifier {
    val scenery = LocalExtraColors.current.scenery
    if (!scenery.festive) return this
    val snow = loop(11_000)
    val lights = loop(4_200)
    return drawBehind {
        val w = size.width
        val h = size.height
        val strip = BLOCK_SCENE.toPx()
        val shift = charm.ordinal * 0.29f

        hill(scenery.farHill, h - strip * 0.55f, h - strip * 0.95f, h - strip * 0.5f, 0.55f)
        BLOCK_PINES.forEach { (x, tall) ->
            pine(scenery.nearTree, w * x, h - strip * 0.2f, strip * tall)
            pine(scenery.leaf, w * x + strip * 0.3f, h - strip * 0.12f, strip * tall * 0.7f, 0.9f)
        }
        hill(scenery.ground, h - strip * 0.16f, h - strip * 0.42f, h - strip * 0.22f, 0.9f)
        when (charm) {
            BlockCharm.TORII -> torii(w * 0.5f, h - strip * 0.22f, strip * 0.55f)
            BlockCharm.CABIN -> cabin(scenery, w * 0.5f, h - strip * 0.22f, strip * 0.55f, 1f)
            BlockCharm.SNOWMAN -> snowman(scenery, w * 0.5f, h - strip * 0.14f, strip * 0.62f, 1f)
        }

        // Cây Noel lớn ở góc phải, cao hơn dải cảnh; một cây nhỏ ở góc trái.
        // Khối chủ đề thấp, chữ dài hết chiều ngang nên cây chỉ cao hơn dải cảnh một chút.
        val tall = if (charm == BlockCharm.SNOWMAN) strip * 1.15f else minOf(strip * 1.75f, h * 0.7f)
        val big = Offset(w - tall * 0.36f, h - strip * 0.14f)
        val small = Offset(w * 0.12f, h - strip * 0.12f)
        christmasTree(scenery, big.x, big.y, tall)
        christmasTree(scenery, small.x, small.y, strip * 0.9f)
        gift(big.x - tall * 0.3f, h - strip * 0.08f, strip * 0.24f, Xmas.Berry, Xmas.Gold)
        gift(small.x + strip * 0.42f, h - strip * 0.06f, strip * 0.2f, Xmas.Gold, Xmas.Berry)
        treeLights(big.x, big.y, tall, lights.value + shift)
        treeLights(small.x, small.y, strip * 0.9f, lights.value + shift + 0.4f)

        BLOCK_LIGHTS.forEachIndexed { index, (x, y) ->
            val bright = 0.25f + 0.65f * (wave(lights.value + shift + index * 0.23f, 1 + index % 2) + 1) / 2
            val color = FESTIVE_BULBS[index % FESTIVE_BULBS.size]
            glow(color, Offset(w * x, h * y), 2.2.dp.toPx(), bright)
        }
        clipRect { snowfall(scenery.snow, (snow.value + shift) % 1f, count = 26, strength = 0.75f) }
    }
}

/** Chiều cao dải cảnh ở đáy khối. */
internal val BLOCK_SCENE = 64.dp

/** Vị trí ngang và chiều cao (theo dải cảnh) của các cụm thông nền. */
private val BLOCK_PINES = listOf(0.24f to 0.72f, 0.35f to 0.52f, 0.62f to 0.62f, 0.71f to 0.8f)

/** Đốm đèn rải ở mép khối và khoảng trống bên phải các dòng chữ. */
private val BLOCK_LIGHTS = listOf(
    0.02f to 0.18f, 0.98f to 0.12f, 0.5f to 0.04f, 0.66f to 0.52f, 0.78f to 0.44f, 0.025f to 0.55f,
    0.975f to 0.4f, 0.42f to 0.66f, 0.58f to 0.7f,
)
