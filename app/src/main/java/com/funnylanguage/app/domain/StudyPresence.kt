package com.funnylanguage.app.domain

import java.util.concurrent.atomic.AtomicInteger

/**
 * Có màn hình học đang mở trước mặt người dùng hay không. Chỉ giữ trong bộ nhớ: app bị tắt thì
 * coi như không còn học. Đếm số lượng vì khi chuyển màn hình, màn mới có thể mở trước khi màn cũ đóng.
 */
class StudyPresence {
    private val open = AtomicInteger()

    val studying: Boolean get() = open.get() > 0

    fun enter() {
        open.incrementAndGet()
    }

    fun leave() {
        open.decrementAndGet()
    }
}
