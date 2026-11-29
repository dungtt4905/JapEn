package com.funnylanguage.app.domain

/** Nội dung "Sao chép hỏi AI". Không bao giờ chứa đáp án đúng hay giải thích của app. */
object CopyText {
    /**
     * Nội dung hỏi AI về một từ trên flashcard. Chưa lật thẻ ([revealed] sai) thì chỉ gửi từ,
     * không kèm cách đọc, nghĩa và ví dụ để không lộ đáp án.
     */
    fun word(word: Word, revealed: Boolean): String = buildString {
        val japanese = word.area == Area.JA
        val language = if (japanese) "tiếng Nhật" else "tiếng Anh"
        appendLine("Hãy giải thích bằng tiếng Việt từ $language dưới đây để tôi hiểu rõ và dùng đúng.")
        append("Nêu nghĩa, sắc thái, ngữ cảnh hay dùng, cụm từ đi kèm, từ dễ nhầm và cách phân biệt, ")
        appendLine("kèm 3 câu ví dụ có bản dịch.")
        if (japanese) appendLine("Nêu thêm cách đọc, âm Hán Việt và cách dùng trong đề JLPT N2.")
        appendLine()
        appendLine("Từ: ${word.headword}")
        if (revealed) {
            word.kana?.let { appendLine("Cách đọc: $it") }
            appendLine("Từ loại: ${word.posLabel}")
            appendLine("Nghĩa trong app: ${word.meaningVi} (${word.meaningEn})")
            word.examples.forEach { appendLine("Ví dụ: ${Furigana.plain(it.text)}") }
            appendLine("Nếu nghĩa hoặc ví dụ trên có chỗ sai, hãy nói rõ.")
        }
    }.trimEnd()

    /** [selected] là vị trí (từ 0) người dùng đã chọn, null nếu chưa trả lời. */
    fun build(question: Question, selected: Int? = null): String = buildString {
        val language = if (question.area == Area.JA) "tiếng Nhật" else "tiếng Anh"
        appendLine("Hãy chọn đáp án đúng cho câu $language dưới đây và giải thích bằng tiếng Việt.")
        appendLine("Dạng câu: ${question.kind.label}")
        appendLine(question.kind.explainRequest)
        appendLine("Nếu có hơn một đáp án đúng hoặc đề có lỗi, hãy nói rõ.")
        appendLine()
        question.context?.let { appendLine(Furigana.plain(it)) }
        appendLine("Câu hỏi: ${Furigana.plain(question.prompt)}")
        question.hint?.let { appendLine("Gợi ý: ${Furigana.plain(it)}") }
        question.note?.let { appendLine("Lưu ý: $it") }
        question.options.forEachIndexed { i, option -> appendLine("${i + 1}. ${Furigana.plain(option)}") }
        if (selected != null) {
            appendLine()
            appendLine("Tôi đã chọn: ${selected + 1}. Nếu sai, chỉ ra tôi nhầm ở đâu.")
        }
    }.trimEnd()
}
