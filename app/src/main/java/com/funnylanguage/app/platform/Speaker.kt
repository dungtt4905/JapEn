package com.funnylanguage.app.platform

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import com.funnylanguage.app.domain.SpeechLanguage
import java.util.Locale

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

    private class Request(val text: String, val language: SpeechLanguage, val onResult: (Boolean) -> Unit)

    /** [onResult] nhận false khi máy không có bộ đọc hoặc giọng của [language]. Gọi trên luồng chính. */
    fun speak(text: String, language: SpeechLanguage, onResult: (Boolean) -> Unit = {}) {
        val request = Request(text, language, onResult)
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
                // Khởi động hỏng thì lần bấm sau thử lại: có thể người dùng vừa cài bộ đọc.
                ready = status == TextToSpeech.SUCCESS
                // Chậm hơn một chút cho người học nghe rõ.
                if (ready) tts?.setSpeechRate(0.9f)
                val queued = pending ?: return@post
                pending = null
                if (ready) say(queued) else queued.onResult(false)
            }
        }
    }

    private fun say(request: Request) {
        val engine = tts ?: return request.onResult(false)
        if (request.language != current) {
            if (engine.setLanguage(request.language.locale) < TextToSpeech.LANG_AVAILABLE) return request.onResult(false)
            current = request.language
        }
        request.onResult(engine.speak(request.text, TextToSpeech.QUEUE_FLUSH, null, "say") == TextToSpeech.SUCCESS)
    }

    private val SpeechLanguage.locale: Locale
        get() = when (this) {
            SpeechLanguage.EN -> Locale.US
            SpeechLanguage.JA -> Locale.JAPAN
        }
}
