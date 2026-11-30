package com.funnylanguage.app.platform

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.work.ExistingWorkPolicy
import com.funnylanguage.app.FunnyLanguageApp
import com.funnylanguage.app.MainActivity
import com.funnylanguage.app.R
import com.funnylanguage.app.data.study.TimerAlarm
import com.funnylanguage.app.data.study.TimerNotifier
import com.funnylanguage.app.domain.N2Skill
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
    context,
    0,
    Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
)

/** Dùng setAlarmClock vì được hệ thống ưu tiên nhất, kể cả khi máy đang ngủ sâu. */
class AndroidTimerAlarm(private val context: Context) : TimerAlarm {
    private val manager = context.getSystemService(AlarmManager::class.java)

    private fun intent(): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, TimerReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    override fun schedule(atMillis: Long) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !manager.canScheduleExactAlarms()) {
            // Không có quyền báo thức chính xác: vẫn đặt báo thức thường, có thể trễ.
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, intent())
        } else {
            manager.setAlarmClock(AlarmManager.AlarmClockInfo(atMillis, openApp(context)), intent())
        }
    }

    override fun cancel() = manager.cancel(intent())
}

class AndroidTimerNotifier(private val context: Context) : TimerNotifier {
    private val manager = context.getSystemService(NotificationManager::class.java)

    override fun notifyFinished(skill: N2Skill, minutes: Int) {
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Hết giờ học", NotificationManager.IMPORTANCE_HIGH).apply {
                enableVibration(true)
                vibrationPattern = PATTERN
            }
        )
        val allowed = manager.areNotificationsEnabled() &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED)
        if (allowed) {
            val name = if (skill == N2Skill.READING) "đọc hiểu" else "nghe hiểu"
            val notification = android.app.Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("Chíp! Hết giờ")
                .setContentText("Đã học xong $minutes phút $name.")
                .setCategory(android.app.Notification.CATEGORY_ALARM)
                .setContentIntent(openApp(context))
                .setAutoCancel(true)
                .build()
            manager.notify(NOTIFICATION_ID, notification)
        }
        // Rung trực tiếp để vẫn rung khi thông báo bị tắt.
        @Suppress("DEPRECATION")
        val vibrator = context.getSystemService(Vibrator::class.java)
        if (!allowed) vibrator.vibrate(VibrationEffect.createWaveform(PATTERN, -1))
    }

    private companion object {
        const val CHANNEL = "timer_done"
        const val NOTIFICATION_ID = 1
        val PATTERN = longArrayOf(0, 500, 250, 500, 250, 500)
    }
}

internal fun BroadcastReceiver.runShort(context: Context, block: suspend FunnyLanguageApp.() -> Unit) {
    val app = context.applicationContext as FunnyLanguageApp
    val result = goAsync()
    app.scope.launch {
        try {
            app.block()
        } finally {
            result.finish()
        }
    }
}

class TimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runShort(context) { container.skills.finishIfDue() }
    }
}

/** Sau khởi động máy, cập nhật app, hoặc đổi giờ/múi giờ: đặt lại báo thức và giờ nhắc. */
class RestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val timeChanged = intent.action == Intent.ACTION_TIMEZONE_CHANGED || intent.action == Intent.ACTION_TIME_CHANGED
        val restarted =
            intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        if (!timeChanged && !restarted) return
        runShort(context) {
            container.skills.restoreAlarm()
            val chosen = container.settings.settings.first()
            container.nightNag.apply(chosen.nightNag, chosen.nightNagStart)
            if (timeChanged) {
                container.reminders.applyAll(
                    container.settings.settings.first().allReminders(),
                    ExistingWorkPolicy.REPLACE,
                )
            }
        }
    }
}
