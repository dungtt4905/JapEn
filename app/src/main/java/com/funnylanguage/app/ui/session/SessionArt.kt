package com.funnylanguage.app.ui.session

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.domain.Cue
import com.funnylanguage.app.ui.BIRD_BOTTOM
import com.funnylanguage.app.ui.Bird
import com.funnylanguage.app.ui.BirdKind
import com.funnylanguage.app.ui.FestiveBurst
import com.funnylanguage.app.ui.LocalChirp
import com.funnylanguage.app.ui.LocalExtraColors
import com.funnylanguage.app.ui.LocalScene
import com.funnylanguage.app.ui.Pose
import com.funnylanguage.app.ui.burst
import com.funnylanguage.app.ui.leaf
import com.funnylanguage.app.ui.motionEnabled
import com.funnylanguage.app.ui.voice
import kotlin.math.cos
import kotlin.math.sin

/** Chim phản ứng với câu trả lời: đúng thì nhảy vui và lá bung ra, sai thì nghiêng đầu. */
@Composable
fun AnswerBird(correct: Boolean, modifier: Modifier = Modifier) {
    val scenery = LocalExtraColors.current.scenery
    val motion = motionEnabled()
    val spread = remember { Animatable(0f) }
    val chirp = LocalChirp.current
    val voice = LocalScene.current.mascot.voice
    LaunchedEffect(Unit) {
        chirp(if (correct) Cue.CORRECT else Cue.WRONG, voice)
        if (correct && motion) spread.animateTo(1f, tween(900, easing = LinearOutSlowInEasing))
    }
    Box(modifier.size(52.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val t = spread.value
            if (t > 0f && t < 1f) {
                if (scenery.festive) burst(t) else repeat(7) { index ->
                    val angle = index * 6.283f / 7
                    val at = center + Offset(cos(angle), sin(angle)) * (size.width * (0.3f + 0.8f * t))
                    rotate(angle * 57f + t * 180f, pivot = at) {
                        leaf(scenery.leaf, at, 10.dp.toPx(), 5.dp.toPx(), 1f - t)
                    }
                }
            }
        }
        Bird(
            LocalScene.current.mascot,
            Modifier.size(48.dp),
            pose = if (correct) Pose.HAPPY else Pose.TILT,
            awake = true,
        )
    }
}

/** Đàn chim trên cành ở màn tổng kết: làm đúng càng nhiều, đàn càng đông (1 đến 4 con). */
@Composable
fun Flock(correct: Int, wrong: Int, modifier: Modifier = Modifier) {
    val total = correct + wrong
    val count = if (total == 0) 4 else 1 + (3 * correct + total / 2) / total
    val mascot = LocalScene.current.mascot
    val birds = listOf(mascot, BirdKind.KOTORI, mascot, BirdKind.OWL).take(count)
    val scenery = LocalExtraColors.current.scenery
    val chirp = LocalChirp.current
    LaunchedEffect(Unit) { chirp(Cue.DONE, mascot.voice) }
    BoxWithConstraints(modifier.fillMaxWidth().height(76.dp)) {
        Canvas(Modifier.matchParentSize()) {
            val y = 64.dp.toPx()
            drawLine(
                scenery.branch,
                Offset(8.dp.toPx(), y + 3.dp.toPx()),
                Offset(size.width - 8.dp.toPx(), y - 1.dp.toPx()),
                7.dp.toPx(),
                StrokeCap.Round,
            )
            leaf(scenery.leaf, Offset(20.dp.toPx(), y), -14.dp.toPx(), 12.dp.toPx())
            leaf(scenery.leaf, Offset(size.width - 22.dp.toPx(), y), 16.dp.toPx(), -14.dp.toPx())
            leaf(scenery.leaf, Offset(size.width - 40.dp.toPx(), y), 4.dp.toPx(), 14.dp.toPx())
        }
        val size = 56.dp
        val gap = size + 6.dp
        val start = (maxWidth - gap * birds.size + 6.dp) / 2
        birds.forEachIndexed { index, kind ->
            Bird(
                kind,
                Modifier.offset(x = start + gap * index, y = 65.dp - size * BIRD_BOTTOM).size(size),
                pose = Pose.HAPPY,
                mirrored = index >= (birds.size + 1) / 2,
                phase = index,
                sings = true,
                awake = true,
            )
        }
        // Giáng sinh: pháo mừng khi xong phiên.
        FestiveBurst(Modifier.matchParentSize())
    }
}
