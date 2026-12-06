package com.funnylanguage.app.domain

data class WordExample(val text: String, val translation: String, val target: String)

/** Ngôn ngữ của giọng đọc. */
enum class SpeechLanguage(val label: String) { EN("tiếng Anh"), JA("tiếng Nhật"), ZH("tiếng Trung") }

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

    /** Nhóm từ loại dùng để chọn đáp án nhiễu: từ chức năng tiếng Trung gộp lại vì mỗi loại quá ít từ. */
    val posGroup: String get() = if (area == Area.ZH && pos in FUNCTION_POS) "func" else pos

    /** Giọng đọc của từ và ví dụ; null với từ tự import không rõ ngôn ngữ. */
    val speech: SpeechLanguage?
        get() = when {
            area == Area.EN || format == VocabFormat.ENGLISH -> SpeechLanguage.EN
            area.japanese || format == VocabFormat.JAPANESE -> SpeechLanguage.JA
            area == Area.ZH -> SpeechLanguage.ZH
            else -> null
        }

    /**
     * Chữ đưa cho bộ đọc; từ tiếng Nhật đọc theo kana để không đọc sai kanji. Tiếng Trung đọc thẳng chữ Hán
     * (bộ đọc không hiểu pinyin có dấu).
     */
    val spoken: String get() = if (speech == SpeechLanguage.JA) kana ?: Furigana.spoken(headword) else headword

    /** Từ đầu mục kèm furigana (khu Nhật) hoặc pinyin (khu Trung). */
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
            // Từ loại riêng của khu tiếng Trung.
            "pron" -> "đại từ"
            "num" -> "số từ"
            "mw" -> "lượng từ"
            "part" -> "trợ từ"
            "prep" -> "giới từ"
            "conj" -> "liên từ"
            "intj" -> "thán từ"
            else -> pos
        }
}
private val FUNCTION_POS = setOf("part", "prep", "conj", "intj")
