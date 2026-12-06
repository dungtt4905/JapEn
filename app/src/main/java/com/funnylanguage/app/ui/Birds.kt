package com.funnylanguage.app.ui

import android.os.SystemClock
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * Các loài chim của app. Kotori là nhân vật chính; chim vành khuyên (mejiro) hay đậu cành anh đào
 * dùng cho khu Nhật; chim cổ đỏ châu Âu (robin) cho khu Anh; cú mèo cho các màn cài đặt.
 */
enum class BirdKind { KOTORI, MEJIRO, ROBIN, OWL, GULL, PANDA }

enum class Pose { PERCH, SLEEP, HAPPY, TILT, FLY }

/** Chân bụng chim nằm ở tỷ lệ này tính từ mép trên hình vuông, để đặt chim đậu đúng cành. */
const val BIRD_BOTTOM = 60f / 62f

/** Người dùng tắt hiệu ứng chuyển động trong cài đặt máy thì mọi hình đứng yên. */
@Composable
fun motionEnabled(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }
}

/** Nhịp chung của mọi hình chuyển động, tính bằng mili giây. */
private val LocalBeat = staticCompositionLocalOf<LongState> { mutableLongStateOf(0L) }

/**
 * Cấp nhịp cho [content]. Để đỡ tốn pin: chỉ khoảng 20 khung mỗi giây thay vì theo tần số màn hình
 * (tới 120), dừng khi app không ở trước mặt, và đứng yên sau 20 giây không chạm. Chạm lại thì
 * chuyển động tiếp từ đúng khung đang dừng.
 */
@Composable
fun MotionBeat(content: @Composable () -> Unit) {
    val beat = remember { mutableLongStateOf(0L) }
    val touches = remember { mutableIntStateOf(0) }
    if (motionEnabled()) {
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        // Mỗi lần chạm là một lượt đếm 20 giây mới.
        LaunchedEffect(lifecycle, touches.intValue) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                val sleepAt = SystemClock.uptimeMillis() + AWAKE_MILLIS
                while (SystemClock.uptimeMillis() < sleepAt) {
                    delay(FRAME_MILLIS)
                    beat.longValue += FRAME_MILLIS
                }
            }
        }
    }
    // Chỉ quan sát lúc ngón tay đặt xuống hoặc di chuyển, không giành sự kiện của nút và vùng cuộn.
    val watch = Modifier.pointerInput(Unit) {
        var last = 0L
        awaitPointerEventScope {
            while (true) {
                val time = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull()?.uptimeMillis
                    ?: continue
                // Vuốt sinh rất nhiều sự kiện; mỗi nửa giây đếm lại một lần là đủ.
                if (time - last > 500) {
                    last = time
                    touches.intValue++
                }
            }
        }
    }
    CompositionLocalProvider(LocalBeat provides beat) {
        Box(watch, propagateMinConstraints = true) { content() }
    }
}

private const val FRAME_MILLIS = 50L
private const val AWAKE_MILLIS = 20_000L

/**
 * Giá trị chạy lặp từ 0 đến 1 trong [millis]; đứng ở 0 khi không chuyển động.
 * Chỉ đọc giá trị trong lúc vẽ để không phải dựng lại giao diện mỗi khung hình.
 */
@Composable
fun loop(millis: Int, enabled: Boolean = true): State<Float> {
    val beat = LocalBeat.current
    return remember(beat, millis, enabled) {
        derivedStateOf { if (enabled) (beat.longValue % millis) / millis.toFloat() else 0f }
    }
}

internal fun wave(t: Float, times: Int = 1) = sin(t * times * 2 * PI).toFloat()

/**
 * Một chú chim trong khung vuông. [mirrored] quay mặt sang trái. [phase] làm các chim chuyển động
 * lệch nhịp nhau.
 */
