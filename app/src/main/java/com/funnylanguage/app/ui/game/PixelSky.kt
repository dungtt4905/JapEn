package com.funnylanguage.app.ui.game

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/** Số điểm ảnh theo chiều ngang của cảnh pixel; mỗi điểm được phóng to thành ô vuông sắc cạnh. */
private const val COLUMNS = 112

/**
 * Cảnh nền kiểu pixel art của trò "Chữ rơi": trời chuyển màu bằng chấm xen kẽ, mặt trời (hoặc trăng sao),
 * mây, chim, núi, đồi thông và anh đào, đồng cỏ, cánh hoa rơi (đêm: đom đóm, mùa lễ hội: tuyết).
 * [ground] là bề dày mặt đất, khớp với chỗ thẻ nghĩa chạm đất.
 */
@Composable
fun PixelSky(time: Float, night: Boolean, festive: Boolean, ground: Dp, modifier: Modifier = Modifier) {
    val holder = remember { arrayOfNulls<PixelScene>(1) }
    Canvas(modifier) {
        val cell = size.width / COLUMNS
        val rows = ceil(size.height / cell).toInt().coerceAtLeast(1)
        val scene = holder[0]?.takeIf { it.h == rows } ?: PixelScene(COLUMNS, rows).also { holder[0] = it }
        scene.render(time, night, festive, (ground.toPx() / cell).roundToInt())
        val height = (rows * cell).roundToInt()
        drawImage(
            scene.image,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(COLUMNS, rows),
            // Canh đáy ảnh với đáy khung để mặt đất nằm đúng chỗ; phần thừa cắt ở trên trời.
            dstOffset = IntOffset(0, (size.height - height).roundToInt()),
            dstSize = IntSize(size.width.roundToInt(), height),
            filterQuality = FilterQuality.None,
        )
    }
}

private class PixelPalette(
    val sky: IntArray,
    val sun: Int,
    val sunLight: Int,
    val glow: Int,
    val cloud: Int,
    val cloudShade: Int,
    val far: Int,
    val farShade: Int,
    val farTop: Int,
    val mist: Int,
    val hill: Int,
    val hillTop: Int,
    val pine: Int,
    val pineLight: Int,
    val trunk: Int,
    val blossom: Int,
    val blossomLight: Int,
    val blossomShade: Int,
    val ground: Int,
    val groundShade: Int,
    val rim: Int,
    val blade: Int,
    val bladeLight: Int,
)

private fun c(v: Long) = v.toInt()

private val DAY = PixelPalette(
    sky = intArrayOf(c(0xFF5FAEE3), c(0xFF7CC0EA), c(0xFF9CD2F0), c(0xFFC0E3F5), c(0xFFE2F3FA)),
    sun = c(0xFFFFD45C), sunLight = c(0xFFFFF0A8), glow = c(0xFFFFF4C8),
    cloud = c(0xFFFFFFFF), cloudShade = c(0xFFCFE2EE),
    far = c(0xFF8FB3D3), farShade = c(0xFF7AA0C3), farTop = c(0xFFAACAE3),
    mist = c(0xFFE6F4FA),
    hill = c(0xFF7DB87F), hillTop = c(0xFF9ACD8F),
    pine = c(0xFF3F7A55), pineLight = c(0xFF56966A), trunk = c(0xFF7A5442),
    blossom = c(0xFFF4A6C2), blossomLight = c(0xFFFBD0DF), blossomShade = c(0xFFD9839F),
    ground = c(0xFF7CC46E), groundShade = c(0xFF5A9E56), rim = c(0xFFA8DE8E),
    blade = c(0xFF4E9150), bladeLight = c(0xFF94D47E),
)

private val NIGHT = PixelPalette(
    sky = intArrayOf(c(0xFF0B1230), c(0xFF121C40), c(0xFF1B2A52), c(0xFF263A66), c(0xFF31497A)),
    sun = c(0xFFF3EFD8), sunLight = c(0xFFFFFFF2), glow = c(0xFF3C4E80),
    cloud = c(0xFF3A4870), cloudShade = c(0xFF2A3658),
    far = c(0xFF2E3E66), farShade = c(0xFF243356), farTop = c(0xFF3E517E),
    mist = c(0xFF4A5C8A),
    hill = c(0xFF1E3A3C), hillTop = c(0xFF2B4D4A),
    pine = c(0xFF12282A), pineLight = c(0xFF1C3A3A), trunk = c(0xFF3A2A24),
    blossom = c(0xFF8A5C7E), blossomLight = c(0xFFA77897), blossomShade = c(0xFF6E4864),
    ground = c(0xFF22443A), groundShade = c(0xFF173027), rim = c(0xFF33604C),
    blade = c(0xFF2E5A45), bladeLight = c(0xFF4A8462),
)

