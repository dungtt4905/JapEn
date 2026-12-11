package com.funnylanguage.app.platform

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.funnylanguage.app.FunnyLanguageApp
import com.funnylanguage.app.MainActivity
import com.funnylanguage.app.R
import com.funnylanguage.app.domain.Habit
import com.funnylanguage.app.domain.JlptLevel
import com.funnylanguage.app.domain.Reminder
import com.funnylanguage.app.domain.ReminderRules
import java.time.Clock
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

/**
 * Mỗi thói quen có một chuỗi công việc một lần: chạy đến giờ thì nhắc rồi tự đặt lần sau.
 * WorkManager có thể trễ khi máy tiết kiệm pin.
 */
class ReminderScheduler(private val context: Context, private val clock: Clock) {
    private val work get() = WorkManager.getInstance(context)

    fun apply(habit: Habit, reminder: Reminder, policy: ExistingWorkPolicy) {
        if (!reminder.enabled) {
            work.cancelUniqueWork(name(habit))
            return
        }
        val now = ZonedDateTime.now(clock)
        val target = ReminderRules.next(now, reminder).toInstant().toEpochMilli()
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(target - clock.millis(), TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(ReminderWorker.HABIT to habit.name, ReminderWorker.TARGET to target))
            .build()
        work.enqueueUniqueWork(name(habit), policy, request)
    }

    /**
     * [ExistingWorkPolicy.KEEP] khi mở app (không làm mất lần nhắc đang chờ);
     * [ExistingWorkPolicy.REPLACE] khi giờ hoặc múi giờ đổi.
     */
    fun applyAll(reminders: Map<Habit, Reminder>, policy: ExistingWorkPolicy) {
        reminders.forEach { (habit, reminder) -> apply(habit, reminder, policy) }
    }

    companion object {
        fun name(habit: Habit) = "reminder_${habit.name}"
    }
}

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as FunnyLanguageApp).container
        val habit = Habit.entries.firstOrNull { it.name == inputData.getString(HABIT) } ?: return Result.success()
        val reminder = container.settings.settings.first().reminder(habit)
        if (!reminder.enabled) return Result.success()

        container.skills.finishIfDue()
        val overview = container.habits.overview()
        // Thói quen của khu không còn học thì coi như xong, không nhắc.
        val done = habit !in overview.habits || habit in overview.doneToday ||
            // Đang đếm giờ thì không cần nhắc.
            (habit == Habit.N2_SKILL && container.skills.runningTimer() != null)
        if (ReminderRules.shouldNotify(done, inputData.getLong(TARGET, 0), ZonedDateTime.now(container.clock))) {
            notify(habit, container.settings.settings.first().studyLevel)
        }
        container.reminders.apply(habit, reminder, ExistingWorkPolicy.APPEND_OR_REPLACE)
        return Result.success()
    }

    private fun notify(habit: Habit, level: JlptLevel) {
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Nhắc học", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val open = PendingIntent.getActivity(
            applicationContext,
            0,
            Intent(applicationContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val text = when (habit) {
            Habit.JA_VOCAB -> "Chíp chíp! Vài phút cho từ vựng $level nhé."
            Habit.JA_KANJI -> "Chíp chíp! Vài phút cho chiết tự $level nhé."
            Habit.N2_SKILL -> "Chíp chíp! Đến giờ cho kỹ năng $level hôm nay rồi."
            Habit.TOEIC -> "Chíp chíp! Vài phút cho TOEIC nhé."
            Habit.BJT -> "Chíp chíp! Vài phút cho tiếng Nhật thương mại nhé."
            Habit.ZH -> "Chíp chíp! 加油！Vài phút cho tiếng Trung nhé."
            Habit.LOGI -> "Chíp chíp! Vài phút cho Logistics nhé."
        }
        manager.notify(
            FIRST_ID + habit.ordinal,
            android.app.Notification.Builder(applicationContext, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("Kotori gọi bạn học")
                .setContentText(text)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build(),
        )
    }

    companion object {
        const val HABIT = "habit"
        const val TARGET = "target"
        private const val CHANNEL = "reminders"
        private const val FIRST_ID = 10
    }
}