@Composable
fun Bird(
    kind: BirdKind,
    modifier: Modifier = Modifier,
    pose: Pose = Pose.PERCH,
    mirrored: Boolean = false,
    animated: Boolean = true,
    phase: Int = 0,
    /** Chạm vào thì hót. Không bật cho chim nằm trong một nút. */
    sings: Boolean = false,
    /** Vẫn thức ở chế độ tối, dành cho chim đang phản ứng với việc học. */
    awake: Boolean = false,
) {
    // Trời tối thì chim đi ngủ; cú là loài thức đêm, đêm Giáng sinh thì cả đàn cùng thức.
    val scenery = LocalExtraColors.current.scenery
    val asleep = scenery.night && !scenery.festive && kind != BirdKind.OWL && !awake
    val shown = if (asleep) Pose.SLEEP else pose
    val time = loop(3600 + phase * 370, animated)
    Canvas((if (sings) modifier.singsOnTap(kind) else modifier).graphicsLayer()) {
        val t = time.value
        val unit = size.minDimension / 62f
        val bob = when (shown) {
            Pose.SLEEP -> wave(t) * 0.6f
            Pose.HAPPY -> -kotlin.math.abs(wave(t, 3)) * 3f
            Pose.FLY -> wave(t, 4) * 2f
            else -> wave(t, 2) * 0.9f
        }
        // Chớp mắt một lần mỗi vòng.
        val blink = t > 0.9f && t < 0.94f
        scale(if (mirrored) -unit else unit, unit, pivot = Offset.Zero) {
            // Toạ độ vẽ theo lưới của logo: chim nằm trong ô 23..85 × 20..82.
            translate(if (mirrored) -85f else -23f, -20f + bob) {
                rotate(if (shown == Pose.TILT) -16f else 0f, pivot = Offset(52f, 66f)) {
                    val closed = shown == Pose.SLEEP || blink
                    when (kind) {
                        BirdKind.OWL -> owl(shown, closed, t)
                        BirdKind.PANDA -> panda(shown, closed, t)
                        else -> songbird(kind, shown, closed, t)
                    }
                    if (scenery.festive) {
                        scarf(kind)
                        santaHat(kind)
                    }
                }
                if (shown == Pose.SLEEP) snore(t, mirrored)
            }
        }
    }
}

private fun shape(data: String): Path = PathParser().parsePathString(data).toPath()

private val TAIL = "M33,57L24,45Q32,44 40,49z"
private val TUFT = "M49,36Q48,26 59,24Q55,29 59,36z"
private val BEAK = "M71,50L85,56L72,63z"
private val SMALL_BEAK = "M72,50L84,54L73,59z"
private val WING = "M35,58C40,51 53,52 57,61C55,73 40,73 35,58z"
private val RAISED_WING = "M46,62C40,58 32,50 33,41C43,43 53,50 55,59z"
private val BODY_CENTER = Offset(52f, 57f)
private const val BODY_RADIUS = 23f

private data class Plumage(val body: Color, val tail: Color, val wing: Color, val beak: Color)

private fun BirdKind.plumage() = when (this) {
    BirdKind.KOTORI -> Plumage(Color.White, Color.White, Color(0xFF17B3A3), Color(0xFFFFB020))
    BirdKind.MEJIRO -> Plumage(Color(0xFF9DBB37), Color(0xFF6B8A24), Color(0xFF6F8F26), Color(0xFF4A3B2C))
    BirdKind.ROBIN -> Plumage(Color(0xFF8B6B4F), Color(0xFF6A5039), Color(0xFF6D533C), Color(0xFF3B2D21))
    BirdKind.OWL -> Plumage(Color(0xFF8D6B47), Color(0xFF6B4E31), Color(0xFF6B4E31), Color(0xFFE39A2D))
    // Hải âu: thân trắng, cánh xám, mỏ vàng.
    BirdKind.GULL -> Plumage(Color(0xFFF7F9FA), Color(0xFF5F6B75), Color(0xFF9AA7B3), Color(0xFFF2B705))
    BirdKind.PANDA -> Plumage(Color.White, Color.White, Color(0xFF22252B), Color(0xFF22252B))
}

