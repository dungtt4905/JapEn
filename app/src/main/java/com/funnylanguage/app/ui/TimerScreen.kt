package com.funnylanguage.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.study.RunningTimer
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

    fun act(block: suspend () -> Unit) {
        scope.launch {
            block()
            changes.intValue++
        }
    }

    Scaffold { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BackButton(onClick = onBack)
            val timer = running
            if (timer == null) {
                if (loaded) {
                    Text(
                        if (completed) "✓ Hết giờ — đã ghi nhận buổi học" else "Không còn đồng hồ nào đang chạy.",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Button(onBack, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Xong") }
                }
                return@Column
            }
            Text(timer.skill.label, style = MaterialTheme.typography.headlineMedium)
            // Làm tròn lên để đồng hồ chỉ về 00:00 khi thật sự hết giờ.
            val seconds = (timer.countdown.remaining(now) + 999) / 1000
            Text("%02d:%02d".format(seconds / 60, seconds % 60), fontSize = 72.sp)
            if (timer.countdown.paused) Text("Đang tạm dừng")
            Button(
                { act { if (timer.countdown.paused) container.skills.resumeTimer() else container.skills.pauseTimer() } },
                Modifier.fillMaxWidth().heightIn(min = 52.dp),
            ) { Text(if (timer.countdown.paused) "Tiếp tục" else "Tạm dừng") }
            OutlinedButton({ confirmCancel = true }, Modifier.fillMaxWidth()) { Text("Hủy buổi học") }
            Text(
                "Có thể tắt màn hình hoặc chuyển app. Hết giờ máy sẽ rung và báo.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }

    if (confirmCancel) {
        AlertDialog(
            onDismissRequest = { confirmCancel = false },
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
