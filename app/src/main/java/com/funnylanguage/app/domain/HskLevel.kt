package com.funnylanguage.app.domain

import kotlinx.serialization.Serializable

/**
 * Cấp độ tiếng Trung người dùng đang học (tương đương cấp JLPT của khu Nhật).
 * Cấp được lưu chung cột `level` của từ dưới dạng [JlptLevel] (HSK1 = N2, HSK2 = N1, HSK3 = Z3, HSK4 = Z4, HSK5 = Z5, HSK6 = Z6) để không đổi cấu trúc dữ liệu.
 * Bài trong sổ tay HSK2 có mã bắt đầu bằng "zh2-".
 */
@Serializable
enum class HskLevel(val label: String, val stored: JlptLevel) {
    HSK1("HSK 1", JlptLevel.N2),
    HSK2("HSK 2", JlptLevel.N1),
    HSK3("HSK 3", JlptLevel.Z3),
    HSK4("HSK 4", JlptLevel.Z4),
    HSK5("HSK 5", JlptLevel.Z5),
    HSK6("HSK 6", JlptLevel.Z6);

    /** Bài của sổ tay thuộc cấp này. */
    fun owns(lessonId: String): Boolean = of(lessonId) == this

    companion object {
        val DEFAULT = HSK1
        const val HSK2_LESSON_PREFIX = "zh2-"
        const val HSK3_LESSON_PREFIX = "zh3-"
        const val HSK4_LESSON_PREFIX = "zh4-"
        const val HSK5_LESSON_PREFIX = "zh5-"
        const val HSK6_LESSON_PREFIX = "zh6-"

        fun of(lessonId: String): HskLevel = when {
            lessonId.startsWith(HSK6_LESSON_PREFIX) -> HSK6
            lessonId.startsWith(HSK5_LESSON_PREFIX) -> HSK5
            lessonId.startsWith(HSK4_LESSON_PREFIX) -> HSK4
            lessonId.startsWith(HSK3_LESSON_PREFIX) -> HSK3
            lessonId.startsWith(HSK2_LESSON_PREFIX) -> HSK2
            else -> HSK1
        }
    }
}
