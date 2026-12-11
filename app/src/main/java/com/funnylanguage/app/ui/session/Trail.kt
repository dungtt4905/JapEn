package com.funnylanguage.app.ui.session

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Các thẻ và câu đã đi qua trong một phiên, để lùi lại xem. Chỉ để xem: bước cũ giữ nguyên câu đã trả lời,
 * không chấm lại và không đổi lịch ôn.
 */
class Trail<T : Any> {
    private val past = mutableStateListOf<T>()

    /** Vị trí đang xem trong [past]; null là đang ở bước hiện tại của phiên. */
    private var cursor by mutableStateOf<Int?>(null)

    val viewing: T? get() = cursor?.let(past::get)

    val canGoBack: Boolean get() = (cursor ?: past.size) > 0

    /** Ghi một bước vừa học xong. */
    fun add(step: T) {
        past.add(step)
    }

    fun back() {
        if (canGoBack) cursor = (cursor ?: past.size) - 1
    }

    /** Tiến một bước; qua bước cũ cuối cùng thì về lại bước hiện tại. */
    fun forward() {
        cursor = cursor?.plus(1)?.takeIf { it < past.size }
    }

    /** Thay bước đang xem, ví dụ khi lật thẻ cũ. */
    fun amend(step: T) {
        cursor?.let { past[it] = step }
    }

    /** Cập nhật mọi bước cũ, ví dụ khi sửa nghĩa của một từ. */
    fun updateAll(change: (T) -> T) {
        for (i in past.indices) past[i] = change(past[i])
    }
}