private val DAY_SNOW = PixelPalette(
    sky = intArrayOf(c(0xFF8DB4DA), c(0xFFA6C6E3), c(0xFFBFD6EB), c(0xFFD6E6F2), c(0xFFECF3F9)),
    sun = c(0xFFFFD45C), sunLight = c(0xFFFFF0A8), glow = c(0xFFFFF4D8),
    cloud = c(0xFFFFFFFF), cloudShade = c(0xFFD3DFEA),
    far = c(0xFFB4C8DE), farShade = c(0xFF9DB4CF), farTop = c(0xFFFFFFFF),
    mist = c(0xFFF4F8FC),
    hill = c(0xFFE3ECF5), hillTop = c(0xFFFFFFFF),
    pine = c(0xFF3D6B5A), pineLight = c(0xFF4F826C), trunk = c(0xFF6B4F42),
    blossom = c(0xFFF4A6C2), blossomLight = c(0xFFFBD0DF), blossomShade = c(0xFFD9839F),
    ground = c(0xFFFFFFFF), groundShade = c(0xFFD6E2EE), rim = c(0xFFFFFFFF),
    blade = c(0xFFD6E2EE), bladeLight = c(0xFFFFFFFF),
)

private val NIGHT_SNOW = PixelPalette(
    sky = intArrayOf(c(0xFF0D1632), c(0xFF16224A), c(0xFF203260), c(0xFF2D4274), c(0xFF3A5286)),
    sun = c(0xFFF3EFD8), sunLight = c(0xFFFFFFF2), glow = c(0xFF3E5288),
    cloud = c(0xFF4A5A80), cloudShade = c(0xFF34436A),
    far = c(0xFF5A6C96), farShade = c(0xFF46577F), farTop = c(0xFFD5DEEE),
    mist = c(0xFF6A7DA6),
    hill = c(0xFF9DAECD), hillTop = c(0xFFC8D4E8),
    pine = c(0xFF1A2A44), pineLight = c(0xFF24385A), trunk = c(0xFF2E2430),
    blossom = c(0xFF8A5C7E), blossomLight = c(0xFFA77897), blossomShade = c(0xFF6E4864),
    ground = c(0xFFC3D0E6), groundShade = c(0xFF9AAAC6), rim = c(0xFFE2E9F5),
    blade = c(0xFF9AAAC6), bladeLight = c(0xFFE2E9F5),
)

private const val TAU = (2 * PI).toFloat()
private const val WHITE = -1 // 0xFFFFFFFF
private val BAYER = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)

/** Ngưỡng 0..1 của ma trận Bayer 4×4, để chấm xen kẽ thay cho pha màu. */
private fun bayer(x: Int, y: Int) = (BAYER[(y and 3) * 4 + (x and 3)] + 0.5f) / 16f

/**
 * Chọn màu dải theo độ sâu [t] (0..1) qua [colors]: phần lớn mỗi dải là màu đặc,
 * chỉ một dải chấm mỏng ở ranh giới hai màu.
 */
private fun band(colors: IntArray, t: Float, x: Int, y: Int): Int {
    val last = colors.size - 1
    val pos = t.coerceIn(0f, 1f) * last
    val i = pos.toInt().coerceAtMost(last)
    if (i == last) return colors[last]
    val edge = ((pos - i - 0.78f) / 0.22f).coerceIn(0f, 1f)
    return if (edge > bayer(x, y)) colors[i + 1] else colors[i]
}

private fun hash(i: Int): Float {
    val v = sin(i * 12.9898f) * 43758.547f
    return v - floor(v)
}

private fun wrap(v: Float, m: Float) = ((v % m) + m) % m

private class PixelRidge(val base: Float, val low: Float, val high: Float, val seed: Float, val f1: Float, val f2: Float, val peaky: Boolean) {
    fun y(x: Int, width: Int): Int {
        val u = x.toFloat() / width
        val a = 0.5f + 0.5f * sin(u * f1 * TAU + seed)
        val b = 0.5f + 0.5f * sin(u * f2 * TAU + seed * 1.7f)
        val v = (a * 0.65f + b * 0.35f).let { if (peaky) it.pow(1.7f) else it }
        return (base - (low + (high - low) * v)).roundToInt()
    }
}

private class PixelScene(val w: Int, val h: Int) {
    private val buf = IntArray(w * h)
    private val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val image = bitmap.asImageBitmap()

    private fun set(x: Int, y: Int, color: Int) {
        if (x in 0 until w && y in 0 until h) buf[y * w + x] = color
    }

