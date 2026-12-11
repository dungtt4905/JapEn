package com.funnylanguage.app.ui

import android.Manifest
import android.app.NotificationManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.work.ExistingWorkPolicy
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.backup.BackupData
import com.funnylanguage.app.data.backup.BackupException
import com.funnylanguage.app.data.backup.ReportExport
import com.funnylanguage.app.data.settings.Settings
import com.funnylanguage.app.domain.HabitRules
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.Cue
import com.funnylanguage.app.domain.Habit
import com.funnylanguage.app.domain.HskLevel
import com.funnylanguage.app.domain.JlptLevel
import com.funnylanguage.app.domain.NightNagRules
import com.funnylanguage.app.domain.Reminder
import com.funnylanguage.app.domain.TimerMinutes
import com.funnylanguage.app.domain.Voice
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val clockTime = DateTimeFormatter.ofPattern("HH:mm")
private val stamp = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

@Composable
fun SettingsScreen(container: AppContainer, onBack: () -> Unit, onSources: () -> Unit) {
    val settings by container.settings.settings.collectAsState(Settings())
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var picking by remember { mutableStateOf<Habit?>(null) }
    var pickingNag by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<BackupData?>(null) }
    var notificationsAllowed by remember { mutableStateOf(true) }

    fun checkNotifications() {
        notificationsAllowed =
            context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
    }
    LifecycleResumeEffect(Unit) {
        checkNotifications()
        onPauseOrDispose { }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        checkNotifications()
    }

    fun saveReminder(habit: Habit, reminder: Reminder) {
        scope.launch {
            container.settings.setReminder(habit, reminder)
            container.reminders.apply(habit, reminder, ExistingWorkPolicy.REPLACE)
        }
    }

    /** Chạy một thao tác đọc/ghi file và báo kết quả. */
    fun fileAction(success: String, block: suspend () -> Unit) {
        scope.launch {
            message = try {
                block()
                success
            } catch (e: BackupException) {
                e.message
            } catch (e: IOException) {
                "Không đọc hoặc ghi được file: ${e.message}"
            } catch (e: SecurityException) {
                "Không có quyền truy cập file này."
            }
        }
    }

    suspend fun write(uri: Uri, text: String) = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw IOException("không mở được file")
        stream.bufferedWriter().use { it.write(text) }
    }

    val exportBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) fileAction("Đã xuất file sao lưu.") { write(uri, container.backup.export()) }
    }
    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    val stream = context.contentResolver.openInputStream(uri)
                        ?: throw IOException("không mở được file")
                    stream.bufferedReader().use { it.readText() }
                }
                pendingImport = container.backup.parse(text)
            } catch (e: BackupException) {
                message = e.message
            } catch (e: IOException) {
                message = "Không đọc được file: ${e.message}"
            } catch (e: SecurityException) {
                message = "Không có quyền truy cập file này."
            }
        }
    }
    val exportReports = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            fileAction("Đã xuất danh sách mục báo lỗi.") {
                val items = Area.builtIn.flatMap { container.study.overview(it).reported } +
                    container.custom.reported()
                write(uri, ReportExport.csv(items, ZoneId.systemDefault()))
            }
        }
    }

    AppScreen(title = "Cài đặt", onBack = onBack, scene = Scene.GROVE) {
        val chosen = settings.chosenAreas
        SectionCard("Chủ đề đang học") {
            Text(
                "Chủ đề đã bớt và phần đã tắt biến khỏi màn chính, thói quen và lời nhắc. Tiến độ vẫn được giữ, " +
                    "bật lại là học tiếp.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Area.builtIn.forEach { area ->
            val on = area in chosen
            // Luôn giữ ít nhất một chủ đề.
            AreaToggleCard(
                area, on, enabled = !on || chosen.size > 1,
                extra = {
                    when (area) {
                        Area.JA -> {
                            Text("Cấp độ tiếng Nhật", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                JlptLevel.japanese.forEach { level ->
                                    FilterChip(
                                        selected = settings.jaLevel == level,
                                        onClick = { scope.launch { container.settings.setJaLevel(level) } },
                                        label = { Text(level.name) },
                                    )
                                }
                            }
                            Text(
                                "Từ mới và mẫu ngữ pháp mới lấy theo cấp đã chọn. Mục đã học ở cấp khác vẫn ôn theo lịch.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Area.ZH -> {
                            Text("Cấp độ tiếng Trung", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                HskLevel.entries.forEach { level ->
                                    FilterChip(
                                        selected = settings.studyHskLevel == level,
                                        onClick = { scope.launch { container.settings.setZhLevel(level) } },
                                        label = { Text(level.label) },
                                    )
                                }
                            }
                            Text(
                                "Từ mới, bài đọc theo lịch và câu luyện lấy theo cấp đã chọn. Mục đã học ở cấp khác vẫn ôn theo lịch.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        else -> {}
                    }
                    StudyPartChips(area, settings.parts) { part, value ->
                        scope.launch { container.settings.setPart(area, part, value) }
                    }
                },
            ) { add ->
                scope.launch { container.settings.setAreas(if (add) chosen.toSet() + area else chosen.toSet() - area) }
            }
        }

        SectionCard("Nhắc học") {
            HabitRules.forAreas(chosen.toSet(), settings.parts).forEach { habit ->
                val reminder = settings.reminder(habit)
                val name = habit.label
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, Modifier.weight(1f))
                    TimeChip(reminder.time.format(clockTime)) { picking = habit }
                    Switch(
                        reminder.enabled,
                        { enabled ->
                            saveReminder(habit, reminder.copy(enabled = enabled))
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        Modifier.semantics { contentDescription = "Nhắc $name" },
                    )
                }
            }
            Text(
                "Đã học xong thì không nhắc. Máy tiết kiệm pin có thể làm lời nhắc đến trễ.",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        SectionCard("Nhắc cuối ngày") {
            val start = NightNagRules.startTime(settings.nightNagStart).format(clockTime)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Nhắc liên tục", Modifier.weight(1f))
                Switch(
                    settings.nightNag,
                    { enabled ->
                        scope.launch {
                            container.settings.setNightNag(enabled)
                            container.nightNag.apply(enabled, settings.nightNagStart)
                        }
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    Modifier.semantics { contentDescription = "Nhắc liên tục" },
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Bắt đầu nhắc lúc", Modifier.weight(1f))
                TimeChip(start, "Bắt đầu nhắc lúc $start") { pickingNag = true }
            }
            Text(
                "Từ $start, còn mục chưa xong thì cứ 5 phút nhắc một lần đến hết ngày. " +
                    "Đang học hoặc đồng hồ đọc/nghe đang chạy thì không nhắc.",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        if (!notificationsAllowed) {
            Text(
                "Thông báo của app đang bị tắt. Bật lại trong Cài đặt của Android để nhận lời nhắc.",
                color = MaterialTheme.colorScheme.error,
            )
        }

        SectionCard("Âm thanh") {
            val chirp = LocalChirp.current
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Tiếng chim khi tương tác", Modifier.weight(1f))
                Switch(
                    settings.birdSounds,
                    { enabled -> scope.launch { container.settings.setBirdSounds(enabled) } },
                    Modifier.semantics { contentDescription = "Tiếng chim khi tương tác" },
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Tiếng lá khi chạm màn hình", Modifier.weight(1f))
                Switch(
                    settings.touchSounds,
                    { enabled -> scope.launch { container.settings.setTouchSounds(enabled) } },
                    Modifier.semantics { contentDescription = "Tiếng lá khi chạm màn hình" },
                )
            }
            OutlinedButton(
                { chirp(Cue.DONE, Voice.KOTORI) },
                Modifier.fillMaxWidth(),
                enabled = settings.birdSounds,
            ) { Text("Nghe thử") }
            Text(
                "Chạm vào chim để nghe giọng từng loài. Âm lượng theo âm lượng phương tiện; " +
                    "máy để im lặng hoặc rung thì không kêu.",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        MusicCard(container.music)

        SectionCard("Hiển thị") {
            FuriganaToggle(settings.showFurigana, "Furigana / Pinyin") { scope.launch { container.settings.setShowFurigana(it) } }
            Text("Giao diện (chạm banner ở màn chính cũng đổi được)")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Theo máy" to null, "Sáng" to false, "Tối" to true).forEach { (label, dark) ->
                    FilterChip(
                        selected = !settings.christmas && settings.darkMode == dark,
                        onClick = { scope.launch { container.settings.setDarkMode(dark) } },
                        label = { Text(label) },
                    )
                }
                FilterChip(
                    selected = settings.christmas,
                    onClick = { scope.launch { container.settings.setChristmas(true) } },
                    label = { Text("Giáng sinh") },
                )
            }
        }

        SectionCard("Thời lượng đọc và nghe") {
            fun save(minutes: TimerMinutes) {
                scope.launch { container.settings.setTimerMinutes(minutes) }
            }
            val timer = settings.timer
            Minutes("Bận", timer.busy) { save(timer.copy(busy = it)) }
            Minutes("Thường", timer.normal) { save(timer.copy(normal = it)) }
            Minutes("Rảnh", timer.free) { save(timer.copy(free = it)) }
        }

        SectionCard("Sao lưu") {
            Text("File chứa toàn bộ tiến độ, cài đặt và các chủ đề đã import. Hãy xuất trước khi xóa app hoặc đổi máy.")
            OutlinedButton(
                { exportBackup.launch("kotori-${LocalDate.now()}.json") },
                Modifier.fillMaxWidth(),
            ) { Text("Xuất file sao lưu") }
            OutlinedButton({ importBackup.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth()) {
                Text("Nhập file sao lưu")
            }
        }

        SectionCard("Dữ liệu") {
            OutlinedButton(
                { exportReports.launch("muc-bao-loi-${LocalDate.now()}.csv") },
                Modifier.fillMaxWidth(),
            ) { Text("Xuất danh sách mục báo lỗi") }
            OutlinedButton(onSources, Modifier.fillMaxWidth()) { Text("Nguồn dữ liệu và giấy phép") }
        }
    }

    picking?.let { habit ->
        TimeDialog(
            settings.reminder(habit),
            onDismiss = { picking = null },
            onPick = {
                saveReminder(habit, settings.reminder(habit).copy(minuteOfDay = it))
                picking = null
            },
        )
    }

    if (pickingNag) {
        TimeDialog(
            Reminder(settings.nightNag, settings.nightNagStart),
            onDismiss = { pickingNag = false },
            onPick = { picked ->
                val minute = picked.coerceAtMost(NightNagRules.LAST_START_MINUTE)
                scope.launch {
                    container.settings.setNightNagStart(minute)
                    // Gỡ lời nhắc đang hiện theo giờ cũ; đến giờ mới sẽ nhắc lại nếu còn việc.
                    container.nightNag.dismiss()
                    container.nightNag.apply(settings.nightNag, minute)
                }
                pickingNag = false
            },
        )
    }

    pendingImport?.let { data ->
        val exported = Instant.ofEpochMilli(data.exportedAt).atZone(ZoneId.systemDefault()).format(stamp)
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            icon = { Bird(BirdKind.OWL, Modifier.size(56.dp), pose = Pose.TILT) },
            title = { Text("Thay toàn bộ tiến độ?") },
            text = {
                Text(
                    "File xuất lúc $exported: ${data.progress.size} mục đã học, " +
                        "${data.activities.size} buổi đã hoàn thành.\n\n" +
                        "Tiến độ và cài đặt hiện tại sẽ bị thay bằng nội dung file. " +
                        if (data.hasCustomTopics) {
                            "Chủ đề của tôi cũng được thay bằng ${data.customTopics.size} chủ đề trong file."
                        } else {
                            "File cũ không chứa chủ đề tự import nên các chủ đề đang có được giữ nguyên."
                        }
                )
            },
            confirmButton = {
                TextButton({
                    pendingImport = null
                    fileAction("Đã khôi phục tiến độ.") {
                        container.backup.restore(data)
                        container.skills.resetAlarm()
                        val restored = container.settings.settings.first()
                        container.reminders.applyAll(restored.allReminders(), ExistingWorkPolicy.REPLACE)
                        container.nightNag.apply(restored.nightNag, restored.nightNagStart)
                    }
                }) { Text("Thay thế") }
            },
            dismissButton = { TextButton({ pendingImport = null }) { Text("Hủy") } },
        )
    }

    message?.let {
        AlertDialog(
            onDismissRequest = { message = null },
            icon = { Bird(BirdKind.OWL, Modifier.size(56.dp)) },
            text = { Text(it) },
            confirmButton = { TextButton({ message = null }) { Text("Đóng") } },
        )
    }
}

@Composable
private fun Minutes(label: String, value: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, Modifier.weight(1f))
        FilledTonalIconButton({ onChange(value - STEP) }, enabled = value > STEP) {
            Text("−", style = MaterialTheme.typography.titleLarge)
        }
        Text("$value phút", style = MaterialTheme.typography.titleSmall)
        FilledTonalIconButton({ onChange(value + STEP) }, enabled = value + STEP <= 180) {
            Text("+", style = MaterialTheme.typography.titleLarge)
        }
    }
}

private const val STEP = 5

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(reminder: Reminder, onDismiss: () -> Unit, onPick: (minuteOfDay: Int) -> Unit) {
    val state = rememberTimePickerState(reminder.minuteOfDay / 60, reminder.minuteOfDay % 60, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Giờ nhắc") },
        text = { TimePicker(state) },
        confirmButton = { TextButton({ onPick(state.hour * 60 + state.minute) }) { Text("Lưu") } },
        dismissButton = { TextButton(onDismiss) { Text("Hủy") } },
    )
}

/** Giờ nhắc dạng nút có viền và biểu tượng đồng hồ, để thấy ngay là bấm vào đổi được. */
@Composable
private fun TimeChip(time: String, description: String? = null, onClick: () -> Unit) {
    OutlinedButton(
        onClick,
        Modifier.padding(end = 8.dp).let { m ->
            if (description == null) m else m.semantics { contentDescription = description }
        },
        shape = MaterialTheme.shapes.small,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Icon(AppIcons.Clock, null, Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(time, style = MaterialTheme.typography.titleSmall)
    }
}
