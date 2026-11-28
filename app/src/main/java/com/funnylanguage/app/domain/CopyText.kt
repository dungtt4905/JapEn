package com.funnylanguage.app.domain

/** Nội dung "Sao chép hỏi AI". Không bao giờ chứa đáp án đúng hay giải thích của app. */
object CopyText {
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