    fun render(time: Float, night: Boolean, festive: Boolean, groundRows: Int) {
        if (festive) {
            renderChristmas(time, night, groundRows)
            bitmap.setPixels(buf, 0, w, 0, 0, w, h)
            return
        }
        val p = when {
            night && festive -> NIGHT_SNOW
            night -> NIGHT
            festive -> DAY_SNOW
            else -> DAY
        }
        val top = h - groundRows

        sky(p, top)
        if (night) stars(time) else sunRays(p, time)
        sun(p, night)
        for (i in 0..2) {
            val s = w * (0.05f + hash(i + 600) * 0.025f)
            cloud(wrap(hash(i + 610) * (w + 60f) + time * 0.7f, w + 60f) - 30f, h * (0.22f + hash(i + 620) * 0.1f), s, p)
        }
        if (!night) birds(time)

        // Núi xa: sườn phải tối hơn, đỉnh sáng; mùa lễ hội có tuyết trên đỉnh.
        val far = PixelRidge(top - h * 0.1f, h * 0.05f, h * 0.2f, 1.3f, 1.4f, 3.3f, peaky = true)
        for (x in 0 until w) {
            val ry = far.y(x, w)
            val shadeSide = far.y(x + 4, w) - far.y(x - 4, w) > 2
            for (y in ry until h) {
                val depth = y - ry
                val color = when {
                    depth == 0 -> p.farTop
                    festive && depth < 3 && ry < far.base - (far.high * 0.45f) -> WHITE
                    shadeSide -> p.farShade
                    else -> p.far
                }
                set(x, y, color)
            }
        }
        // Đồi gần với thông xen anh đào.
        val hill = PixelRidge(top + 1f, h * 0.05f, h * 0.12f, 4.1f, 0.8f, 2.1f, peaky = false)
        for (x in 0 until w) {
            val ry = hill.y(x, w)
            for (y in ry until h) set(x, y, if (y == ry) p.hillTop else p.hill)
        }
        for (i in 0 until 14) {
            val x = ((i + 0.15f + hash(i + 500) * 0.7f) / 14f * w).toInt()
            val height = (h * (0.045f + hash(i + 510) * 0.04f)).toInt().coerceAtLeast(7)
            val base = hill.y(x, w) + 1
            if (!festive && i % 3 == 1) blossomTree(x, base, height, i, p) else pine(x, base, height, festive, p)
        }
        for (i in 0..2) {
            val s = w * (0.075f + hash(i + 700) * 0.035f)
            cloud(wrap(hash(i + 710) * (w + 80f) + time * (1.2f + i * 0.4f), w + 80f) - 40f, h * (0.07f + hash(i + 720) * 0.07f), s, p)
        }

        groundLayer(p, top, time, night, festive)
        particles(p, top, time, night, festive)
        bitmap.setPixels(buf, 0, w, 0, 0, w, h)
    }

    private fun sky(p: PixelPalette, top: Int) {
        for (y in 0 until h) {
            val t = y.toFloat() / (top * 0.95f)
            for (x in 0 until w) buf[y * w + x] = band(p.sky, t, x, y)
        }
    }

    private fun stars(time: Float) {
        for (i in 0 until 34) {
            val x = (hash(i + 430) * w).toInt()
            val y = (hash(i + 440) * h * 0.5f).toInt()
            val twinkle = sin(time * (1.2f + hash(i + 400) * 2f) + i)
            if (twinkle < -0.3f) continue
            set(x, y, if (twinkle > 0.4f) WHITE else c(0xFF8FA0C8))
            if (twinkle > 0.85f && hash(i + 450) > 0.6f) {
                val dim = c(0xFF6A7AA8)
                set(x - 1, y, dim); set(x + 1, y, dim); set(x, y - 1, dim); set(x, y + 1, dim)
            }
        }
    }

    private fun sunCenter() = Pair((w * 0.78f).toInt(), (h * 0.11f).toInt())

    /** Tia nắng chấm quay chậm quanh mặt trời. */
    private fun sunRays(p: PixelPalette, time: Float) {
        val (cx, cy) = sunCenter()
        val r = w * 0.065f
        for (k in 0 until 8) {
            val angle = k / 8f * TAU + time * 0.15f
            var d = r * 1.35f
            while (d < r * 1.75f) {
                set((cx + cos(angle) * d).roundToInt(), (cy + sin(angle) * d).roundToInt(), p.sunLight)
                d += 1f
            }
        }
    }

