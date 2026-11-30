package com.funnylanguage.app.domain

import kotlinx.serialization.Serializable

/**
 * Cấp độ tiếng Nhật người dùng đang học, quyết định từ mới và mẫu ngữ pháp mới.
 * Mục đã học ở cấp khác vẫn ôn theo lịch.
 */
@Serializable
enum class JlptLevel {
    N2, N1;

    companion object {
        /** Dùng khi người dùng chưa chọn; cũng là cấp của dữ liệu từ trước bản 1.8. */
        val DEFAULT = N2

        /** Cấp của mẫu hoặc câu hỏi ngữ pháp, nhận theo ID. */
        fun ofGrammarId(id: String): JlptLevel = if (id.startsWith("n:n1:")) N1 else N2
    }
}
