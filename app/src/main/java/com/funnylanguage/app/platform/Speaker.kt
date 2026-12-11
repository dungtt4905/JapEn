package com.funnylanguage.app.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.audiofx.LoudnessEnhancer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import com.funnylanguage.app.domain.SpeechLanguage
import java.util.Locale

/** Một câu cần đọc; [pitch] khác 1 để phân biệt người nói. */
data class SpeechLine(val text: String, val pitch: Float = 1f)

/**
 * Đọc từ và câu bằng bộ đọc văn bản có sẵn trên máy (tiếng Anh giọng Mỹ, tiếng Nhật).
 * Chỉ khởi động bộ đọc ở lần bấm loa đầu tiên; câu bấm trong lúc chờ được đọc khi xong.
 */
class Speaker(context: Context) {
    private val context = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ready = false
    private var starting = false
    private var current: SpeechLanguage? = null
    private var pending: Request? = null
    private val sessionId = (this.context.getSystemService(Context.AUDIO_SERVICE) as AudioManager).generateAudioSessionId()
    private var booster: LoudnessEnhancer? = null

    private class Request(val lines: List<SpeechLine>, val language: SpeechLanguage, val rate: Float, val onResult: (Boolean) -> Unit)

    /**
     * [rate] 1 là tốc độ thường; mặc định chậm hơn một chút cho người học nghe rõ. [onResult] nhận false khi máy
     * không có bộ đọc hoặc giọng của [language]. Gọi trên luồng chính.
     */
    fun speak(text: String, language: SpeechLanguage, rate: Float = NORMAL_RATE, onResult: (Boolean) -> Unit = {}) {
        submit(Request(listOf(SpeechLine(text)), language, rate, onResult))
    }

    /** Đọc lần lượt nhiều câu, nghỉ một chút giữa các câu; dùng cho bài hội thoại và bài nói dài. */
    fun speakScript(lines: List<SpeechLine>, language: SpeechLanguage, rate: Float = NORMAL_RATE, onResult: (Boolean) -> Unit = {}) {
        submit(Request(lines, language, rate, onResult))
    }

    fun stop() {
        pending = null
        tts?.stop()
    }

    private fun submit(request: Request) {
        when {
            ready -> say(request)
            starting -> pending = request
            else -> start(request)
        }
    }

    private fun start(request: Request) {
        starting = true
        pending = request
        current = null
        tts?.shutdown()
        tts = TextToSpeech(context) { status ->
            main.post {
                starting = false
                if (status == TextToSpeech.SUCCESS) prepareAudio()
                // Khởi động hỏng thì lần bấm sau thử lại: có thể người dùng vừa cài bộ đọc.
                ready = status == TextToSpeech.SUCCESS
                val queued = pending ?: return@post
                pending = null
                if (ready) say(queued) else queued.onResult(false)
            }
        }
    }

    /** Giọng mới tải về hay thu nhỏ tiếng: đọc qua kênh media và tăng thêm một ít âm lượng. */
    private fun prepareAudio() {
        tts?.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        if (booster == null) {
            booster = runCatching {
                LoudnessEnhancer(sessionId).apply { setTargetGain(BOOST_MILLIBELS); enabled = true }
            }.getOrNull()
        }
    }

    private fun say(request: Request) {
        val engine = tts ?: return request.onResult(false)
        if (request.language != current) {
            if (engine.setLanguage(request.language.locale) < TextToSpeech.LANG_AVAILABLE) return request.onResult(false)
            current = request.language
        }
        engine.setSpeechRate(request.rate)
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1f)
            putInt(TextToSpeech.Engine.KEY_PARAM_SESSION_ID, sessionId)
        }
        var ok = true
        request.lines.forEachIndexed { i, line ->
            if (i > 0) engine.playSilentUtterance(PAUSE_MILLIS, TextToSpeech.QUEUE_ADD, "pause$i")
            engine.setPitch(line.pitch)
            val mode = if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            ok = engine.speak(line.text, mode, params, "say$i") == TextToSpeech.SUCCESS && ok
        }
        request.onResult(ok)
    }

    companion object {
        const val NORMAL_RATE = 0.9f
        const val SLOW_RATE = 0.6f
        private const val BOOST_MILLIBELS = 800
        private const val PAUSE_MILLIS = 350L
    }

    private val SpeechLanguage.locale: Locale
        get() = when (this) {
            SpeechLanguage.EN -> Locale.US
            SpeechLanguage.JA -> Locale.JAPAN
            SpeechLanguage.ZH -> Locale.SIMPLIFIED_CHINESE
        }
}
