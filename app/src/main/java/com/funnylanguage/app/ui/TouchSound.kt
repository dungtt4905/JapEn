package com.funnylanguage.app.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Gọi [onTap] khi người dùng chạm (không phải vuốt) vào bất cứ đâu bên trong. Chỉ quan sát,
 * không giành sự kiện, nên nút và vùng cuộn vẫn hoạt động như cũ.
 */
fun Modifier.onAnyTap(onTap: () -> Unit): Modifier = pointerInput(onTap) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var moved = false
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val finger = event.changes.firstOrNull { it.id == down.id }
            if (finger != null && (finger.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                moved = true
            }
        } while (event.changes.any { it.pressed })
        if (!moved) onTap()
    }
}