private fun DrawScope.songbird(kind: BirdKind, pose: Pose, eyesClosed: Boolean, t: Float) {
    val colors = kind.plumage()
    val flap = if (pose == Pose.FLY) wave(t, 12) * 28f else 0f
    // Cánh phía sau, chỉ thấy khi bay.
    if (pose == Pose.FLY) {
        rotate(-flap * 0.8f + 14f, pivot = Offset(52f, 56f)) {
            drawPath(shape(RAISED_WING), colors.wing.copy(alpha = 0.7f))
        }
    }
    drawPath(shape(TAIL), colors.tail)
    if (kind == BirdKind.KOTORI) drawPath(shape(TUFT), colors.body)
    drawCircle(colors.body, BODY_RADIUS, BODY_CENTER)

    val body = Path().apply { addOval(androidx.compose.ui.geometry.Rect(BODY_CENTER, BODY_RADIUS)) }
    clipPath(body) {
        when (kind) {
            // Họng vàng, bụng trắng ngà.
            BirdKind.MEJIRO -> {
                drawCircle(Color(0xFFF4D63F), 13f, Offset(70f, 66f))
                drawCircle(Color(0xFFF3F1DA), 17f, Offset(60f, 82f))
            }
            // Ngực cam đỏ đặc trưng, bụng màu kem.
            BirdKind.ROBIN -> {
                drawCircle(Color(0xFFE8692C), 19f, Offset(70f, 62f))
                drawCircle(Color(0xFFEFE3D2), 14f, Offset(59f, 83f))
            }
            // Đầu cánh đen ở mép sau thân.
            BirdKind.GULL -> drawCircle(Color(0xFF37414A), 7f, Offset(31f, 66f))
            else -> Unit
        }
    }

    drawPath(shape(if (kind == BirdKind.KOTORI) BEAK else SMALL_BEAK), colors.beak)
    when (pose) {
        Pose.FLY -> rotate(flap, pivot = Offset(52f, 56f)) { drawPath(shape(RAISED_WING), colors.wing) }
        Pose.HAPPY -> rotate(wave(t, 9) * 12f, pivot = Offset(52f, 58f)) {
            drawPath(shape(RAISED_WING), colors.wing)
        }
        else -> drawPath(shape(WING), colors.wing)
    }
    if (kind == BirdKind.KOTORI || pose == Pose.HAPPY) {
        drawCircle(Color(0xFFFF8FB1), 4.5f, Offset(64f, 61.5f))
    }

    val eye = Offset(62f, 48.8f)
    if (kind == BirdKind.MEJIRO) drawCircle(Color.White, 6.4f, eye)
    eye(eye, 3.8f, pose, eyesClosed, Color(0xFF232A5C))
}

private fun DrawScope.owl(pose: Pose, eyesClosed: Boolean, t: Float) {
    val colors = BirdKind.OWL.plumage()
    drawPath(shape("M32,46L30,26L47,36z"), colors.tail)
    drawPath(shape("M72,46L76,26L59,36z"), colors.tail)
    drawCircle(colors.body, 25f, Offset(53f, 55f))
    val lift = if (pose == Pose.HAPPY) wave(t, 9) * 14f - 20f else 0f
    rotate(-lift, pivot = Offset(34f, 52f)) { drawOval(colors.wing, Offset(26f, 48f), Size(13f, 26f)) }
    rotate(lift, pivot = Offset(72f, 52f)) { drawOval(colors.wing, Offset(67f, 48f), Size(13f, 26f)) }
    drawOval(Color(0xFFEAD6B0), Offset(41f, 59f), Size(24f, 21f))
    listOf(Offset(48f, 65f), Offset(58f, 65f), Offset(53f, 71f)).forEach {
        drawCircle(colors.body, 1.8f, it)
    }
    listOf(Offset(43f, 48f), Offset(63f, 48f)).forEach { center ->
        drawCircle(Color(0xFFF3E4C6), 11f, center)
        if (!eyesClosed && pose != Pose.HAPPY) drawCircle(Color(0xFFFFC83D), 6.5f, center)
        eye(center, 3.5f, pose, eyesClosed, Color(0xFF2A1C10))
    }
    drawPath(shape("M49,55L57,55L53,63z"), colors.beak)
}

/** Mắt mở là chấm tròn; nhắm là nét cong xuống; vui là nét cong lên. */
private fun DrawScope.eye(center: Offset, radius: Float, pose: Pose, closed: Boolean, color: Color) {
    if (closed || pose == Pose.HAPPY) {
        val lift = if (pose == Pose.HAPPY) -radius else radius * 0.8f
        val path = Path().apply {
            moveTo(center.x - radius, center.y)
            quadraticTo(center.x, center.y + lift * 1.6f, center.x + radius, center.y)
        }
        drawPath(path, color, style = Stroke(2f, cap = StrokeCap.Round))
    } else {
        drawCircle(color, radius, center)
        drawCircle(Color.White, radius * 0.34f, center + Offset(radius * 0.34f, -radius * 0.34f))
    }
}

/** Khăn len quàng ngang dưới mỏ, một đầu buông; màu tương phản với bộ lông. */
private fun DrawScope.scarf(kind: BirdKind) {
    val owl = kind == BirdKind.OWL
    val wool = if (kind == BirdKind.ROBIN || owl) Color(0xFF2A7A5E) else Xmas.Berry
    val band = if (owl) "M31,64Q53,76 75,64" else "M32,66Q52,76 72,64"
    drawPath(shape(if (owl) "M38,68L34,81L43,79L45,70z" else "M39,69L34,82L43,80L47,72z"), wool)
    drawPath(shape(band), wool, style = Stroke(6f, cap = StrokeCap.Round))
    drawPath(shape(band), Xmas.Cream, alpha = 0.55f, style = Stroke(1.4f, cap = StrokeCap.Round))
}

