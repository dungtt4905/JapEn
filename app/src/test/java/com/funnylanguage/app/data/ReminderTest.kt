package com.funnylanguage.app.data

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import androidx.work.workDataOf
import com.funnylanguage.app.FunnyLanguageApp
import com.funnylanguage.app.domain.ActivityKind
import com.funnylanguage.app.domain.Habit
import com.funnylanguage.app.domain.Reminder
import com.funnylanguage.app.domain.ReminderRules
import com.funnylanguage.app.platform.ReminderScheduler
import com.funnylanguage.app.platform.ReminderWorker
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = FunnyLanguageApp::class)
class ReminderTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")
    private fun at(day: Int, hour: Int, minute: Int = 0) = ZonedDateTime.of(2027, 5, day, hour, minute, 0, 0, zone)

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
    }

    private fun pending(habit: Habit) = WorkManager.getInstance(context)
        .getWorkInfosForUniqueWork(ReminderScheduler.name(habit)).get()
        .filter { it.state == WorkInfo.State.ENQUEUED }

    @Test
    fun nextTimeIsTodayIfStillAheadOtherwiseTomorrow() {
        val reminder = Reminder(true, 20 * 60)
        assertEquals(at(10, 20), ReminderRules.next(at(10, 19, 59), reminder))
        assertEquals(at(11, 20), ReminderRules.next(at(10, 20), reminder))
        assertEquals(at(11, 20), ReminderRules.next(at(10, 23), reminder))
    }

    @Test
    fun noReminderWhenDoneOrDelayedToAnotherDay() {
        val target = at(10, 20).toInstant().toEpochMilli()
        assertTrue(ReminderRules.shouldNotify(false, target, at(10, 20, 30)))
        assertFalse(ReminderRules.shouldNotify(true, target, at(10, 20)))
        assertFalse(ReminderRules.shouldNotify(false, target, at(11, 0, 5)))
    }

    @Test
    fun remindersStartDisabled() {
        assertTrue(ReminderRules.DEFAULTS.values.none { it.enabled })
        assertEquals(Habit.entries.toSet(), ReminderRules.DEFAULTS.keys)
    }

    @Test
    fun eachHabitIsScheduledAndCancelledSeparately() {
        val scheduler = ReminderScheduler(context, java.time.Clock.systemDefaultZone())
        scheduler.apply(Habit.JA_VOCAB, Reminder(true, 60), ExistingWorkPolicy.REPLACE)
        scheduler.apply(Habit.TOEIC, Reminder(true, 120), ExistingWorkPolicy.REPLACE)
        assertEquals(1, pending(Habit.JA_VOCAB).size)
        assertEquals(1, pending(Habit.TOEIC).size)
        assertEquals(0, pending(Habit.N2_SKILL).size)
        val id = pending(Habit.JA_VOCAB).single().id
        scheduler.apply(Habit.JA_VOCAB, Reminder(true, 60), ExistingWorkPolicy.KEEP)
        assertEquals(id, pending(Habit.JA_VOCAB).single().id)
        scheduler.apply(Habit.JA_VOCAB, Reminder(false, 60), ExistingWorkPolicy.REPLACE)
        assertEquals(0, pending(Habit.JA_VOCAB).size)
        assertEquals(1, pending(Habit.TOEIC).size)
    }

    @Test
    fun workerNotifiesOnlyUnfinishedHabits() = runBlocking<Unit> {
        val app = context as FunnyLanguageApp
        app.container.settings.setReminder(Habit.JA_VOCAB, Reminder(true, 60))
        app.container.settings.setReminder(Habit.TOEIC, Reminder(true, 60))
        app.container.habits.logToday(ActivityKind.JA_VOCAB)
        val notifications = shadowOf(context.getSystemService(NotificationManager::class.java))

        suspend fun run(habit: Habit) = TestListenableWorkerBuilder<ReminderWorker>(context)
            .setInputData(
                workDataOf(ReminderWorker.HABIT to habit.name, ReminderWorker.TARGET to System.currentTimeMillis())
            )
            .build()
            .doWork()

        run(Habit.JA_VOCAB)
        assertEquals(0, notifications.allNotifications.size)
        run(Habit.TOEIC)
        assertEquals(1, notifications.allNotifications.size)
        // Chạy xong thì đặt lần nhắc kế tiếp.
        assertTrue(pending(Habit.TOEIC).isNotEmpty())
    }
}