    private fun sun(p: PixelPalette, night: Boolean) {
        val (cx, cy) = sunCenter()
        val r = w * 0.065f
        val reach = (r * 1.8f).toInt() + 1
        for (y in cy - reach..cy + reach) for (x in cx - reach..cx + reach) {
            val dx = x - cx
            val dy = y - cy
            val d = hypot(dx.toFloat(), dy.toFloat())
            when {
                d <= r -> set(x, y, if (dx + dy < -r * 0.5f) p.sunLight else p.sun)
                d <= r * 1.8f && bayer(x, y) < (1f - (d - r) / (r * 0.8f)) * 0.5f -> set(x, y, p.glow)
            }
        }
        if (night) {
            val crater = c(0xFFD9D2B6)
            set(cx - 2, cy - 1, crater); set(cx - 1, cy - 1, crater); set(cx + 2, cy + 2, crater); set(cx + 1, cy + 3, crater)
        }
    }

    private fun cloud(fx: Float, fy: Float, s: Float, p: PixelPalette) {
        val cx = fx.roundToInt()
        val cy = fy.roundToInt()
        fun inside(x: Int, y: Int): Boolean {
            val dx = (x - cx).toFloat()
            val dy = (y - cy).toFloat()
            if (dx in -1.4f * s..1.4f * s && dy in -0.1f * s..0.5f * s) return true
            return hypot(dx + 0.85f * s, dy) <= 0.55f * s ||
                hypot(dx + 0.2f * s, dy + 0.3f * s) <= 0.8f * s ||
                hypot(dx - 0.6f * s, dy + 0.1f * s) <= 0.62f * s ||
                hypot(dx - 1.15f * s, dy - 0.1f * s) <= 0.45f * s
        }
        val rx = (s * 1.9f).toInt() + 1
        for (y in cy - (s * 1.2f).toInt() - 1..cy + (s * 0.6f).toInt() + 1) for (x in cx - rx..cx + rx) {
            if (!inside(x, y)) continue
            set(x, y, if (!inside(x, y + 2)) p.cloudShade else p.cloud)
        }
    }

    private fun birds(time: Float) {
        val ink = c(0xFF3E5468)
        for (i in 0..2) {
            val x = (wrap(hash(i + 660) * (w + 20f) + time * (3f + hash(i + 670) * 3f), w + 20f) - 10f).toInt()
            val y = (h * (0.14f + hash(i + 680) * 0.14f) + sin(time * 0.9f + i * 2f) * 1.5f).toInt()
            val up = sin(time * 7f + i * 1.3f) > 0f
            set(x, y, ink)
            set(x - 1, y - 1, ink); set(x + 1, y - 1, ink)
            if (up) {
                set(x - 2, y - 2, ink); set(x + 2, y - 2, ink)
            } else {
                set(x - 2, y - 1, ink); set(x + 2, y - 1, ink)
            }
        }
    }

    private fun pine(cx: Int, base: Int, height: Int, snow: Boolean, p: PixelPalette) {
        set(cx, base, p.trunk)
        set(cx, base - 1, p.trunk)
        val tier = ((height - 2) / 3 + 1).coerceAtLeast(3)
        for (t in 0..2) {
            val bottom = base - 2 - t * (tier - 1)
            for (j in 0 until tier) {
                val y = bottom - j
                val half = ((tier - 1 - j) * 0.7f + (2 - t) * 0.6f).toInt()
                for (dx in -half..half) {
                    val color = when {
                        snow && j >= tier - 2 -> WHITE
                        dx < 0 -> p.pineLight
                        else -> p.pine
                    }
                    set(cx + dx, y, color)
                }
            }
        }
    }

    private fun blossomTree(cx: Int, base: Int, height: Int, seed: Int, p: PixelPalette) {
        val trunkTop = base - (height * 0.45f).toInt()
        for (y in trunkTop..base) {
            set(cx, y, p.trunk)
            set(cx + 1, y, p.trunk)
        }
        val r = (height * 0.33f).coerceAtLeast(3f)
        val cy = base - height * 0.62f
        val puffs = listOf(Triple(-0.7f, 0.15f, 0.8f), Triple(0.75f, 0.15f, 0.8f), Triple(0f, -0.35f, 0.85f))
        fun inside(x: Int, y: Int) = puffs.any { (ox, oy, k) -> hypot(x - (cx + 0.5f + ox * r), y - (cy + oy * r)) <= r * k }
        val reach = (r * 1.7f).toInt() + 1
        for (y in (cy - reach).toInt()..(cy + reach).toInt()) for (x in cx - reach..cx + reach) {
            if (!inside(x, y)) continue
            val color = when {
                !inside(x, y + 1) -> p.blossomShade
                !inside(x - 1, y - 1) || hash(x * 31 + y * 17 + seed) > 0.88f -> p.blossomLight
                else -> p.blossom
            }
            set(x, y, color)
        }
    }

