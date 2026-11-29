package com.funnylanguage.app.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.CustomAmount
import com.funnylanguage.app.domain.Habit
import com.funnylanguage.app.domain.QuotaRules
import com.funnylanguage.app.domain.Reminder
import com.funnylanguage.app.domain.ReminderRules
import com.funnylanguage.app.domain.StudyLevel
import com.funnylanguage.app.domain.TimerMinutes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

@Serializable
data class AreaSettings(val level: StudyLevel = StudyLevel.BUSY, val custom: CustomAmount = CustomAmount())

@Serializable
data class Settings(
    val japanese: AreaSettings = AreaSettings(),
    val english: AreaSettings = AreaSettings(),
    val showFurigana: Boolean = true,
    val timer: TimerMinutes = TimerMinutes(),
    val reminders: Map<Habit, Reminder> = emptyMap(),
    /** Nhắc liên tục từ 23 giờ khi còn thói quen chưa xong. */
    val nightNag: Boolean = true,
) {
    fun area(area: Area) = if (area == Area.JA) japanese else english

    /** Giờ nhắc đã đặt, hoặc mặc định (đang tắt). */
    fun reminder(habit: Habit): Reminder = reminders[habit] ?: ReminderRules.DEFAULTS.getValue(habit)

    fun allReminders(): Map<Habit, Reminder> = Habit.entries.associateWith(::reminder)
}

class SettingsRepository(private val store: DataStore<Preferences>) {
    val settings: Flow<Settings> = store.data.map { prefs ->
        Settings(
            japanese = prefs.area(Area.JA),
            english = prefs.area(Area.EN),
            showFurigana = prefs[FURIGANA] ?: true,
            timer = TimerMinutes(
                busy = prefs[TIMER_BUSY] ?: TimerMinutes().busy,
                normal = prefs[TIMER_NORMAL] ?: TimerMinutes().normal,
                free = prefs[TIMER_FREE] ?: TimerMinutes().free,
            ),
            reminders = Habit.entries.mapNotNull { habit ->
                val enabled = prefs[reminderEnabledKey(habit)]
                val minute = prefs[reminderMinuteKey(habit)]
                if (enabled == null || minute == null) null else habit to Reminder(enabled, minute)
            }.toMap(),
            nightNag = prefs[NIGHT_NAG] ?: true,
        )
    }

    suspend fun setLevel(area: Area, level: StudyLevel) {
        store.edit { it[levelKey(area)] = level.name }
    }

    suspend fun setCustom(area: Area, custom: CustomAmount) {
        store.edit {
            it[wordsKey(area)] = custom.newWords.coerceIn(0, QuotaRules.MAX_CUSTOM)
            it[grammarKey(area)] = custom.grammarQuestions.coerceIn(0, QuotaRules.MAX_CUSTOM)
        }
    }

    suspend fun setTimerMinutes(minutes: TimerMinutes) {
        store.edit {
            it[TIMER_BUSY] = minutes.busy.coerceIn(1, 180)
            it[TIMER_NORMAL] = minutes.normal.coerceIn(1, 180)
            it[TIMER_FREE] = minutes.free.coerceIn(1, 180)
        }
    }

    suspend fun setShowFurigana(show: Boolean) {
        store.edit { it[FURIGANA] = show }
    }

    suspend fun setReminder(habit: Habit, reminder: Reminder) {
        store.edit {
            it[reminderEnabledKey(habit)] = reminder.enabled
            it[reminderMinuteKey(habit)] = reminder.minuteOfDay
        }
    }

    suspend fun setNightNag(enabled: Boolean) {
        store.edit { it[NIGHT_NAG] = enabled }
    }

    /** Thay toàn bộ cài đặt (khôi phục sao lưu). */
    suspend fun restore(settings: Settings) {
        store.edit { it.clear() }
        Area.entries.forEach {
            setLevel(it, settings.area(it).level)
            setCustom(it, settings.area(it).custom)
        }
        setShowFurigana(settings.showFurigana)
        setTimerMinutes(settings.timer)
        settings.reminders.forEach { (habit, reminder) -> setReminder(habit, reminder) }
        setNightNag(settings.nightNag)
    }

    private fun reminderEnabledKey(habit: Habit) = booleanPreferencesKey("reminder_on_${habit.name}")
    private fun reminderMinuteKey(habit: Habit) = intPreferencesKey("reminder_at_${habit.name}")

    private fun Preferences.area(area: Area): AreaSettings {
        val default = CustomAmount()
        return AreaSettings(
            level = StudyLevel.entries.firstOrNull { it.name == this[levelKey(area)] } ?: StudyLevel.BUSY,
            custom = CustomAmount(
                newWords = this[wordsKey(area)] ?: default.newWords,
                grammarQuestions = this[grammarKey(area)] ?: default.grammarQuestions,
            ),
        )
    }

    private fun levelKey(area: Area) = stringPreferencesKey("level_${area.name}")
    private fun wordsKey(area: Area) = intPreferencesKey("custom_words_${area.name}")
    private fun grammarKey(area: Area) = intPreferencesKey("custom_grammar_${area.name}")

    private companion object {
        val FURIGANA = booleanPreferencesKey("show_furigana")
        val NIGHT_NAG = booleanPreferencesKey("night_nag")
        val TIMER_BUSY = intPreferencesKey("timer_busy")
        val TIMER_NORMAL = intPreferencesKey("timer_normal")
        val TIMER_FREE = intPreferencesKey("timer_free")
    }
}
