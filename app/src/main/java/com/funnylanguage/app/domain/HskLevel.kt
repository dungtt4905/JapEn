package com.funnylanguage.app.domain

import kotlinx.serialization.Serializable

/**
 * Cấp độ tiếng Trung người dùng đang học (tương đương cấp JLPT của khu Nhật).
 * Cấp được lưu chung cột `level` của từ dưới dạng [JlptLevel] (HSK1 = N2, HSK2 = N1, HSK3 = Z3) để không đổi cấu trúc dữ liệu.
 * Bài trong sổ tay HSK2 có mã bắt đầu bằng "zh2-".
 */
@Serializable
enum class HskLevel(val label: String, val stored: JlptLevel) {
    HSK1("HSK 1", JlptLevel.N2),
    HSK2("HSK 2", JlptLevel.N1),
    HSK3("HSK 3", JlptLevel.Z3);

    /** Bài của sổ tay thuộc cấp này. */
    fun owns(lessonId: String): Boolean = of(lessonId) == this

    companion object {
        val DEFAULT = HSK1
        const val HSK2_LESSON_PREFIX = "zh2-"
        const val HSK3_LESSON_PREFIX = "zh3-"

        fun of(lessonId: String): HskLevel = when {
            lessonId.startsWith(HSK3_LESSON_PREFIX) -> HSK3
            lessonId.startsWith(HSK2_LESSON_PREFIX) -> HSK2
            else -> HSK1
        }
    }
}