    private fun groundLayer(p: PixelPalette, top: Int, time: Float, night: Boolean, festive: Boolean) {
        val edges = IntArray(w) { x -> (top - 1 + sin(x.toFloat() / w * TAU * 1.5f + 0.7f) * 1.2f).roundToInt() }
        for (x in 0 until w) {
            val e = edges[x]
            for (y in e until h) {
                val t = (y - e).toFloat() / (h - e).coerceAtLeast(1)
                set(x, y, if (y == e) p.rim else band(intArrayOf(p.ground, p.groundShade), t * 1.3f - 0.3f, x, y))
            }
        }
        if (festive) {
            for (i in 0 until 12) {
                val x = (hash(i + 820) * w).toInt()
                val y = edges[x.coerceIn(0, w - 1)] + 2 + (hash(i + 830) * (h - top - 3)).toInt()
                val twinkle = sin(time * 3f + i * 1.9f)
                if (twinkle > 0.2f) set(x, y, c(0xFFA8C8EA))
                if (twinkle > 0.8f) {
                    set(x - 1, y, c(0xFFD4E4F4)); set(x + 1, y, c(0xFFD4E4F4))
                }
            }
            return
        }
        // Cỏ: mỗi ngọn 1–3 điểm ảnh, ngọn lắc theo gió.
        for (x in 0 until w) {
            if (hash(x + 900) < 0.4f) continue
            val e = edges[x]
            val height = 1 + (hash(x + 910) * 3f).toInt()
            val sway = if (sin(time * 1.6f + x * 0.35f) > 0.55f) 1 else 0
            for (k in 1..height) set(x + if (k == height) sway else 0, e - k, if (k == height) p.bladeLight else p.blade)
        }
        if (!night) {
            val petals = intArrayOf(WHITE, c(0xFFFFD86B), c(0xFFF7A6C4))
            for (i in 0 until 9) {
                val x = (hash(i + 950) * (w - 4)).toInt() + 2
                val y = edges[x] + 2 + (hash(i + 960) * (h - top - 4).coerceAtLeast(1)).toInt()
                val petal = petals[i % petals.size]
                set(x - 1, y, petal); set(x + 1, y, petal); set(x, y - 1, petal); set(x, y + 1, petal)
                set(x, y, c(0xFFF2B33D))
            }
        }
    }

    private fun particles(p: PixelPalette, top: Int, time: Float, night: Boolean, festive: Boolean) {
        when {
            festive -> for (i in 0 until 40) {
                val near = i % 3 == 0
                val speed = if (near) h * 0.12f else h * 0.06f
                val x = (hash(i) * w + sin(time * 0.8f + i) * (if (near) 2f else 1f)).toInt()
                val y = wrap(hash(i + 100) * h + time * speed, h.toFloat()).toInt()
                if (near) {
                    set(x, y, WHITE); set(x + 1, y, WHITE); set(x, y + 1, WHITE); set(x + 1, y + 1, WHITE)
                } else {
                    set(x, y, c(0xFFE8F0F8))
                }
            }
            night -> for (i in 0 until 14) {
                val x = (hash(i + 1100) * w + sin(time * 0.5f + i * 1.7f) * 4f).toInt()
                val y = (top - h * (0.02f + hash(i + 1110) * 0.22f) + cos(time * 0.7f + i) * 2f).toInt()
                val glow = sin(time * (1.5f + hash(i + 1120) * 2f) + i * 2.3f)
                if (glow < -0.2f) continue
                set(x, y, c(0xFFF4FBB0))
                if (glow > 0.5f) {
                    val halo = c(0xFF8E9A4E)
                    set(x - 1, y, halo); set(x + 1, y, halo); set(x, y - 1, halo); set(x, y + 1, halo)
                }
            }
            else -> for (i in 0 until 24) {
                // Cánh hoa: lật qua lại giữa nằm ngang và dựng đứng như đang xoay.
                val near = i % 3 == 0
                val speed = if (near) h * 0.08f else h * 0.045f
                val drift = if (near) 3f else 2f
                val x = (wrap(hash(i) * (w + 10f) + time * drift + sin(time * 0.9f + i) * 3f, w + 10f) - 5f).toInt()
                val y = wrap(hash(i + 100) * h + time * speed, h.toFloat()).toInt()
                if (!near) {
                    set(x, y, p.blossom)
                    continue
                }
                if (sin(time * (2f + hash(i + 120) * 2f) + i) > 0f) {
                    set(x, y, p.blossom); set(x + 1, y, p.blossomLight)
                } else {
                    set(x, y, p.blossomLight); set(x, y + 1, p.blossom)
                }
            }
        }
    }

