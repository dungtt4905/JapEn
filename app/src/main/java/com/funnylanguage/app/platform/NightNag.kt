package com.funnylanguage.app.platform

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.R
import com.funnylanguage.app.domain.Habit
import com.funnylanguage.app.domain.JlptLevel
import com.funnylanguage.app.domain.NightNagRules
import com.funnylanguage.app.ui.title
import java.time.Clock
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.first

/**
 * Dùng báo thức thay vì WorkManager vì cần đúng nhịp 5 phút khi máy đang ngủ.
 * Chỉ có một báo thức: mỗi lần chạy đặt lần kế tiếp.
 */
class NightNag(private val context: Context, private val clock: Clock) {
    private val alarms get() = context.getSystemService(AlarmManager::class.java)
    private val notifications get() = context.getSystemService(NotificationManager::class.java)

    private fun intent(): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, NightNagReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Đặt lần kiểm tra kế tiếp, hoặc hủy và gỡ thông báo khi đã tắt. */
    fun apply(enabled: Boolean, startMinute: Int) {
        if (!enabled) {
            alarms.cancel(intent())
            dismiss()
            return
        }
        val start = NightNagRules.startTime(startMinute)
        val next = NightNagRules.next(ZonedDateTime.now(clock), start)
        val at = next.toInstant().toEpochMilli()
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
        when {
            // Không có quyền báo thức chính xác: vẫn đặt báo thức thường, có thể trễ.
            !exact -> alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent())
            // Chờ đến giờ bắt đầu: không hiện biểu tượng báo thức suốt cả ngày.
            next.toLocalTime() == start ->
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent())
            // Trong khung nhắc: máy ngủ sâu giãn các báo thức khác ra quá 5 phút, setAlarmClock thì không.
            else -> alarms.setAlarmClock(AlarmManager.AlarmClockInfo(at, openApp(context)), intent())
        }
    }

    fun show(pending: List<Habit>, level: JlptLevel) {
        if (!notifications.areNotificationsEnabled()) return
        notifications.createNotificationChannel(
            NotificationChannel(CHANNEL, "Nhắc cuối ngày", NotificationManager.IMPORTANCE_HIGH)
        )
        val text = "Chíp chíp! Còn chưa xong: ${pending.joinToString { it.title(level) }}."
        // Cùng một mã nên thông báo mới thay thông báo cũ nhưng vẫn kêu lại.
        notifications.notify(
            NOTIFICATION_ID,
            android.app.Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("Kotori chưa chịu ngủ!")
                .setContentText(text)
                .setStyle(android.app.Notification.BigTextStyle().bigText(text))
                .setCategory(android.app.Notification.CATEGORY_REMINDER)
                .setContentIntent(openApp(context))
                .setAutoCancel(true)
                .build(),
        )
    }

    fun dismiss() = notifications.cancel(NOTIFICATION_ID)

    private companion object {
        const val CHANNEL = "night_nag"
        const val NOTIFICATION_ID = 20
    }
}

/** Một lần kiểm tra: đặt lần kế tiếp trước để lỗi phía sau không làm đứt chuỗi, rồi nhắc nếu cần. */
suspend fun AppContainer.runNightNag(now: ZonedDateTime) {
    val chosen = settings.settings.first()
    nightNag.apply(chosen.nightNag, chosen.nightNagStart)
    if (!chosen.nightNag) return

    skills.finishIfDue()
    // Đồng hồ đang tạm dừng thì không tính là đang học.
    val counting = skills.runningTimer()?.countdown?.paused == false
    val overview = habits.overview()
    val pending = NightNagRules.pending(
        now, overview.doneToday, presence.studying || counting,
        NightNagRules.startTime(chosen.nightNagStart), overview.habits,
    )
    if (pending.isEmpty()) nightNag.dismiss() else nightNag.show(pending, chosen.studyLevel)
}

class NightNagReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runShort(context) { container.runNightNag(ZonedDateTime.now(container.clock)) }
    }
}
