package com.funnylanguage.app.platform

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import androidx.core.content.ContextCompat
import com.funnylanguage.app.data.settings.Bookmark
import com.funnylanguage.app.data.settings.Music
import com.funnylanguage.app.data.settings.MusicRepository
import com.funnylanguage.app.domain.MusicRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Quyết định lúc nào phát nhạc nền (xem [MusicRules]). Đồng hồ đếm không làm tắt nhạc.
 * App khác đang phát thì không chen vào; bị app khác giành tiếng hoặc rút tai nghe thì dừng,
 * đến khi người dùng mở lại app.
 */
class MusicController(
    private val context: Context,
    private val repository: MusicRepository,
    private val timerCounting: Flow<Boolean>,
    private val scope: CoroutineScope,
    /** Chờ tiếng hiệu ứng của chính app phát xong. */
    private val awaitOwnSounds: suspend () -> Unit,
) {
    private val visible = MutableStateFlow(false)
    private var started = false

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()
    private val player = MusicPlayer(context, attributes)
    private val audio get() = context.getSystemService(AudioManager::class.java)

    /** Đang giữ phiên phát nhạc (kể cả khi tạm nhường tiếng trong giây lát). */
    private var active = false
    private var interrupted = false
    private var serviceOn = false
    private var lastMusic: Music? = null
    private var wasVisible = false
    private var mark: Bookmark? = null
    private var saving: Job? = null

    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attributes)
        .setOnAudioFocusChangeListener { change ->
            when (change) {
                AudioManager.AUDIOFOCUS_LOSS -> interrupt()
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> player.pause()
                AudioManager.AUDIOFOCUS_GAIN -> if (active) player.resume()
            }
        }
        .build()

    /** Rút tai nghe thì dừng, không để nhạc bật ra loa ngoài. */
    private val noisy = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = interrupt()
    }

    /** Gọi khi màn hình app hiện ra hoặc khuất đi. */
    fun setVisible(shown: Boolean) {
        visible.value = shown
        if (started) return
        started = true
        scope.launch(Dispatchers.Main) {
            combine(repository.music, timerCounting.distinctUntilChanged(), visible, ::Triple)
                .collectLatest { (music, counting, shownNow) -> apply(music, counting, shownNow) }
        }
    }

    private suspend fun apply(music: Music, counting: Boolean, shown: Boolean) {
        // Mở lại app hoặc đổi cài đặt nhạc là người dùng muốn thử lại.
        if ((shown && !wasVisible) || music != lastMusic) interrupted = false
        wasVisible = shown
        lastMusic = music

        val wanted = !interrupted &&
            MusicRules.shouldPlay(music.enabled, music.tracks.isNotEmpty(), shown, counting, active)
        if (!wanted) {
            stop()
            return
        }
        if (!active) {
            if (mark == null) mark = repository.bookmark()
            awaitOwnSounds()
            if (audio.isMusicActive) return
            if (audio.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return
            active = true
            ContextCompat.registerReceiver(
                context,
                noisy,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            player.restore(mark)
            // Ghi định kỳ phòng khi app bị tắt đột ngột.
            saving = scope.launch(Dispatchers.Main) {
                while (isActive) {
                    delay(SAVE_EVERY_MILLIS)
                    remember()
                }
            }
        }
        player.update(music.tracks, music.volume)
        // Dịch vụ nền chỉ cần khi đồng hồ đếm: để nhạc không bị tắt lúc tắt màn hình.
        setService(counting)
    }

    private fun interrupt() {
        interrupted = true
        stop()
    }

    private fun stop() {
        setService(false)
        if (!active) return
        active = false
        saving?.cancel()
        remember()
        player.stop()
        audio.abandonAudioFocusRequest(focus)
        context.unregisterReceiver(noisy)
    }

    private fun remember() {
        val current = player.bookmark() ?: return
        if (current == mark) return
        mark = current
        scope.launch { repository.saveBookmark(current) }
    }

    private fun setService(on: Boolean) {
        if (on == serviceOn) return
        serviceOn = on
        if (on) MusicService.start(context) else MusicService.stop()
    }

    private companion object {
        const val SAVE_EVERY_MILLIS = 5_000L
    }
}
