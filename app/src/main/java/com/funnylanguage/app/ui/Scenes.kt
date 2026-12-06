package com.funnylanguage.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.JlptLevel

/** Phong cảnh của một nhóm màn hình, cùng loài chim đại diện. */
enum class Scene(val mascot: BirdKind) {
    /** Rừng thông: màn chính và Thói quen. */
    FOREST(BirdKind.KOTORI),

    /** Anh đào, núi, cổng torii, tre: khu tiếng Nhật. */
    JAPAN(BirdKind.MEJIRO),

    /** Đồi, cây sồi, hàng rào, suối: khu tiếng Anh. */
    EUROPE(BirdKind.ROBIN),

    /** Rừng có cú mèo: Cài đặt và Nguồn dữ liệu. */
    GROVE(BirdKind.OWL),

    /** Momiji, lá phong mùa thu: khu tiếng Nhật khi học N1. */
    MOMIJI(BirdKind.MEJIRO),

    /** Cảng biển vẽ kiểu pixel: cẩu giàn, tàu và container. Khu Logistics. */
    PORT(BirdKind.GULL),

    /** Núi sương, chùa, trúc và đèn lồng đỏ: khu tiếng Trung. */
    CHINA(BirdKind.PANDA),
}

/** Chủ đề tự import dùng chung phong cảnh (và màu) với khu tiếng Anh. */
val Area.scene: Scene
    @Composable get() = when {
        this == Area.BJT -> Scene.JAPAN
        this == Area.LOGI -> Scene.PORT
        this == Area.ZH -> Scene.CHINA
        this != Area.JA -> Scene.EUROPE
        LocalJlptLevel.current == JlptLevel.N1 -> Scene.MOMIJI
        else -> Scene.JAPAN
    }

val LocalScene = compositionLocalOf { Scene.FOREST }

/**
 * Nền chung của mọi màn hình: cảnh mờ ở chân trang và vài chiếc lá rơi. [quiet] dùng khi đang học:
 * mờ hơn, không có gì rơi, chỉ thêm cành lá ở hai góc trên.
 */
@Composable
fun SceneBackground(
    scene: Scene,
    quiet: Boolean = false,
    /** Ban đêm treo dây đèn dọc mép trên màn hình. */
    topLights: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) = SeasonTheme(scene) {
    val scenery = LocalExtraColors.current.scenery
    val time = loop(16_000, enabled = !quiet)
    val motion = motionEnabled()
    val statusBar = WindowInsets.statusBars.getTop(LocalDensity.current)
    CompositionLocalProvider(LocalScene provides scene) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Canvas(Modifier.matchParentSize()) {
                val alpha = when {
                    quiet -> if (scenery.festive) 0.28f else if (scenery.night) 0.4f else 0.22f
                    // Rừng và tuyết Giáng sinh vẽ mờ hơn cảnh đêm thường để nội dung nổi lên.
                    else -> if (scenery.festive) 0.62f else if (scenery.night) 0.75f else 0.45f
                }
                val chinaNight = scene == Scene.CHINA && scenery.night && !scenery.festive
                if (chinaNight) chinaNightSky(scenery, quiet)
                if (scenery.festive) winterSky(scenery, stars = !quiet)
                val tall = if (quiet) 84.dp else if (scenery.festive) WINTER_HEIGHT else 150.dp
                backdrop(scene, scenery, tall.toPx(), alpha)
                if (quiet) garland(scene, scenery, statusBar.toFloat(), alpha + 0.25f)
            }
            if (scene == Scene.CHINA && scenery.night && !scenery.festive) {
                Canvas(Modifier.matchParentSize().graphicsLayer()) { chinaNightLanterns(scenery, time.value, quiet) }
            }
            if (!quiet && motion && (scenery.festive || !scenery.night)) {
                Canvas(Modifier.matchParentSize().graphicsLayer()) { falling(scene, scenery, time.value) }
            }
            NightLayer(Modifier.matchParentSize()) { t ->
                val w = size.width
                if (quiet) {
                    // Đang học: chỉ vài bóng đèn mờ trên cành ở thanh trên.
                    val y = statusBar + 36.dp.toPx()
                    stringLights(Offset(w * 0.21f, y), Offset(w * 0.47f, y + 6.dp.toPx()), 7.dp.toPx(), 6, t, 0.7f, bulbs = scenery.bulbs())
                    return@NightLayer
                }
                if (topLights) {
                    val y = statusBar.toFloat()
                    stringLights(Offset(0f, y), Offset(w * 0.52f, y + 2.dp.toPx()), 8.dp.toPx(), 7, t, bulbs = scenery.bulbs())
                    stringLights(Offset(w * 0.52f, y + 2.dp.toPx()), Offset(w, y), 8.dp.toPx(), 6, t + 0.3f, bulbs = scenery.bulbs())
                }
                // Giáng sinh đã có cây và cabin sáng đèn ở chân trang.
                if (scenery.festive) return@NightLayer
                // Dây đèn mắc ngang các ngọn cây ở chân trang.
                val low = size.height - 104.dp.toPx()
                stringLights(Offset(0f, low), Offset(w * 0.46f, low + 22.dp.toPx()), 20.dp.toPx(), 8, t + 0.55f, 0.85f, bulbs = scenery.bulbs())
                stringLights(Offset(w * 0.46f, low + 22.dp.toPx()), Offset(w, low - 14.dp.toPx()), 20.dp.toPx(), 9, t + 0.1f, 0.85f, bulbs = scenery.bulbs())
            }
            // Đèn cây thông ở chân trang, nằm sau nội dung.
            if (!quiet && scenery.festive && scene != Scene.PORT) NightLayer(Modifier.matchParentSize()) { t -> winterLights(WINTER_HEIGHT.toPx(), t) }
            content()
            // Đom đóm (Giáng sinh: tuyết gần và sao loé) ở phía trước, nhỏ và mờ nên không cản đọc.
            if (!quiet) NightLayer(Modifier.matchParentSize()) { t ->
                if (scenery.festive) {
                    snowfall(scenery.snow, t, count = 14, strength = 0.45f)
                    twinkles(t)
                } else {
                    fireflies(t)
                }
            }
        }
    }
}

