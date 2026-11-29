package com.funnylanguage.app.domain

object MusicRules {
    /**
     * Có nên giữ nhạc nền hay không. Khi app ở trước mặt thì phát. Khi đã rời app hoặc tắt màn hình,
     * chỉ phát tiếp nếu nhạc đang chạy và đồng hồ đọc/nghe đang đếm; không tự bật nhạc từ nền.
     */
    fun shouldPlay(
        enabled: Boolean,
        hasTracks: Boolean,
        appVisible: Boolean,
        timerCounting: Boolean,
        playing: Boolean,
    ): Boolean = enabled && hasTracks && (appVisible || (timerCounting && playing))
}
