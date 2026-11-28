package com.funnylanguage.app

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.funnylanguage.app.data.content.ContentImporter
import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.progress.ProgressRepository
import com.funnylanguage.app.data.settings.SettingsRepository
import com.funnylanguage.app.data.study.StudyRepository
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

private val Context.settingsStore by preferencesDataStore(name = "settings")

/** Đồng hồ luôn dùng múi giờ hiện tại của máy, kể cả khi người dùng đổi múi giờ lúc app đang chạy. */
private object LocalClock : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()
    override fun withZone(zone: ZoneId): Clock = system(zone)
    override fun instant(): Instant = Instant.now()
}

class AppContainer(context: Context) {
    val database by lazy { AppDatabase.open(context) }
    val settings by lazy { SettingsRepository(context.settingsStore) }
    val progress by lazy { ProgressRepository(database, LocalClock) }
    val study by lazy { StudyRepository(database, progress, settings, LocalClock) }
    val contentImporter by lazy {
        ContentImporter(database) { path ->
            context.assets.open("content/$path").bufferedReader().use { it.readText() }
        }
    }
}

class FunnyLanguageApp : Application() {
    val container by lazy { AppContainer(this) }
}
