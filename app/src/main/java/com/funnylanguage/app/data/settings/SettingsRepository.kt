package com.funnylanguage.app.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.funnylanguage.app.domain.AdventureProgress
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.Part5Progress
import com.funnylanguage.app.domain.CustomAmount
import com.funnylanguage.app.domain.GuidePlan
import com.funnylanguage.app.domain.Habit
import com.funnylanguage.app.domain.HskLevel
import com.funnylanguage.app.domain.JlptLevel
import com.funnylanguage.app.domain.NightNagRules
import com.funnylanguage.app.domain.QuotaRules
import com.funnylanguage.app.domain.Reminder
import com.funnylanguage.app.domain.ReminderRules
import com.funnylanguage.app.domain.StudyPart
import com.funnylanguage.app.domain.StudyParts
import com.funnylanguage.app.domain.StudyLevel
import com.funnylanguage.app.domain.TimerMinutes
import com.funnylanguage.app.domain.TownState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class AreaSettings(val level: StudyLevel = StudyLevel.BUSY, val custom: CustomAmount = CustomAmount())

@Serializable
data class Settings(
    val japanese: AreaSettings = AreaSettings(),
    val english: AreaSettings = AreaSettings(),
    /** Khu tiếng Nhật thương mại (BJT). */
    val business: AreaSettings = AreaSettings(),
    /** Khu Logistics. */
    val logistics: AreaSettings = AreaSettings(),
    /** Khu tiếng Trung. */
    val chinese: AreaSettings = AreaSettings(),
    val showFurigana: Boolean = true,
    /** Cấp độ tiếng Nhật; null khi người dùng chưa chọn. */
    val jaLevel: JlptLevel? = null,
    val zhLevel: HskLevel? = null,
    val timer: TimerMinutes = TimerMinutes(),
    val reminders: Map<Habit, Reminder> = emptyMap(),
    /** Nhắc liên tục khi còn thói quen chưa xong. */
    val nightNag: Boolean = true,
    /** Phút trong ngày bắt đầu nhắc liên tục. */
    val nightNagStart: Int = NightNagRules.DEFAULT_START_MINUTE,
    /** Tiếng chim khi tương tác. */
    val birdSounds: Boolean = true,
    /** Tiếng lá xào xạc khi chạm màn hình. */
    val touchSounds: Boolean = true,
    /** Dịch nghĩa gợi ý của câu hỏi khi chưa trả lời. */
    val showTranslation: Boolean = true,
    /** Tự đọc từ sau khi lật thẻ. */
    val autoSpeak: Boolean = true,
    /** Chế độ tối chọn trong app; null là theo máy. */
    val darkMode: Boolean? = null,
    /** Giao diện Giáng sinh; đang bật thì thay cho sáng và tối. */
    val christmas: Boolean = false,
    /** Vị trí nút nổi, theo tỷ lệ 0..1 chiều ngang và chiều cao vùng đặt được. */
    val quickX: Float = 1f,
    val quickY: Float = 0.72f,
    /** Khu người dùng chọn học; null khi chưa chọn (hỏi ở lần mở app đầu tiên). */
    val areas: Set<Area>? = null,
    /** Phần đã tắt trong từng khu; null là chưa bật tắt lần nào. */
    val offParts: Map<Area, Set<StudyPart>>? = null,
    /** Ngày (epoch day) bắt đầu đòi chiết tự trong ngày hoàn thành; null là chưa ghi. */
    val kanjiSince: Long? = null,
) {
    val parts: StudyParts get() = StudyParts(offParts.orEmpty())

    /** Khu đang học theo thứ tự hiển thị; chưa chọn thì là mọi khu. */
    val chosenAreas: List<Area> get() = areas?.let { chosen -> Area.builtIn.filter { it in chosen } } ?: Area.builtIn

    fun area(area: Area) = when (area) {
        Area.JA -> japanese
        Area.BJT -> business
        Area.LOGI -> logistics
        Area.ZH -> chinese
        Area.EN, Area.CUSTOM -> english
    }

    /** Cấp độ dùng khi chọn mục mới. */
    val studyLevel: JlptLevel get() = jaLevel ?: JlptLevel.DEFAULT
    val studyHskLevel: HskLevel get() = zhLevel ?: HskLevel.DEFAULT

    /** Giờ nhắc đã đặt, hoặc mặc định (đang tắt). */
    fun reminder(habit: Habit): Reminder = reminders[habit] ?: ReminderRules.DEFAULTS.getValue(habit)

    fun allReminders(): Map<Habit, Reminder> = Habit.entries.associateWith(::reminder)
}