/** Chiều cao cảnh chân trang mùa Giáng sinh. */
private val WINTER_HEIGHT = 170.dp

private fun DrawScope.backdrop(scene: Scene, scenery: Scenery, tall: Float, alpha: Float) {
    val w = size.width
    val h = size.height
    val top = h - tall
    // Cảng biển giữ cảnh riêng cả mùa Giáng sinh, chỉ thêm cây thông trên cầu cảng.
    if (scene == Scene.PORT) {
        portBackdrop(scenery, tall, alpha)
        if (scenery.festive) christmasTree(scenery, w * 0.93f, h - 8 * 3.dp.toPx(), tall * 0.38f, alpha)
        return
    }
    if (scenery.festive) {
        winter(scene, scenery, tall, alpha)
        return
    }
    when (scene) {
        Scene.JAPAN -> {
            fuji(scenery.mountain, scenery.snow, w * 0.7f, h - tall * 0.2f, tall * 0.75f, alpha)
            hill(scenery.farHill, h - tall * 0.32f, h - tall * 0.58f, h - tall * 0.2f, alpha)
            bamboo(scenery.nearTree, w * 0.07f, h, tall * 0.85f, alpha)
            roundTree(scenery.sakura, scenery.branch, w * 0.9f, h - tall * 0.08f, tall * 0.65f, alpha)
            roundTree(scenery.sakura, scenery.branch, w * 0.76f, h - tall * 0.1f, tall * 0.42f, alpha)
            torii(w * 0.35f, h - tall * 0.14f, tall * 0.3f, alpha)
            hill(scenery.ground, h - tall * 0.08f, h - tall * 0.26f, h - tall * 0.12f, alpha)
        }

        Scene.MOMIJI -> {
            fuji(scenery.mountain, scenery.snow, w * 0.68f, h - tall * 0.2f, tall * 0.75f, alpha)
            hill(scenery.farHill, h - tall * 0.34f, h - tall * 0.6f, h - tall * 0.22f, alpha)
            mapleTree(scenery, w * 0.1f, h - tall * 0.1f, tall * 0.68f, alpha, index = 1)
            mapleTree(scenery, w * 0.89f, h - tall * 0.08f, tall * 0.72f, alpha)
            mapleTree(scenery, w * 0.74f, h - tall * 0.12f, tall * 0.44f, alpha, index = 2)
            torii(w * 0.37f, h - tall * 0.14f, tall * 0.3f, alpha)
            hill(scenery.ground, h - tall * 0.08f, h - tall * 0.26f, h - tall * 0.12f, alpha)
        }

        Scene.EUROPE -> {
            hill(scenery.farHill, h - tall * 0.55f, top + tall * 0.2f, h - tall * 0.25f, alpha)
            roundTree(scenery.farTree, scenery.branch, w * 0.12f, h - tall * 0.22f, tall * 0.65f, alpha)
            roundTree(scenery.nearTree, scenery.branch, w * 0.87f, h - tall * 0.12f, tall * 0.75f, alpha)
            roundTree(scenery.farTree, scenery.branch, w * 0.72f, h - tall * 0.18f, tall * 0.4f, alpha)
            hill(scenery.nearTree, h - tall * 0.12f, h - tall * 0.44f, h - tall * 0.1f, alpha * 0.8f)
            fence(scenery.branch, w * 0.28f, w * 0.58f, h - tall * 0.14f, alpha)
            hill(scenery.ground, h - tall * 0.06f, h - tall * 0.16f, h - tall * 0.1f, alpha)
        }

        Scene.PORT -> Unit

        Scene.CHINA -> chinaBackdrop(scenery, tall, alpha)

        Scene.FOREST, Scene.GROVE -> {
            hill(scenery.farHill, h - tall * 0.38f, h - tall * 0.66f, alpha = alpha)
            listOf(0.04f to 0.55f, 0.15f to 0.36f, 0.8f to 0.42f, 0.93f to 0.68f).forEach { (x, tallness) ->
                pine(scenery.farTree, w * x, h - tall * 0.2f, tall * tallness, alpha)
            }
            listOf(0.1f to 0.38f, 0.3f to 0.24f, 0.68f to 0.3f, 0.87f to 0.45f).forEach { (x, tallness) ->
                pine(scenery.nearTree, w * x, h - tall * 0.05f, tall * tallness, alpha)
            }
            hill(scenery.ground, h - tall * 0.08f, h - tall * 0.2f, alpha = alpha)
        }
    }
}