/** Mũ ông già Noel đội lệch ra sau đầu; cú đội cao hơn, giữa hai chùm lông tai. */
private fun DrawScope.santaHat(kind: BirdKind) {
    val owl = kind == BirdKind.OWL
    translate(if (owl) -1.5f else 0f, if (owl) -3f else 0f) {
        // Đuôi mũ rủ ra sau gáy, vẽ trước để thân mũ đè lên.
        drawPath(shape("M52,24Q36,20 30,34Q39,29 46,33z"), Color(0xFFB92831))
        // Thân mũ tròn đầy, mép trước ôm xuống tận viền lông.
        drawPath(shape("M41,39Q42,24 54,22Q65,23 67,39Q54,33 41,39z"), Color(0xFFE23B44))
        drawPath(shape("M41,39Q54,32 67,39"), Color.White, style = Stroke(5.5f, cap = StrokeCap.Round))
        drawCircle(Color.White, 4f, Offset(30.5f, 34f))
    }
}

/** Hai chữ z bay lên khi chim ngủ. */
private fun DrawScope.snore(t: Float, mirrored: Boolean) {
    val color = Color(0xFF8FA8C8)
    listOf(Triple(72f, 36f, 6f), Triple(79f, 26f, 4.5f)).forEachIndexed { index, (x, y, s) ->
        val rise = wave(t + index * 0.25f) * 1.5f
        // Cả hình bị lật khi chim quay trái, nên vẽ ngược chữ z để nhìn vẫn là z.
        val left = if (mirrored) x + s else x
        val right = if (mirrored) x else x + s
        val path = Path().apply {
            moveTo(left, y + rise)
            lineTo(right, y + rise)
            lineTo(left, y + s + rise)
            lineTo(right, y + s + rise)
        }
        drawPath(path, color, style = Stroke(1.6f, cap = StrokeCap.Round))
    }
}

/** Gấu trúc ngồi kiểu hoạt hình: đầu to bầu bĩnh, mắt tròn long lanh, má hồng; tay giơ lên khi vui. */
private fun DrawScope.panda(pose: Pose, eyesClosed: Boolean, t: Float) {
    if (CHINA_PIXEL) return pandaPixel(eyesClosed || pose == Pose.HAPPY)
    val black = Color(0xFF2B2D33)
    val white = Color(0xFFFFFFFC)
    val lift = if (pose == Pose.HAPPY) wave(t, 9) * 10f - 14f else 0f
    // Chân, thân, tay.
    drawOval(black, Offset(33f, 73f), Size(17f, 11f))
    drawOval(black, Offset(56f, 73f), Size(17f, 11f))
    drawOval(white, Offset(37f, 55f), Size(32f, 28f))
    rotate(-lift, pivot = Offset(38f, 60f)) { drawOval(black, Offset(31f, 58f), Size(11f, 18f)) }
    rotate(lift, pivot = Offset(68f, 60f)) { drawOval(black, Offset(64f, 58f), Size(11f, 18f)) }
    // Tai tròn, đầu rộng và thấp.
    drawCircle(black, 7.5f, Offset(36f, 30f))
    drawCircle(black, 7.5f, Offset(70f, 30f))
    drawOval(white, Offset(30f, 28f), Size(46f, 36f))
    // Quầng mắt tròn, hơi nghiêng.
    rotate(-18f, pivot = Offset(43f, 46f)) { drawOval(black, Offset(37f, 39f), Size(12f, 14f)) }
    rotate(18f, pivot = Offset(63f, 46f)) { drawOval(black, Offset(57f, 39f), Size(12f, 14f)) }
    listOf(Offset(43f, 46f), Offset(63f, 46f)).forEach { c ->
        if (eyesClosed || pose == Pose.HAPPY) {
            eye(c, 3.2f, pose, eyesClosed, Color.White)
        } else {
            drawCircle(Color.White, 3.6f, c)
            drawCircle(black, 2.5f, c + Offset(0.3f, 0.3f))
            drawCircle(Color.White, 0.9f, c + Offset(-0.4f, -0.6f))
        }
    }
    // Má hồng, mũi nhỏ, miệng cười nhẹ.
    drawCircle(Color(0xFFFF9FB5), 3.4f, Offset(35f, 58f), alpha = 0.55f)
    drawCircle(Color(0xFFFF9FB5), 3.4f, Offset(71f, 58f), alpha = 0.55f)
    drawOval(black, Offset(50.5f, 53f), Size(5f, 3.4f))
    drawPath(
        Path().apply { moveTo(53f, 56.4f); lineTo(53f, 57.6f); moveTo(49.8f, 57.4f); quadraticTo(53f, 60.6f, 56.2f, 57.4f) },
        black, style = Stroke(1f, cap = StrokeCap.Round),
    )
}