class SettingsRepository(private val store: DataStore<Preferences>) {
    val settings: Flow<Settings> = store.data.map { prefs ->
        Settings(
            japanese = prefs.area(Area.JA),
            english = prefs.area(Area.EN),
            business = prefs.area(Area.BJT),
            logistics = prefs.area(Area.LOGI),
            chinese = prefs.area(Area.ZH),
            showFurigana = prefs[FURIGANA] ?: true,
            jaLevel = JlptLevel.entries.firstOrNull { it.name == prefs[JA_LEVEL] },
            zhLevel = HskLevel.entries.firstOrNull { it.name == prefs[ZH_LEVEL] },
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
            nightNagStart = prefs[NIGHT_NAG_START] ?: NightNagRules.DEFAULT_START_MINUTE,
            birdSounds = prefs[BIRD_SOUNDS] ?: true,
            touchSounds = prefs[TOUCH_SOUNDS] ?: true,
            showTranslation = prefs[TRANSLATION] ?: true,
            autoSpeak = prefs[AUTO_SPEAK] ?: true,
            darkMode = prefs[DARK_MODE],
            christmas = prefs[CHRISTMAS] ?: false,
            quickX = prefs[QUICK_X] ?: Settings().quickX,
            quickY = prefs[QUICK_Y] ?: Settings().quickY,
            areas = prefs[AREAS]?.let { text ->
                text.split(',').mapNotNullTo(HashSet()) { name -> Area.builtIn.firstOrNull { it.name == name } }
            },
            offParts = prefs[OFF_PARTS]?.let(::decodeParts),
            kanjiSince = prefs[KANJI_SINCE],
        )
    }

    suspend fun setAreas(areas: Set<Area>) {
        store.edit { it[AREAS] = Area.builtIn.filter { area -> area in areas }.joinToString(",") { area -> area.name } }
    }

    /** Bật hoặc tắt một phần học; phần tính ngày cuối cùng của khu không tắt được. */
    suspend fun setPart(area: Area, part: StudyPart, on: Boolean) {
        store.edit {
            val current = StudyParts(it[OFF_PARTS]?.let(::decodeParts).orEmpty())
            it[OFF_PARTS] = encodeParts(current.with(area, part, on).off)
            // Bật lại chiết tự thì tính lại từ đầu, để những ngày đã tắt không thành ngày thiếu.
            if (area == Area.JA && part == StudyPart.KANJI && on && !current.has(area, part)) it.remove(KANJI_SINCE)
        }
    }

    suspend fun setOffParts(off: Map<Area, Set<StudyPart>>) {
        store.edit { it[OFF_PARTS] = encodeParts(off) }
    }

    /** Ngày bắt đầu đòi chiết tự; lần hỏi đầu tiên thì ghi là [today]. */
    suspend fun kanjiSince(today: Long): Long =
        settings.first().kanjiSince ?: store.edit { if (KANJI_SINCE !in it) it[KANJI_SINCE] = today }[KANJI_SINCE]!!

    /** Dạng lưu: "JA.KANJI,EN.PRACTICE". */
    private fun encodeParts(off: Map<Area, Set<StudyPart>>): String =
        off.flatMap { (area, parts) -> parts.map { "${area.name}.${it.name}" } }.joinToString(",")

    private fun decodeParts(text: String): Map<Area, Set<StudyPart>> =
        text.split(',').mapNotNull { entry ->
            val area = Area.builtIn.firstOrNull { it.name == entry.substringBefore('.') }
            val part = StudyPart.entries.firstOrNull { it.name == entry.substringAfter('.') }
            if (area == null || part == null) null else area to part
        }.groupBy({ it.first }, { it.second }).mapValues { it.value.toSet() }

    suspend fun setLevel(area: Area, level: StudyLevel) {
        store.edit { it[levelKey(area)] = level.name }
    }

    suspend fun setJaLevel(level: JlptLevel) {
        store.edit { it[JA_LEVEL] = level.name }
    }