/** Một cành ngang nhỏ ở giữa thanh trên, [top] là chiều cao thanh trạng thái. */
private fun DrawScope.garland(scene: Scene, scenery: Scenery, top: Float, alpha: Float) {
    val middle = size.width * 0.34f
    val half = minOf(54.dp.toPx(), size.width * 0.13f)
    val from = Offset(middle - half, top + 27.dp.toPx())
    val to = Offset(middle + half, top + 33.dp.toPx())
    drawLine(scenery.branch, from, to, 3.5.dp.toPx(), StrokeCap.Round, alpha = alpha)
    repeat(6) { index ->
        val at = from + (to - from) * (0.07f + index * 0.17f)
        val side = if (index % 2 == 0) 1f else -1f
        if (scene == Scene.PORT) {
            if (index == 0) portGarland(scenery, from, to, alpha)
        } else if (scenery.festive) {
            if (index % 2 == 0) holly(scenery, at, 7.dp.toPx(), alpha)
        } else if (scene == Scene.CHINA) {
            if (index % 2 == 0) lantern(at + Offset(0f, 8.dp.toPx()), 6.dp.toPx(), alpha)
        } else if (scene == Scene.JAPAN || scene == Scene.MOMIJI) {
            flora(scene, scenery, at + Offset(0f, side * 6.dp.toPx()), 7.dp.toPx(), alpha, index)
        } else {
            leaf(scenery.leaf, at, 7.dp.toPx(), side * 14.dp.toPx(), alpha)
        }
    }
}

/** Ban ngày: cánh hoa hoặc lá rơi chầm chậm; Giáng sinh: tuyết rơi. */
private fun DrawScope.falling(scene: Scene, scenery: Scenery, t: Float) {
    if (scenery.festive) {
        snowfall(scenery.snow, t)
        return
    }
    if (scene == Scene.PORT) {
        portGulls(t)
        return
    }
    FALLING.forEachIndexed { index, (x, start, speed) ->
        val progress = (start + t * speed) % 1f
        val at = Offset(
            size.width * x + wave(progress, 2 + index % 3) * 20.dp.toPx(),
            size.height * progress,
        )
        rotate(progress * 360f * (1 + index % 2), pivot = at) {
            when (scene) {
                Scene.JAPAN -> leaf(scenery.sakura, at, 9.dp.toPx(), 5.dp.toPx(), 0.9f)
                Scene.CHINA -> chinaPetal(scenery.sakura, at, 6.dp.toPx())
                Scene.MOMIJI -> maple(scenery.mapleColor(index), at, 9.dp.toPx(), 0.9f)
                Scene.EUROPE -> leaf(
                    if (index % 2 == 0) Color(0xFFD98E3A) else scenery.leaf,
                    at, 11.dp.toPx(), 6.dp.toPx(), 0.75f,
                )
                else -> leaf(scenery.leaf, at, 11.dp.toPx(), 6.dp.toPx(), 0.7f)
            }
        }
    }
}

