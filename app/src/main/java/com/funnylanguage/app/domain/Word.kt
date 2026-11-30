package com.funnylanguage.app.domain

data class WordExample(val text: String, val translation: String, val target: String)

/** Một từ vựng của một trong hai khu, đã áp nghĩa người dùng sửa. */
data class Word(
    val id: String,
    val headword: String,
    val kana: String?,
    val pos: String,
    val hanViet: String?,
    val meaningVi: String,
    val meaningEn: String,
    val examples: List<WordExample>,
    val collocations: List<String> = emptyList(),
    val synonyms: List<String> = emptyList(),
    val family: List<String> = emptyList(),
    val phonetic: String? = null,
    /** Loại file của từ tự import; null với từ dựng sẵn. */
    val format: VocabFormat? = null,
    /** Cấp độ của từ tiếng Nhật dựng sẵn. */
    val level: JlptLevel? = null,
) {
    val area: Area get() = ContentType.fromId(id).area

    /** Từ đầu mục kèm furigana (khu Nhật). */
    val ruby: String
        get() = if (kana != null && Furigana.hasKanji(headword)) Furigana.annotate(headword, kana) else headword

    val posLabel: String
        get() = when (pos) {
            "n" -> "danh từ"
            "v" -> "động từ"
            "adj" -> "tính từ"
            "adj-i" -> "tính từ -i"
            "adj-na" -> "tính từ -na"
            "adv" -> "trạng từ"
            else -> pos
        }
}