    suspend fun setZhLevel(level: HskLevel) {
        store.edit { it[ZH_LEVEL] = level.name }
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

    /** Kỷ lục trò xếp câu của từng khu; không nằm trong [Settings] nên không đi theo bản sao lưu. */
    fun bestScramble(area: Area): Flow<Int> = store.data.map { it[scrambleKey(area)] ?: 0 }

    /** Ghi điểm nếu cao hơn kỷ lục; trả về true khi lập kỷ lục mới. */
    suspend fun recordScramble(area: Area, score: Int): Boolean {
        var best = false
        store.edit {
            if (score > (it[scrambleKey(area)] ?: 0)) {
                it[scrambleKey(area)] = score
                best = true
            }
        }
        return best
    }

    /** Kỷ lục trò "Chữ rơi" của từng khu. */
    fun bestRain(area: Area): Flow<Int> = store.data.map { it[rainKey(area)] ?: 0 }

    /** Ghi điểm "Chữ rơi" nếu cao hơn kỷ lục; trả về true khi lập kỷ lục mới. */
    suspend fun recordRain(area: Area, score: Int): Boolean {
        var best = false
        store.edit {
            if (score > (it[rainKey(area)] ?: 0)) {
                it[rainKey(area)] = score
                best = true
            }
        }
        return best
    }

    /** Kết quả từng câu TOEIC Part 5 trong Chữ rơi. */
    val part5: Flow<Part5Progress> = store.data.map { part5Of(it) }

    suspend fun recordPart5(id: String, correct: Boolean) {
        store.edit {
            val next = part5Of(it).record(id, correct)
            it[PART5_RIGHT] = next.right
            it[PART5_WRONG] = next.wrong
        }
    }

    private fun part5Of(prefs: Preferences) = Part5Progress(prefs[PART5_RIGHT].orEmpty(), prefs[PART5_WRONG].orEmpty())

    /** Kỷ lục chế độ Part 5, tính riêng với chế độ mặc định. */
    val bestPart5: Flow<Int> = store.data.map { it[PART5_BEST] ?: 0 }

    suspend fun recordPart5Score(score: Int): Boolean {
        var best = false
        store.edit {
            if (score > (it[PART5_BEST] ?: 0)) {
                it[PART5_BEST] = score
                best = true
            }
        }
        return best
    }

    /** Bài sổ tay đã đọc của từng khu, kèm ngày đọc (epoch day). */
    fun guideRead(area: Area): Flow<Map<String, Long>> = store.data.map { GuidePlan.decode(it[guideReadKey(area)]) }

    /** Đánh dấu đã đọc (ghi ngày [day]) hoặc bỏ đánh dấu một bài sổ tay. */
    suspend fun markGuideRead(area: Area, lessonId: String, day: Long, read: Boolean = true) {
        store.edit { prefs ->
            val current = GuidePlan.decode(prefs[guideReadKey(area)])
            prefs[guideReadKey(area)] = GuidePlan.encode(if (read) current + (lessonId to day) else current - lessonId)
        }
    }

    /** Tiến độ trò "Hành trình" của từng khu. */
    fun adventure(area: Area): Flow<AdventureProgress> = store.data.map { prefs ->
        AdventureProgress(
            AdventureProgress.decodeStars(prefs[adventureStarsKey(area)]),
            prefs[adventureDayKey(area)] ?: 0L,
            prefs[adventureTodayKey(area)] ?: 0,
        )
    }

    /** Ghi kết quả một chặng; trả về tiến độ sau khi ghi. */
    fun town(area: Area): Flow<TownState> = store.data.map { decodeTown(it[townKey(area)]) }

    /** Đổi trạng thái phố một cách nguyên tử; trả về trạng thái mới. */
    suspend fun updateTown(area: Area, change: (TownState) -> TownState): TownState {
        var result = TownState()
        store.edit { prefs ->
            result = change(decodeTown(prefs[townKey(area)]))
            prefs[townKey(area)] = Json.encodeToString(result)
        }
        return result
    }

    private fun decodeTown(text: String?): TownState =
        text?.let { runCatching { Json { ignoreUnknownKeys = true }.decodeFromString<TownState>(it) }.getOrNull() } ?: TownState()

    suspend fun recordAdventure(area: Area, stage: Int, stars: Int, today: Long): AdventureProgress {
        var result = AdventureProgress()
        store.edit { prefs ->
            val current = AdventureProgress(
                AdventureProgress.decodeStars(prefs[adventureStarsKey(area)]),
                prefs[adventureDayKey(area)] ?: 0L,
                prefs[adventureTodayKey(area)] ?: 0,
            )
            result = current.record(stage, stars, today)
            prefs[adventureStarsKey(area)] = result.encodeStars()
            prefs[adventureDayKey(area)] = result.day
            prefs[adventureTodayKey(area)] = result.newToday
        }
        return result
    }

    /** Xoá kỷ lục của trò "Chim vượt rừng" đã gỡ khỏi app. */
    suspend fun dropRemovedGameScores() {
        store.edit { prefs ->
            prefs.asMap().keys.filter { it.name.startsWith("flight_best_") }.forEach { prefs.remove(it) }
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

    suspend fun setNightNagStart(minuteOfDay: Int) {
        store.edit { it[NIGHT_NAG_START] = minuteOfDay.coerceIn(0, NightNagRules.LAST_START_MINUTE) }
    }

    suspend fun setBirdSounds(enabled: Boolean) {
        store.edit { it[BIRD_SOUNDS] = enabled }
    }

    suspend fun setTouchSounds(enabled: Boolean) {
        store.edit { it[TOUCH_SOUNDS] = enabled }
    }

    suspend fun setShowTranslation(show: Boolean) {
        store.edit { it[TRANSLATION] = show }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        store.edit { it[AUTO_SPEAK] = enabled }
    }

    /** Chọn sáng, tối hoặc theo máy; đồng thời tắt giao diện Giáng sinh. */
    suspend fun setDarkMode(dark: Boolean?) {
        store.edit {
            if (dark == null) it.remove(DARK_MODE) else it[DARK_MODE] = dark
            it.remove(CHRISTMAS)
        }
    }

    /** Bật hoặc tắt Giáng sinh; lựa chọn sáng tối trước đó được giữ để quay về. */
    suspend fun setChristmas(enabled: Boolean) {
        store.edit { it[CHRISTMAS] = enabled }
    }

    suspend fun setQuickPosition(x: Float, y: Float) {
        store.edit {
            it[QUICK_X] = x.coerceIn(0f, 1f)
            it[QUICK_Y] = y.coerceIn(0f, 1f)
        }
    }

    /** Thay toàn bộ cài đặt (khôi phục sao lưu). */
    suspend fun restore(settings: Settings) {
        // Bản sao lưu cũ không ghi cấp độ thì giữ cấp đang chọn.
        val level = settings.jaLevel ?: this.settings.first().jaLevel
        val hsk = settings.zhLevel ?: this.settings.first().zhLevel
        // Bản sao lưu cũ chưa có khu đã chọn thì giữ khu đang chọn.
        val areas = settings.areas ?: this.settings.first().areas
        val off = settings.offParts ?: this.settings.first().offParts
        store.edit { it.clear() }
        areas?.let { setAreas(it) }
        off?.let { setOffParts(it) }
        settings.kanjiSince?.let { since -> store.edit { it[KANJI_SINCE] = since } }
        level?.let { setJaLevel(it) }
        hsk?.let { setZhLevel(it) }
        Area.builtIn.forEach {
            setLevel(it, settings.area(it).level)
            setCustom(it, settings.area(it).custom)
        }
        setShowFurigana(settings.showFurigana)
        setTimerMinutes(settings.timer)
        settings.reminders.forEach { (habit, reminder) -> setReminder(habit, reminder) }
        setNightNag(settings.nightNag)
        setNightNagStart(settings.nightNagStart)
        setBirdSounds(settings.birdSounds)
        setTouchSounds(settings.touchSounds)
        setShowTranslation(settings.showTranslation)
        setAutoSpeak(settings.autoSpeak)
        setDarkMode(settings.darkMode)
        setChristmas(settings.christmas)
        setQuickPosition(settings.quickX, settings.quickY)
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

    private fun scrambleKey(area: Area) = intPreferencesKey("scramble_best_${area.name}")
    private fun rainKey(area: Area) = intPreferencesKey("rain_best_${area.name}")
    private fun adventureStarsKey(area: Area) = stringPreferencesKey("adventure_stars_${area.name}")
    private fun adventureDayKey(area: Area) = longPreferencesKey("adventure_day_${area.name}")
    private fun adventureTodayKey(area: Area) = intPreferencesKey("adventure_today_${area.name}")
    private fun townKey(area: Area) = stringPreferencesKey("town_${area.name}")
    private fun guideReadKey(area: Area) = stringPreferencesKey("guide_read_${area.name}")
    private fun levelKey(area: Area) = stringPreferencesKey("level_${area.name}")
    private fun wordsKey(area: Area) = intPreferencesKey("custom_words_${area.name}")
    private fun grammarKey(area: Area) = intPreferencesKey("custom_grammar_${area.name}")

    private companion object {
        val PART5_RIGHT = stringSetPreferencesKey("part5_right")
        val PART5_WRONG = stringSetPreferencesKey("part5_wrong")
        val PART5_BEST = intPreferencesKey("part5_best")
        val FURIGANA = booleanPreferencesKey("show_furigana")
        val JA_LEVEL = stringPreferencesKey("jlpt_level")
        val ZH_LEVEL = stringPreferencesKey("hsk_level")
        val NIGHT_NAG = booleanPreferencesKey("night_nag")
        val NIGHT_NAG_START = intPreferencesKey("night_nag_start")
        val BIRD_SOUNDS = booleanPreferencesKey("bird_sounds")
        val TOUCH_SOUNDS = booleanPreferencesKey("touch_sounds")
        val TRANSLATION = booleanPreferencesKey("show_translation")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val CHRISTMAS = booleanPreferencesKey("christmas_theme")
        val QUICK_X = floatPreferencesKey("quick_x")
        val QUICK_Y = floatPreferencesKey("quick_y")
        val AREAS = stringPreferencesKey("areas")
        val OFF_PARTS = stringPreferencesKey("parts_off")
        val KANJI_SINCE = longPreferencesKey("kanji_since")
        val TIMER_BUSY = intPreferencesKey("timer_busy")
        val TIMER_NORMAL = intPreferencesKey("timer_normal")
        val TIMER_FREE = intPreferencesKey("timer_free")
    }
}