    // ---------- Giáng sinh ----------

    private val xmasSkyDusk = intArrayOf(c(0xFF0E1440), c(0xFF1B2160), c(0xFF30287A), c(0xFF52358A), c(0xFF7E4890))
    private val xmasSkyNight = intArrayOf(c(0xFF070B26), c(0xFF0F153B), c(0xFF1D1D55), c(0xFF33266A), c(0xFF553273))
    private val ornaments = intArrayOf(c(0xFFFF4D5E), c(0xFFFFD34D), c(0xFF5EC8FF), c(0xFFFF8AD8), c(0xFF9BFF7A))
    private val ornamentsDim = intArrayOf(c(0xFF8A2A36), c(0xFF8A7020), c(0xFF2E6A8A), c(0xFF8A4A76), c(0xFF4F8A3E))
    private val gold = c(0xFFFFD34D)
    private val goldLight = c(0xFFFFF3B0)

    /** Cảnh Giáng sinh lung linh: trời chạng vạng, dây đèn, cây thông treo châu, nhà sáng đèn, quà, người tuyết. */
    private fun renderChristmas(time: Float, night: Boolean, groundRows: Int) {
        val top = h - groundRows
        val skyColors = if (night) xmasSkyNight else xmasSkyDusk
        for (y in 0 until h) {
            val t = y.toFloat() / (top * 0.95f)
            for (x in 0 until w) buf[y * w + x] = band(skyColors, t, x, y)
        }
        stars(time)
        sparkles(time)
        shootingStar(time)
        moon()

        // Núi xa xanh thẫm, đỉnh phủ tuyết.
        val far = PixelRidge(top - h * 0.1f, h * 0.05f, h * 0.2f, 1.3f, 1.4f, 3.3f, peaky = true)
        for (x in 0 until w) {
            val ry = far.y(x, w)
            val shadeSide = far.y(x + 4, w) - far.y(x - 4, w) > 2
            for (y in ry until h) {
                val depth = y - ry
                val color = when {
                    depth < 2 || (depth < 4 && ry < far.base - far.high * 0.45f) -> c(0xFFDCE4F5)
                    shadeSide -> c(0xFF222A55)
                    else -> c(0xFF2B3566)
                }
                set(x, y, color)
            }
        }

        // Đồi tuyết.
        val hill = PixelRidge(top + 1f, h * 0.05f, h * 0.12f, 4.1f, 0.8f, 2.1f, peaky = false)
        for (x in 0 until w) {
            val ry = hill.y(x, w)
            for (y in ry until h) {
                set(x, y, if (y == ry) WHITE else band(intArrayOf(c(0xFFDCE6F5), c(0xFFB8C6E2)), (y - ry) / 14f, x, y))
            }
        }
        val houseX = (w * 0.2f).toInt()
        house(houseX, hill.y(houseX, w) + 1, time)
        for (i in 0 until 12) {
            val x = ((i + 0.15f + hash(i + 500) * 0.7f) / 12f * w).toInt()
            if (abs(x - houseX) < 9) continue
            val height = (h * (0.045f + hash(i + 510) * 0.04f)).toInt().coerceAtLeast(8)
            christmasTree(x, hill.y(x, w) + 1, height, time, i)
        }
        val bigX = (w * 0.8f).toInt()
        christmasTree(bigX, hill.y(bigX, w) + 2, (h * 0.17f).toInt().coerceAtLeast(14), time, 99)

        // Mặt đất tuyết với ánh lấp lánh, quà và người tuyết.
        groundLayer(DAY_SNOW, top, time, night = true, festive = true)
        snowman((w * 0.07f).toInt(), top)
        val giftColors = intArrayOf(c(0xFFE53950), c(0xFF2E9E5B), c(0xFF3A7BE0), c(0xFFB44FD6))
        for (i in 0 until 5) {
            val x = (w * (0.28f + i * 0.13f + hash(i + 1300) * 0.05f)).toInt()
            gift(x, top, 3 + (hash(i + 1310) * 2f).toInt(), giftColors[i % giftColors.size])
        }

        garland(time)
        particles(DAY_SNOW, top, time, night = false, festive = true)
    }

    private fun moon() {
        val cx = (w * 0.8f).toInt()
        val cy = (h * 0.12f).toInt()
        val r = w * 0.055f
        val reach = (r * 2.2f).toInt() + 1
        for (y in cy - reach..cy + reach) for (x in cx - reach..cx + reach) {
            val d = hypot((x - cx).toFloat(), (y - cy).toFloat())
            when {
                d <= r -> set(x, y, if ((x - cx) + (y - cy) < -r * 0.5f) c(0xFFFFFFF2) else c(0xFFFFF0C8))
                d <= r * 2.2f && bayer(x, y) < (1f - (d - r) / (r * 1.2f)) * 0.55f -> set(x, y, c(0xFF5A4E9A))
            }
        }
        set(cx + 2, cy + 1, c(0xFFE8DCB0)); set(cx - 2, cy + 2, c(0xFFE8DCB0)); set(cx - 1, cy - 2, c(0xFFE8DCB0))
    }

