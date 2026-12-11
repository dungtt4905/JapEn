package com.funnylanguage.app

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import androidx.work.ExistingWorkPolicy
import com.funnylanguage.app.data.backup.BackupRepository
import com.funnylanguage.app.data.content.ContentImporter
import com.funnylanguage.app.data.content.GrammarGuideRepository
import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.progress.ProgressRepository
import com.funnylanguage.app.data.settings.MusicRepository
import com.funnylanguage.app.data.settings.SettingsRepository
import com.funnylanguage.app.data.study.AdventureRepository
import com.funnylanguage.app.data.study.CustomRepository
import com.funnylanguage.app.data.study.GameWords
import com.funnylanguage.app.data.study.GrammarRepository
import com.funnylanguage.app.data.study.HabitRepository
import com.funnylanguage.app.data.study.KanjiHabit
import com.funnylanguage.app.data.study.KanjiRepository
import com.funnylanguage.app.data.study.RainRepository
import com.funnylanguage.app.data.study.ScrambleRepository
import com.funnylanguage.app.data.study.SkillRepository
import com.funnylanguage.app.data.study.StudyRepository
import com.funnylanguage.app.domain.StudyPresence
import com.funnylanguage.app.platform.AndroidTimerAlarm
import com.funnylanguage.app.platform.AndroidTimerNotifier
import com.funnylanguage.app.platform.BirdSounds
import com.funnylanguage.app.platform.Speaker
import com.funnylanguage.app.platform.MusicController
import com.funnylanguage.app.platform.NightNag
import com.funnylanguage.app.platform.ReminderScheduler
import java.time.Clock
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val Context.settingsStore by preferencesDataStore(name = "settings")
private val Context.musicStore by preferencesDataStore(name = "music")

/** Đồng hồ luôn dùng múi giờ hiện tại của máy, kể cả khi người dùng đổi múi giờ lúc app đang chạy. */
private object LocalClock : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()
    override fun withZone(zone: ZoneId): Clock = system(zone)
    override fun instant(): Instant = Instant.now()
}

class AppContainer(private val context: Context) {
    val database by lazy { AppDatabase.open(context) }
    val settings by lazy { SettingsRepository(context.settingsStore) }
    val progress by lazy { ProgressRepository(database, LocalClock) }
    val study by lazy { StudyRepository(database, progress, settings, LocalClock, guide) }
    val habits: HabitRepository by lazy {
        val kanjiHabit = KanjiHabit(
            idle = { kanji.plan(extra = false).isEmpty },
            since = { today -> LocalDate.ofEpochDay(settings.kanjiSince(today.toEpochDay())) },
        )
        HabitRepository(database, LocalClock, { settings.settings.first().parts }, kanjiHabit) {
            settings.settings.first().areas
        }
    }
    val scramble by lazy { ScrambleRepository(database, settings) }
    val gameWords by lazy { GameWords(database, study, settings, LocalClock) }
    val rain by lazy {
        RainRepository(gameWords, database, settings) { path ->
            context.assets.open("content/$path").bufferedReader().use { it.readText() }
        }
    }
    val adventure by lazy { AdventureRepository(gameWords) }
    val custom by lazy { CustomRepository(database, LocalClock) }
    val kanji by lazy { KanjiRepository(database, progress, settings, LocalClock) }
    val grammar by lazy { GrammarRepository(database, progress, settings, habits, study, LocalClock, guide) }
    val skills by lazy {
        SkillRepository(database, habits, AndroidTimerAlarm(context), AndroidTimerNotifier(context), LocalClock) {
            settings.settings.first().parts.n2Skills
        }
    }
    val clock: Clock = LocalClock
    val backup by lazy { BackupRepository(database, settings, LocalClock) }
    val reminders by lazy { ReminderScheduler(context, LocalClock) }
    val nightNag by lazy { NightNag(context, LocalClock) }
    val presence = StudyPresence()
    val sounds by lazy { BirdSounds(context) }
    val speaker by lazy { Speaker(context) }
    val music by lazy { MusicRepository(context.musicStore) }
    val guide by lazy {
        GrammarGuideRepository { path -> context.assets.open("content/$path").bufferedReader().use { it.readText() } }
    }
    val contentImporter by lazy {
        ContentImporter(database) { path ->
            context.assets.open("content/$path").bufferedReader().use { it.readText() }
        }
    }
}

/** `open` để test khởi tạo WorkManager trước khi app chạy. */
open class FunnyLanguageApp : Application() {
    val container by lazy { AppContainer(this) }

    val musicPlayback by lazy {
        val counting = container.database.habitDao().watchTimer()
            .map { it != null && it.pausedRemainingMillis == null }
        MusicController(this, container.music, counting, scope, container.sounds::settle)
    }

    /** Cho các tác vụ ngắn sống lâu hơn màn hình (báo thức, mở lại app). */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        scope.launch {
            container.settings.dropRemovedGameScores()
            val settings = container.settings.settings.first()
            container.reminders.applyAll(settings.allReminders(), ExistingWorkPolicy.KEEP)
            container.nightNag.apply(settings.nightNag, settings.nightNagStart)
        }
    }
}
