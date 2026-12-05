package com.funnylanguage.app.domain

/**
 * Bộ câu luyện theo chủ điểm, mỗi câu ôn riêng: câu ngữ pháp TOEIC (khu Anh) và câu BJT (khu tiếng Nhật thương mại).
 * Thói quen của khu cần cả phần từ vựng ([vocab]) lẫn phần câu luyện ([practice]).
 */
enum class QuestionBank(
    val area: Area,
    val type: ContentType,
    val practice: ActivityKind,
    val vocab: ActivityKind,
    val kind: QuestionKind,
) {
    TOEIC(Area.EN, ContentType.TOEIC_QUESTION, ActivityKind.TOEIC_GRAMMAR, ActivityKind.EN_VOCAB, QuestionKind.TOEIC_GRAMMAR),
    BJT(Area.BJT, ContentType.BJT_QUESTION, ActivityKind.BJT_PRACTICE, ActivityKind.BJT_VOCAB, QuestionKind.BJT);

    companion object {
        /** Bộ câu của khu; null với khu Nhật (ngữ pháp theo mẫu) và chủ đề tự import. */
        fun of(area: Area): QuestionBank? = entries.firstOrNull { it.area == area }
    }
}

/** Hội thoại nghe hiểu: mỗi dòng "Người nói：lời nói". */
object Listening {
    private val speaker = Regex("""^[^：:]{1,8}[：:]\s*""")

    /** Chữ đưa cho bộ đọc: bỏ tên người nói, kanji đọc theo furigana. */
    fun spoken(context: String): String =
        context.lines().filter { it.isNotBlank() }.joinToString("\n") { Furigana.spoken(it.replace(speaker, "")) }
}