    /** Sao bốn cánh màu vàng nhấp nháy. */
    private fun sparkles(time: Float) {
        for (i in 0 until 9) {
            val x = (hash(i + 1200) * w).toInt()
            val y = (h * (0.05f + hash(i + 1210) * 0.4f)).toInt()
            val phase = sin(time * (1.5f + hash(i + 1220) * 1.5f) + i * 2.1f)
            if (phase < 0f) continue
            set(x, y, goldLight)
            val arm = if (phase > 0.75f) 2 else 1
            for (k in 1..arm) {
                val color = if (k == 1) gold else c(0xFFB08A2E)
                set(x - k, y, color); set(x + k, y, color); set(x, y - k, color); set(x, y + k, color)
            }
        }
    }

    private fun shootingStar(time: Float) {
        val period = 7f
        val t = wrap(time, period)
        if (t > 0.9f) return
        val k = t / 0.9f
        val seed = floor(time / period).toInt()
        val sx = w * (0.05f + hash(seed + 1250) * 0.3f)
        val sy = h * (0.04f + hash(seed + 1260) * 0.1f)
        val hx = sx + k * w * 0.5f
        val hy = sy + k * h * 0.12f
        val trail = intArrayOf(WHITE, goldLight, c(0xFFC9B6F0), c(0xFF8A7AC8), c(0xFF5A4E9A))
        for (j in trail.indices) {
            set((hx - j * 2f).toInt(), (hy - j * 0.5f).toInt(), trail[j])
            set((hx - j * 2f - 1f).toInt(), (hy - j * 0.5f).toInt(), trail[j])
        }
    }

    /** Hai dây đèn màu võng xuống ở mép trên, bóng sáng chạy đuổi nhau. */
    private fun garland(time: Float) {
        val wire = c(0xFF2A2A3A)
        val chase = floor(time * 3f).toInt()
        val half = w / 2
        var bulb = 0
        for (x in 0 until w) {
            val local = (x % half).toFloat() / half
            val y = (1f + 5f * (1f - (2f * local - 1f) * (2f * local - 1f))).roundToInt()
            set(x, y, wire)
            if (x % 5 != 2) continue
            val color = bulb % ornaments.size
            val on = (bulb + chase) % 3 != 0
            if (on) {
                // Viền sáng gọn quanh bóng đèn.
                val halo = ornamentsDim[color]
                set(x - 1, y + 1, halo); set(x - 1, y + 2, halo); set(x + 2, y + 1, halo); set(x + 2, y + 2, halo)
                set(x, y + 3, halo); set(x + 1, y + 3, halo)
            }
            val lit = if (on) ornaments[color] else ornamentsDim[color]
            set(x, y + 1, lit); set(x + 1, y + 1, lit); set(x, y + 2, lit); set(x + 1, y + 2, lit)
            if (on) set(x, y + 1, WHITE)
            bulb++
        }
    }

    /** Cây thông phủ tuyết treo châu đèn nhấp nháy, ngôi sao vàng trên đỉnh. */
    private fun christmasTree(cx: Int, base: Int, height: Int, time: Float, seed: Int) {
        val pine = c(0xFF1F5A44)
        val pineLight = c(0xFF2C7356)
        set(cx, base, c(0xFF5A3A2A)); set(cx, base - 1, c(0xFF5A3A2A))
        val tier = ((height - 2) / 3 + 1).coerceAtLeast(3)
        var topY = base
        for (t in 0..2) {
            val bottom = base - 2 - t * (tier - 1)
            for (j in 0 until tier) {
                val y = bottom - j
                topY = y
                val half = ((tier - 1 - j) * 0.75f + (2 - t) * 0.7f).toInt()
                for (dx in -half..half) {
                    val n = (cx + dx) * 37 + y * 11 + seed * 7
                    val color = when {
                        j >= tier - 1 && abs(dx) == half -> WHITE
                        hash(n) > 0.86f -> {
                            val k = (hash(n + 3) * ornaments.size).toInt().coerceAtMost(ornaments.size - 1)
                            if (sin(time * 3f + hash(n + 5) * 12f) > -0.2f) ornaments[k] else ornamentsDim[k]
                        }
                        dx < 0 -> pineLight
                        else -> pine
                    }
                    set(cx + dx, y, color)
                }
            }
        }
        // Ngôi sao trên đỉnh, toả sáng nhịp nhàng.
        val sy = topY - 1
        val glow = sin(time * 2.5f + seed) > 0f
        set(cx, sy, goldLight)
        set(cx - 1, sy, gold); set(cx + 1, sy, gold); set(cx, sy - 1, gold); set(cx, sy + 1, gold)
        if (glow) {
            set(cx - 2, sy, c(0xFFB08A2E)); set(cx + 2, sy, c(0xFFB08A2E)); set(cx, sy - 2, c(0xFFB08A2E))
            set(cx - 1, sy - 1, c(0xFFB08A2E)); set(cx + 1, sy - 1, c(0xFFB08A2E))
        }
    }