/** Vị trí ngang, vị trí bắt đầu và tốc độ (số nguyên để vòng lặp liền mạch). */
private val FALLING = listOf(
    Triple(0.08f, 0.15f, 1), Triple(0.27f, 0.62f, 1), Triple(0.46f, 0.34f, 2),
    Triple(0.66f, 0.86f, 1), Triple(0.82f, 0.05f, 1), Triple(0.95f, 0.5f, 2),
)

/** Cảnh đầu trang của một khu học, kèm lời cổ vũ bằng chính thứ tiếng đang học. */
@Composable
fun AreaBanner(area: Area) {
    val scenery = LocalExtraColors.current.scenery
    val japanese = area.japanese
    val scene = area.scene
    if (scene == Scene.CHINA) {
        ChinaBanner(scenery)
        return
    }
    if (scene == Scene.PORT) {
        PortBanner(scenery)
        return
    }
    BoxWithConstraints(Modifier.fillMaxWidth().height(BANNER).clip(MaterialTheme.shapes.extraLarge)) {
        val width = maxWidth
        Canvas(Modifier.matchParentSize()) { if (japanese) japanBanner(scene, scenery) else europeBanner(scenery) }
        NightLayer(Modifier.matchParentSize()) { t ->
            val w = size.width
            stringLights(Offset(0f, 0f), Offset(w * 0.5f, 1.dp.toPx()), 7.dp.toPx(), 8, t, bulbs = scenery.bulbs())
            stringLights(Offset(w * 0.5f, 1.dp.toPx()), Offset(w, 0f), 7.dp.toPx(), 8, t + 0.4f, bulbs = scenery.bulbs())
            if (scenery.festive) {
                twinkles(t, 0.8f)
                snowfall(scenery.snow, t, count = 20, strength = 0.7f)
            }
        }
        Text(
            if (japanese) "がんばって！" else "Keep going!",
            Modifier.padding(start = 20.dp, top = 16.dp),
            style = MaterialTheme.typography.titleLarge.let {
                if (japanese) it.merge(TextStyle(localeList = LocaleList("ja-JP"))) else it
            },
            color = scenery.text,
        )
        if (japanese) {
            // Hai chim vành khuyên đậu trên cành anh đào hoặc cành phong.
            Perched(BirdKind.MEJIRO, 50.dp, x = width - 78.dp, y = 62.dp, mirrored = true)
            Perched(BirdKind.MEJIRO, 38.dp, x = width - 138.dp, y = 55.dp, phase = 2)
        } else {
            // Chim cổ đỏ đậu hàng rào, một con khác bay qua.
            Perched(BirdKind.ROBIN, 50.dp, x = width - 86.dp, y = BANNER - 40.dp, mirrored = true)
            if (!scenery.night) Bird(
                BirdKind.ROBIN,
                Modifier.offset(x = width * 0.40f, y = 48.dp).size(32.dp),
                pose = Pose.FLY,
                phase = 1,
                sings = true,
            )
        }
    }
}

private val BANNER = 128.dp

/** Banner khu tiếng Trung: chùa trong núi sương, đèn lồng treo, lời cổ vũ 加油. */
@Composable
private fun ChinaBanner(scenery: Scenery) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(BANNER).clip(MaterialTheme.shapes.extraLarge)) {
        val width = maxWidth
        Canvas(Modifier.matchParentSize()) { chinaBanner(scenery) }
        NightLayer(Modifier.matchParentSize()) { t ->
            val w = size.width
            stringLights(Offset(0f, 0f), Offset(w * 0.5f, 1.dp.toPx()), 7.dp.toPx(), 8, t, bulbs = scenery.bulbs())
            stringLights(Offset(w * 0.5f, 1.dp.toPx()), Offset(w, 0f), 7.dp.toPx(), 8, t + 0.4f, bulbs = scenery.bulbs())
            if (scenery.festive) {
                twinkles(t, 0.8f)
                snowfall(scenery.snow, t, count = 20, strength = 0.7f)
            }
        }
        Text(
            "加油！",
            Modifier.padding(start = 20.dp, top = 16.dp),
            style = MaterialTheme.typography.titleLarge.merge(TextStyle(localeList = LocaleList("zh-CN"))),
            color = scenery.text,
        )
        Perched(BirdKind.PANDA, 46.dp, x = width - 76.dp, y = BANNER - 40.dp, mirrored = true)
    }
}

