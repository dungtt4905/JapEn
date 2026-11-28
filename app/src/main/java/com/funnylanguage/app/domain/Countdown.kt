package com.funnylanguage.app.domain

/**
 * Đồng hồ đếm ngược lưu bằng thời điểm kết thúc (đang chạy) hoặc thời gian còn lại (tạm dừng),
 * nên vẫn đúng khi tắt màn hình hay app bị đóng.
 */
data class Countdown(val durationMillis: Long, val endAtMillis: Long?, val pausedRemainingMillis: Long?) {
    val paused: Boolean get() = endAtMillis == null

    fun remaining(now: Long): Long =
        (pausedRemainingMillis ?: (endAtMillis!! - now)).coerceIn(0, durationMillis)

    fun isDue(now: Long): Boolean = endAtMillis != null && now >= endAtMillis

    fun pause(now: Long): Countdown =
        if (paused || isDue(now)) this else Countdown(durationMillis, null, remaining(now))

    fun resume(now: Long): Countdown =
        if (!paused) this else Countdown(durationMillis, now + pausedRemainingMillis!!, null)

    companion object {
        fun start(durationMillis: Long, now: Long) = Countdown(durationMillis, now + durationMillis, null)
    }
}

@kotlinx.serialization.Serializable
data class TimerMinutes(val busy: Int = 10, val normal: Int = 20, val free: Int = 30) {
    /** Thời lượng chọn sẵn theo mức học của khu Nhật; mức Tùy chỉnh dùng thời lượng Thường. */
    fun preselected(level: StudyLevel): Int = when (level) {
        StudyLevel.BUSY -> busy
        StudyLevel.NORMAL, StudyLevel.CUSTOM -> normal
        StudyLevel.FREE -> free
    }
}
