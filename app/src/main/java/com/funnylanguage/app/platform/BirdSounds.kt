package com.funnylanguage.app.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.SystemClock
import com.funnylanguage.app.domain.BirdSong
import com.funnylanguage.app.domain.Cue
import com.funnylanguage.app.domain.Voice
import kotlinx.coroutines.delay

/**
 * Phát tiếng chim. Không giành quyền phát âm nên nhạc hay bài nghe đang mở vẫn chạy tiếp.
 * Máy để im lặng hoặc rung thì không kêu. Chỉ gọi từ luồng giao diện.
 */
class BirdSounds(private val context: Context) {
    private val tracks = HashMap<Pair<Cue, Voice>, AudioTrack>()
    private var current: AudioTrack? = null
    private var leaves: AudioTrack? = null
    /** Thời điểm tiếng hiệu ứng cuối cùng phát xong. */
    private var busyUntil = 0L

    fun play(cue: Cue, voice: Voice) {
        if (silenced()) return
        val track = tracks[cue to voice]
            ?: create(BirdSong.samples(cue, voice))?.also { tracks[cue to voice] = it }
            ?: return
        // Tiếng mới cắt tiếng cũ để bấm liên tục không thành ồn.
        current?.let { if (it.playState == AudioTrack.PLAYSTATE_PLAYING) it.stop() }
        restart(track)
        current = track
    }

    /** Tiếng lá khi chạm màn hình; phát riêng nên không cắt tiếng chim. */
    fun rustle() {
        if (silenced()) return
        val track = leaves ?: create(BirdSong.rustle())?.also { leaves = it } ?: return
        restart(track)
    }

    /**
     * Chờ tiếng hiệu ứng của app tắt hẳn, để khi hỏi "có ai đang phát không" không nghe nhầm chính mình.
     */
    suspend fun settle() {
        while (SystemClock.elapsedRealtime() < busyUntil + QUIET_MILLIS) delay(100)
        (tracks.values + listOfNotNull(leaves)).forEach {
            if (it.playState != AudioTrack.PLAYSTATE_STOPPED) it.stop()
        }
    }

    private fun silenced() =
        context.getSystemService(AudioManager::class.java).ringerMode != AudioManager.RINGER_MODE_NORMAL

    private fun restart(track: AudioTrack) {
        if (track.playState != AudioTrack.PLAYSTATE_STOPPED) track.stop()
        track.reloadStaticData()
        track.play()
        val millis = track.bufferSizeInFrames * 1000L / BirdSong.SAMPLE_RATE
        busyUntil = maxOf(busyUntil, SystemClock.elapsedRealtime() + millis)
    }

    /** Trả null khi máy không cấp được kênh âm thanh; thiếu tiếng chim không đáng làm app dừng. */
    private fun create(samples: ShortArray): AudioTrack? {
        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(BirdSong.SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(samples.size * Short.SIZE_BYTES)
                .build()
        } catch (e: UnsupportedOperationException) {
            return null
        }
        if (track.write(samples, 0, samples.size) != samples.size) {
            track.release()
            return null
        }
        return track
    }

    private companion object {
        const val QUIET_MILLIS = 400L
    }
}
