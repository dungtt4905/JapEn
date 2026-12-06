package com.funnylanguage.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.domain.Cue
import com.funnylanguage.app.domain.Voice
import kotlinx.coroutines.launch

/** Phát tiếng chim; mặc định im lặng (xem trước giao diện, test). */
val LocalChirp = staticCompositionLocalOf<(Cue, Voice) -> Unit> { { _, _ -> } }

val BirdKind.voice: Voice
    get() = when (this) {
        BirdKind.KOTORI -> Voice.KOTORI
        BirdKind.MEJIRO -> Voice.MEJIRO
        BirdKind.ROBIN -> Voice.ROBIN
        BirdKind.OWL -> Voice.OWL
        BirdKind.GULL -> Voice.ROBIN
        BirdKind.PANDA -> Voice.ROBIN
    }

/** Chạm vào chim thì nó nhảy lên và hót. */
@Composable
fun Modifier.singsOnTap(kind: BirdKind): Modifier {
    val chirp = LocalChirp.current
    val scope = rememberCoroutineScope()
    val hop = remember { Animatable(0f) }
    return graphicsLayer { translationY = -hop.value * 10.dp.toPx() }
        .clickable(interactionSource = null, indication = null, onClickLabel = "Nghe chim hót") {
            chirp(Cue.TAP, kind.voice)
            scope.launch {
                hop.snapTo(1f)
                hop.animateTo(0f, spring(dampingRatio = Spring.DampingRatioHighBouncy))
            }
        }
}