/** Banner cảng biển pixel: tàu chạy ngang, hải âu đậu trên cần cẩu, lời cổ vũ kiểu logistics. */
@Composable
private fun PortBanner(scenery: Scenery) {
    val time = loop(40_000, enabled = motionEnabled())
    val boom = 44.dp
    BoxWithConstraints(Modifier.fillMaxWidth().height(BANNER).clip(MaterialTheme.shapes.extraLarge)) {
        val width = maxWidth
        Canvas(Modifier.matchParentSize()) { portBanner(scenery, time.value, boom.toPx()) }
        NightLayer(Modifier.matchParentSize()) { t ->
            val w = size.width
            stringLights(Offset(0f, 0f), Offset(w * 0.5f, 1.dp.toPx()), 7.dp.toPx(), 8, t, bulbs = scenery.bulbs())
            stringLights(Offset(w * 0.5f, 1.dp.toPx()), Offset(w, 0f), 7.dp.toPx(), 8, t + 0.4f, bulbs = scenery.bulbs())
            if (scenery.festive) {
                twinkles(t, 0.8f)
                snowfall(scenery.snow, t, count = 20, strength = 0.7f)
            }
        }
        Text(
            "On time, in full!",
            Modifier.padding(start = 20.dp, top = 16.dp),
            style = MaterialTheme.typography.titleLarge,
            color = scenery.text,
        )
        Perched(BirdKind.GULL, 46.dp, x = width - 76.dp, y = boom, mirrored = true)
    }
}

/** Đặt chim sao cho bụng chạm đúng đường cao [y]. */
@Composable
private fun Perched(kind: BirdKind, size: Dp, x: Dp, y: Dp, mirrored: Boolean = false, phase: Int = 0) {
    Bird(
        kind,
        Modifier.offset(x = x, y = y - size * BIRD_BOTTOM).size(size),
        mirrored = mirrored,
        phase = phase,
        sings = true,
    )
}

private fun DrawScope.sky(scenery: Scenery) {
    drawRect(Brush.verticalGradient(listOf(scenery.skyTop, scenery.skyBottom)))
}

