package com.funnylanguage.app.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.study.RunningTimer
import com.funnylanguage.app.domain.Area
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Màn hình chỉ hiển thị; thời gian được tính từ thời điểm kết thúc đã lưu. */
@Composable
fun TimerScreen(container: AppContainer, onBack: () -> Unit) {
    var running by remember { mutableStateOf<RunningTimer?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val changes = remember { mutableIntStateOf(0) }
    var confirmCancel by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(changes.intValue) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                container.skills.finishIfDue()
                running = container.skills.runningTimer()
                completed = running == null && container.skills.day().done
                now = System.currentTimeMillis()
                loaded = true
                delay(250)
            }
        }
    }

    // Đồng hồ vừa chạy thì gỡ ngay lời nhắc cuối ngày đang hiện.
    val counting = running?.countdown?.paused == false
    LaunchedEffect(counting) {
        if (counting) container.nightNag.dismiss()
    }

    fun act(block: suspend () -> Unit) {
        scope.launch {
            block()
            changes.intValue++
        }
    }

    val accent = Area.JA.accent

    AppScreen(title = running?.skill?.label ?: "Đồng hồ", onBack = onBack, scene = Area.JA.scene) {
        val center = Modifier.align(Alignment.CenterHorizontally)
        val timer = running
        if (timer == null) {
            if (loaded) {
                if (completed) {
                    BirdBadge(center.padding(vertical = 12.dp), size = 140.dp)
                    DoneBanner("Hết giờ — đã ghi nhận buổi học")
                } else {
                    Text("Không còn đồng hồ nào đang chạy.", style = MaterialTheme.typography.titleMedium)
                }
                BigButton("Xong", onBack)
            }
            return@AppScreen
        }
        val remaining = timer.countdown.remaining(now)
        // Làm tròn lên để đồng hồ chỉ về 00:00 khi thật sự hết giờ.
        val seconds = (remaining + 999) / 1000
        BirdNest(
            center.padding(top = 12.dp, bottom = 20.dp),
            // Tạm dừng thì chim cũng ngủ.
            pose = if (timer.countdown.paused) Pose.SLEEP else Pose.PERCH,
        ) {
            CircularProgressIndicator(
                progress = { remaining.toFloat() / timer.countdown.durationMillis },
                modifier = Modifier.size(244.dp),
                color = accent.strong,
                trackColor = accent.soft,
                strokeWidth = 12.dp,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
            )
            androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("%02d:%02d".format(seconds / 60, seconds % 60), fontSize = 64.sp)
                Text(
                    if (timer.countdown.paused) "Đang tạm dừng" else "còn lại",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        BigButton(
            if (timer.countdown.paused) "Tiếp tục" else "Tạm dừng",
            { act { if (timer.countdown.paused) container.skills.resumeTimer() else container.skills.pauseTimer() } },
            icon = if (timer.countdown.paused) AppIcons.Play else AppIcons.Pause,
            accent = accent,
        )
        OutlinedButton(
            { confirmCancel = true },
            Modifier.fillMaxWidth().heightIn(min = 52.dp),
            shape = MaterialTheme.shapes.medium,
        ) { Text("Hủy buổi học") }
        Text(
            "Có thể tắt màn hình hoặc chuyển app. Hết giờ máy sẽ rung và báo.",
            center,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }

    if (confirmCancel) {
        AlertDialog(
            onDismissRequest = { confirmCancel = false },
            icon = { Bird(BirdKind.MEJIRO, Modifier.size(56.dp), pose = Pose.TILT) },
            title = { Text("Hủy buổi học?") },
            text = { Text("Buổi hủy giữa chừng không được tính.") },
            confirmButton = {
                TextButton({
                    confirmCancel = false
                    scope.launch {
                        container.skills.cancelTimer()
                        onBack()
                    }
                }) { Text("Hủy buổi học") }
            },
            dismissButton = { TextButton({ confirmCancel = false }) { Text("Học tiếp") } },
        )
    }
}