    /** Ngôi nhà gỗ mái tuyết, cửa sổ sáng ấm. */
    private fun house(cx: Int, base: Int, time: Float) {
        val wall = c(0xFF8A5A44)
        val wallDark = c(0xFF6E4636)
        val left = cx - 5
        val wallTop = base - 6
        for (y in wallTop..base) for (x in left..left + 10) set(x, y, if (x > cx + 2) wallDark else wall)
        // Mái tuyết.
        for (j in 0..4) {
            val y = wallTop - 1 - j
            for (x in left - 1 + j..left + 11 - j) set(x, y, if (j == 0 || x == left - 1 + j || x == left + 11 - j) WHITE else c(0xFFDCE4F5))
        }
        // Ống khói.
        set(cx + 3, wallTop - 5, c(0xFF6E4636)); set(cx + 3, wallTop - 6, WHITE)
        // Cửa sổ ấm áp và cửa ra vào.
        val warm = if (sin(time * 1.3f) > -0.6f) c(0xFFFFD56B) else c(0xFFFFC04A)
        for (y in wallTop + 2..wallTop + 3) for (x in left + 2..left + 4) set(x, y, warm)
        for (y in wallTop + 1..wallTop + 4) for (x in left + 1..left + 5) {
            if (y in wallTop + 2..wallTop + 3 && x in left + 2..left + 4) continue
            if (bayer(x, y) < 0.5f) set(x, y, c(0xFFC98A4A))
        }
        for (y in wallTop + 3..base) for (x in left + 7..left + 8) set(x, y, c(0xFF4A2E22))
        // Vòng nguyệt quế trên cửa.
        set(left + 7, wallTop + 2, c(0xFF2E9E5B)); set(left + 8, wallTop + 2, c(0xFFE53950))
    }

    private fun snowman(cx: Int, ground: Int) {
        val snow = WHITE
        val shade = c(0xFFC9D6EE)
        val outline = c(0xFF8E9EC2)
        fun ball(cy: Int, r: Float) {
            val reach = r.toInt() + 2
            for (y in cy - reach..cy + reach) for (x in cx - reach..cx + reach) {
                val d = hypot((x - cx).toFloat(), (y - cy).toFloat())
                when {
                    d <= r -> set(x, y, if (x - cx + (y - cy) > r * 0.5f) shade else snow)
                    d <= r + 1f -> set(x, y, outline)
                }
            }
        }
        ball(ground - 3, 3f)
        ball(ground - 8, 2.2f)
        set(cx - 1, ground - 9, c(0xFF1A1A1A)); set(cx + 1, ground - 9, c(0xFF1A1A1A))
        set(cx + 1, ground - 8, c(0xFFFF8A2A)); set(cx + 2, ground - 8, c(0xFFFF8A2A))
        for (x in cx - 2..cx + 2) set(x, ground - 6, c(0xFFE53950))
        set(cx + 2, ground - 5, c(0xFFE53950))
        set(cx, ground - 4, c(0xFF1A1A1A)); set(cx, ground - 2, c(0xFF1A1A1A))
        // Mũ.
        for (x in cx - 2..cx + 2) set(x, ground - 11, c(0xFF1A1A1A))
        for (y in ground - 13..ground - 12) for (x in cx - 1..cx + 1) set(x, y, c(0xFF1A1A1A))
    }

    private fun gift(cx: Int, ground: Int, size: Int, color: Int) {
        val dark = (color and 0xFEFEFE ushr 1) or (0xFF shl 24)
        for (y in ground - size until ground) for (x in cx until cx + size + 1) {
            set(x, y, if (x == cx + size / 2 || y == ground - size + size / 2) gold else if (x == cx + size) dark else color)
        }
        set(cx + size / 2 - 1, ground - size - 1, gold); set(cx + size / 2 + 1, ground - size - 1, gold)
    }
}
