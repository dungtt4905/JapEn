package com.funnylanguage.app.data

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.funnylanguage.app.FunnyLanguageApp
import com.funnylanguage.app.domain.ActivityKind
import com.funnylanguage.app.domain.Habit
import com.funnylanguage.app.domain.N2Skill
import com.funnylanguage.app.domain.NightNagRules
import com.funnylanguage.app.platform.runNightNag
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = TestApp::class)
class NightNagTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun silentWhileStudyingOrCountingDownAndRemovedWhenDone() = runBlocking<Unit> {
        val container = (context as FunnyLanguageApp).container
        val notifications = shadowOf(context.getSystemService(NotificationManager::class.java))
        val night = LocalDate.now().atTime(23, 10).atZone(ZoneId.systemDefault())
        suspend fun shownAfterCheck(): Int {
            container.runNightNag(night)
            return notifications.allNotifications.size
        }

        container.presence.enter()
        assertEquals(0, shownAfterCheck())
        container.presence.leave()

        container.skills.startTimer(N2Skill.READING, 30)
        assertEquals(0, shownAfterCheck())
        container.skills.pauseTimer()
        assertEquals(1, shownAfterCheck())
        container.skills.resumeTimer()
        assertEquals(0, shownAfterCheck())
        container.skills.cancelTimer()

        // Lần nhắc sau thay lần trước, không chồng thêm.
        assertEquals(1, shownAfterCheck())
        assertEquals(1, shownAfterCheck())

        listOf(ActivityKind.JA_VOCAB, ActivityKind.N2_GRAMMAR, ActivityKind.EN_VOCAB, ActivityKind.TOEIC_GRAMMAR)
            .forEach { container.habits.logToday(it) }
        assertEquals(0, shownAfterCheck())
    }

    @Test
    fun earlierStartTimeNagsEarlier() = runBlocking<Unit> {
        val container = (context as FunnyLanguageApp).container
        val notifications = shadowOf(context.getSystemService(NotificationManager::class.java))
        val evening = LocalDate.now().atTime(20, 10).atZone(ZoneId.systemDefault())
        // Cài đặt dùng chung giữa các test trong cùng tiến trình.
        container.settings.setNightNag(true)
        container.settings.setNightNagStart(NightNagRules.DEFAULT_START_MINUTE)
        container.runNightNag(evening)
        assertEquals(0, notifications.allNotifications.size)
        container.settings.setNightNagStart(20 * 60)
        container.runNightNag(evening)
        assertEquals(1, notifications.allNotifications.size)
        // Cài đặt này đi theo bản sao lưu và bị chặn ở mốc muộn nhất.
        container.settings.setNightNagStart(24 * 60)
        assertEquals(NightNagRules.LAST_START_MINUTE, container.settings.settings.first().nightNagStart)
        container.settings.setNightNagStart(NightNagRules.DEFAULT_START_MINUTE)
    }

    @Test
    fun turningOffCancelsTheAlarm() = runBlocking<Unit> {
        val container = (context as FunnyLanguageApp).container
        val alarms = shadowOf(context.getSystemService(AlarmManager::class.java))
        container.settings.setNightNag(true)
        container.nightNag.apply(true, NightNagRules.DEFAULT_START_MINUTE)
        assertEquals(1, alarms.scheduledAlarms.size)
        container.settings.setNightNag(false)
        container.runNightNag(ZonedDateTime.now())
        assertEquals(0, alarms.scheduledAlarms.size)
    }
}
