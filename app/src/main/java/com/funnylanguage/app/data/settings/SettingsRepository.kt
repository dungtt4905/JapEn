package com.funnylanguage.app.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.CustomAmount
import com.funnylanguage.app.domain.QuotaRules
import com.funnylanguage.app.domain.StudyLevel
import com.funnylanguage.app.domain.TimerMinutes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class AreaSettings(val level: StudyLevel = StudyLevel.BUSY, val custom: CustomAmount = CustomAmount())

data class Settings(
    val japanese: AreaSettings = AreaSettings(),
    val english: AreaSettings = AreaSettings(),
    val showFurigana: Boolean = true,
    val timer: TimerMinutes = TimerMinutes(),
) {
    fun area(area: Area) = if (area == Area.JA) japanese else english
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
        val TIMER_BUSY = intPreferencesKey("timer_busy")
        val TIMER_NORMAL = intPreferencesKey("timer_normal")
        val TIMER_FREE = intPreferencesKey("timer_free")
    }
}