private fun DrawScope.japanBanner(scene: Scene, scenery: Scenery) {
    val w = size.width
    val h = size.height
    sky(scenery)
    // Mặt trời đỏ ban ngày, trăng ban đêm.
    drawCircle(if (scenery.night) scenery.orb else Color(0xFFE8655A), 17.dp.toPx(), Offset(w * 0.52f, h * 0.3f))
    fuji(scenery.mountain, scenery.snow, w * 0.4f, h * 0.9f, h * 0.55f)
    hill(scenery.farHill, h * 0.82f, h * 0.64f, h * 0.86f)
    torii(w * 0.14f, h * 0.92f, h * 0.3f)
    if (scenery.festive) {
        christmasTree(scenery, w * 0.68f, h * 0.95f, h * 0.54f)
        christmasTree(scenery, w * 0.28f, h * 0.93f, h * 0.36f)
    } else if (scene == Scene.MOMIJI) {
        mapleTree(scenery, w * 0.68f, h * 0.95f, h * 0.46f)
        mapleTree(scenery, w * 0.28f, h * 0.93f, h * 0.3f, index = 2)
    } else {
        bamboo(if (scenery.night) scenery.leaf else scenery.farTree, w * 0.68f, h * 0.95f, h * 0.42f)
    }
    hill(scenery.ground, h * 0.9f, h * 0.84f, h * 0.94f)

    // Cành anh đào (hoặc cành phong) chìa vào từ bên phải, đúng độ cao chân hai chú chim.
    val start = Offset(w + 4.dp.toPx(), 66.dp.toPx())
    val end = Offset(w - 146.dp.toPx(), 55.dp.toPx())
    val path = Path().apply {
        moveTo(start.x, start.y)
        quadraticTo(w - 70.dp.toPx(), 68.dp.toPx(), end.x, end.y)
    }
    drawPath(path, scenery.branch, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
    listOf(
        Triple(150f, 52f, 8f), Triple(138f, 66f, 6f), Triple(96f, 74f, 7f), Triple(26f, 76f, 9f),
        Triple(10f, 56f, 7f), Triple(16f, 26f, 8f), Triple(36f, 14f, 6f), Triple(6f, 96f, 6f),
    ).forEachIndexed { index, (fromRight, y, radius) ->
        flora(scene, scenery, Offset(w - fromRight.dp.toPx(), y.dp.toPx()), radius.dp.toPx(), index = index)
    }
}

private fun DrawScope.europeBanner(scenery: Scenery) {
    val w = size.width
    val h = size.height
    sky(scenery)
    drawCircle(scenery.orb, 15.dp.toPx(), Offset(w * 0.66f, h * 0.26f))
    hill(scenery.farHill, h * 0.7f, h * 0.36f, h * 0.76f)
    if (scenery.festive) {
        christmasTree(scenery, w * 0.6f, h * 0.72f, h * 0.46f)
        christmasTree(scenery, w * 0.94f, h * 0.84f, h * 0.7f)
        christmasTree(scenery, w * 0.08f, h * 0.84f, h * 0.46f)
    } else {
        roundTree(scenery.farTree, scenery.branch, w * 0.6f, h * 0.72f, h * 0.4f)
        roundTree(scenery.nearTree, scenery.branch, w * 0.94f, h * 0.84f, h * 0.66f)
        roundTree(scenery.farTree, scenery.branch, w * 0.08f, h * 0.84f, h * 0.4f)
    }
    hill(scenery.nearTree, h * 0.84f, h * 0.62f, h * 0.8f)

    // Cọc rào phải cao đúng chỗ chim đậu.
    fence(scenery.branch, w - 112.dp.toPx(), w - 18.dp.toPx(), h - 22.dp.toPx())
    hill(scenery.ground, h * 0.92f, h * 0.84f, h * 0.9f)
    // Suối uốn qua đồng cỏ, càng gần càng rộng.
    val stream = Path().apply {
        moveTo(w * 0.43f, h * 0.73f)
        cubicTo(w * 0.52f, h * 0.82f, w * 0.24f, h * 0.86f, w * 0.18f, h)
        lineTo(w * 0.34f, h)
        cubicTo(w * 0.36f, h * 0.88f, w * 0.58f, h * 0.83f, w * 0.445f, h * 0.73f)
        close()
    }
    drawPath(stream, scenery.water)
}

/** Nhành nhỏ đứng trước tiêu đề thẻ: hoa anh đào hoặc lá phong ở khu Nhật, hai chiếc lá ở nơi khác, sao khi Giáng sinh. */
@Composable
fun Sprig(modifier: Modifier = Modifier) {
    val scene = LocalScene.current
    val scenery = LocalExtraColors.current.scenery
    Canvas(modifier.size(18.dp)) {
        if (scene == Scene.PORT) {
            portSprig()
        } else if (scene == Scene.CHINA && !scenery.festive) {
            chinaSprig()
        } else if (scenery.festive) {
            // Sao vàng nổi trên cả thẻ đỏ lẫn thẻ xanh.
            star(Xmas.Gold, center, size.minDimension * 0.45f)
        } else if (scene == Scene.JAPAN || scene == Scene.MOMIJI) {
            flora(scene, scenery, center, size.minDimension * 0.5f)
        } else {
            val root = Offset(size.width * 0.4f, size.height)
            leaf(scenery.leaf, root, -size.width * 0.35f, -size.height * 0.65f)
            leaf(scenery.leaf, root, size.width * 0.55f, -size.height * 0.9f)
        }
    }
}

/** Dòng chữ "chưa có gì" kèm một chú chim ngó nghiêng. */
@Composable
fun EmptyNote(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Bird(LocalScene.current.mascot, Modifier.size(34.dp), pose = Pose.TILT, animated = false)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Chim bay trong lúc chờ tải. */
@Composable
fun LoadingBird(modifier: Modifier = Modifier) {
    Box(modifier.padding(32.dp), contentAlignment = Alignment.Center) {
        Bird(LocalScene.current.mascot, Modifier.size(72.dp), pose = Pose.FLY, awake = true)
    }
}
