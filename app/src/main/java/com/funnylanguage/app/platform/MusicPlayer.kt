package com.funnylanguage.app.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.PowerManager
import com.funnylanguage.app.data.settings.Bookmark
import com.funnylanguage.app.data.settings.Track
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Phát lần lượt các bài rồi quay lại từ đầu. Chỉ gọi từ luồng giao diện. */
class MusicPlayer(private val context: Context, private val attributes: AudioAttributes) {
    private var tracks = emptyList<Track>()
    private var index = 0
    private var volume = 0f
    private var player: MediaPlayer? = null
    private var ready = false
    private var paused = false
    private val opened = MutableStateFlow<String?>(null)

    /** Địa chỉ bài đang mở; null khi không phát. */
    val current: StateFlow<String?> = opened.asStateFlow()

    /** Chỗ cần phát tiếp, dùng một lần khi mở đúng bài đó. */
    private var resumeAt: Bookmark? = null

    /** Số bài liên tiếp không mở được; bằng cả danh sách thì thôi, tránh thử mãi. */
    private var failures = 0

    /** Đặt chỗ phát tiếp cho lần mở danh sách sắp tới. */
    fun restore(bookmark: Bookmark?) {
        resumeAt = bookmark
    }

    /** Chỗ đang nghe; null khi không có bài nào đang mở. */
    fun bookmark(): Bookmark? {
        val track = tracks.getOrNull(index) ?: return null
        val current = player ?: return null
        // Chưa mở xong thì chỗ cần phát tiếp vẫn là chỗ cũ.
        if (!ready) return resumeAt?.takeIf { it.uri == track.uri }
        return Bookmark(track.uri, current.currentPosition.toLong())
    }

    /** Cập nhật danh sách và âm lượng (phần trăm); bài đang phát còn trong danh sách thì phát tiếp. */
    fun update(newTracks: List<Track>, percent: Int) {
        volume = percent / 100f
        player?.setVolume(volume, volume)
        if (newTracks == tracks && player != null) return
        val current = tracks.getOrNull(index)?.uri ?: resumeAt?.uri
        tracks = newTracks
        val kept = newTracks.indexOfFirst { it.uri == current }
        index = kept.coerceAtLeast(0)
        if (kept < 0 || player == null) {
            failures = 0
            open()
        }
    }

    /** Chuyển sang bài [uri] và phát từ đầu; đang phát đúng bài đó thì giữ nguyên. */
    fun play(uri: String) {
        val chosen = tracks.indexOfFirst { it.uri == uri }
        if (chosen < 0) return
        val same = chosen == index && player != null && !paused
        paused = false
        if (same) return
        index = chosen
        failures = 0
        resumeAt = null
        open()
    }

    fun pause() {
        paused = true
        if (ready) player?.pause()
    }

    fun resume() {
        paused = false
        if (ready) player?.start()
    }

    fun stop() {
        release()
        tracks = emptyList()
        index = 0
        paused = false
        resumeAt = null
    }

    private fun open() {
        release()
        val track = tracks.getOrNull(index) ?: return
        val next = MediaPlayer()
        player = next
        opened.value = track.uri
        try {
            next.setAudioAttributes(attributes)
            // Giữ máy thức đủ để phát khi tắt màn hình.
            next.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
            next.setDataSource(context, Uri.parse(track.uri))
            next.setVolume(volume, volume)
            next.setOnPreparedListener {
                ready = true
                failures = 0
                val from = resumeAt?.takeIf { mark -> mark.uri == track.uri }?.positionMillis ?: 0
                resumeAt = null
                // Đã gần hết bài thì phát lại từ đầu bài đó.
                if (from > 0 && from < it.duration - NEAR_END) it.seekTo(from, MediaPlayer.SEEK_CLOSEST)
                if (!paused) it.start()
            }
            next.setOnCompletionListener { skip() }
            next.setOnErrorListener { _, _, _ ->
                fail()
                true
            }
            next.prepareAsync()
        } catch (e: IOException) {
            // File đã bị xoá hoặc chuyển chỗ.
            fail()
        } catch (e: SecurityException) {
            fail()
        }
    }

    private fun fail() {
        failures++
        if (failures < tracks.size) skip() else release()
    }

    private fun skip() {
        index = (index + 1) % tracks.size
        open()
    }

    private fun release() {
        ready = false
        player?.release()
        player = null
        opened.value = null
    }

    private companion object {
        const val NEAR_END = 1_000
    }
}
