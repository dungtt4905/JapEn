package com.funnylanguage.app.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Một file nhạc người dùng đã chọn: địa chỉ trên máy và tên để hiển thị. */
@Serializable
data class Track(val uri: String, val name: String)

/** Chỗ đang nghe dở: bài [uri], tại [positionMillis]. */
data class Bookmark(val uri: String, val positionMillis: Long)

/** [volume] theo phần trăm của âm lượng phương tiện. */
data class Music(val enabled: Boolean = false, val volume: Int = 50, val tracks: List<Track> = emptyList())

/**
 * Cài đặt nhạc nền, lưu riêng và không nằm trong file sao lưu: quyền đọc file chỉ có trên máy này.
 */
class MusicRepository(private val store: DataStore<Preferences>) {
    val music: Flow<Music> = store.data.map { prefs ->
        Music(
            enabled = prefs[ENABLED] ?: false,
            volume = prefs[VOLUME] ?: Music().volume,
            tracks = tracks(prefs),
        )
    // Lưu chỗ nghe dở không được tính là đổi cài đặt.
    }.distinctUntilChanged()

    suspend fun bookmark(): Bookmark? {
        val prefs = store.data.first()
        val uri = prefs[MARK_URI] ?: return null
        return Bookmark(uri, prefs[MARK_POSITION] ?: 0)
    }

    suspend fun saveBookmark(bookmark: Bookmark) {
        store.edit {
            it[MARK_URI] = bookmark.uri
            it[MARK_POSITION] = bookmark.positionMillis
        }
    }

    suspend fun setEnabled(enabled: Boolean) {
        store.edit { it[ENABLED] = enabled }
    }

    suspend fun setVolume(volume: Int) {
        store.edit { it[VOLUME] = volume.coerceIn(0, 100) }
    }

    /** Thêm vào cuối danh sách, bỏ qua file đã có. Lần đầu chọn nhạc thì bật luôn. */
    suspend fun add(added: List<Track>) {
        store.edit { prefs ->
            val old = tracks(prefs)
            if (old.isEmpty() && added.isNotEmpty()) prefs[ENABLED] = true
            prefs[TRACKS] = Json.encodeToString((old + added).distinctBy { it.uri })
        }
    }

    suspend fun remove(uri: String) {
        store.edit { prefs ->
            prefs[TRACKS] = Json.encodeToString(tracks(prefs).filterNot { it.uri == uri })
        }
    }

    private fun tracks(prefs: Preferences): List<Track> {
        val text = prefs[TRACKS] ?: return emptyList()
        return try {
            Json.decodeFromString(text)
        } catch (e: SerializationException) {
            emptyList()
        }
    }

    private companion object {
        val ENABLED = booleanPreferencesKey("enabled")
        val VOLUME = intPreferencesKey("volume")
        val TRACKS = stringPreferencesKey("tracks")
        val MARK_URI = stringPreferencesKey("mark_uri")
        val MARK_POSITION = longPreferencesKey("mark_position")
    }
}
