package com.funnylanguage.app.domain

/** Nội dung "Sao chép hỏi AI". Không bao giờ chứa đáp án đúng hay giải thích của app. */
object CopyText {
    /**
     * Nội dung hỏi AI về một từ trên flashcard. Chưa lật thẻ ([revealed] sai) thì chỉ gửi từ,
     * không kèm cách đọc, nghĩa và ví dụ để không lộ đáp án.
     */
    fun word(word: Word, revealed: Boolean): String = buildString {
        val japanese = word.area.japanese || word.format == VocabFormat.JAPANESE
        val language = when {
            japanese -> "tiếng Nhật"
            word.area == Area.LOGI -> "thuật ngữ logistics tiếng Anh"
            word.area == Area.ZH -> "tiếng Trung"
            word.area == Area.EN || word.format == VocabFormat.ENGLISH -> "tiếng Anh"
            else -> "ngoại ngữ"
        }
        appendLine("Hãy giải thích bằng tiếng Việt từ $language dưới đây để tôi hiểu rõ và dùng đúng.")
        append("Nêu nghĩa, sắc thái, ngữ cảnh hay dùng, cụm từ đi kèm, từ dễ nhầm và cách phân biệt, ")
        appendLine("kèm 3 câu ví dụ có bản dịch.")
        val level = word.level ?: JlptLevel.DEFAULT
        if (word.area == Area.JA) appendLine("Nêu thêm cách đọc, âm Hán Việt và cách dùng trong đề JLPT $level.")
        else if (word.area == Area.BJT) appendLine("Nêu thêm cách đọc, âm Hán Việt và cách dùng trong công việc, trong đề BJT.")
        else if (word.area == Area.LOGI) appendLine("Giải thích thêm thuật ngữ này dùng thế nào trong logistics và xuất nhập khẩu, kèm ví dụ thực tế ở Việt Nam.")
        else if (word.area == Area.ZH) appendLine("Tôi mới học tiếng Trung (HSK1). Nêu thêm pinyin, thanh điệu, âm Hán Việt, cách viết chữ (bộ thủ) và mẹo nhớ.")
        else if (japanese) appendLine("Nêu thêm cách đọc và âm Hán Việt.")
        appendLine()
        appendLine("Từ: ${word.headword}")
        if (revealed) {
            word.kana?.let { appendLine("Cách đọc: $it") }
            word.phonetic?.let { appendLine("Phiên âm: $it") }
            if (word.pos.isNotBlank()) appendLine("Từ loại: ${word.posLabel}")
            val english = if (word.meaningEn.isBlank()) "" else " (${word.meaningEn})"
            appendLine("Nghĩa trong app: ${word.meaningVi}$english")
            word.examples.forEach { appendLine("Ví dụ: ${Furigana.plain(it.text)}") }
            appendLine("Nếu nghĩa hoặc ví dụ trên có chỗ sai, hãy nói rõ.")
        }
    }.trimEnd()

    /**
     * Hỏi AI về một chữ trên flashcard chiết tự. Chưa lật thẻ thì chỉ gửi chữ. Mẹo ghi nhớ của tài liệu
     * không gửi đi, để người học còn tự đối chiếu.
     */
    fun kanji(kanji: Kanji, revealed: Boolean): String = buildString {
        appendLine("Hãy giải thích bằng tiếng Việt chữ Hán tiếng Nhật dưới đây (đề JLPT ${kanji.level}).")
        appendLine("Nêu âm Hán Việt, nghĩa, âm on/kun, các bộ phận cấu thành, chữ dễ nhầm và 3 từ ví dụ.")
        appendLine()
        appendLine("Chữ: ${kanji.char}")
        if (revealed) {
            appendLine("Âm Hán Việt: ${kanji.hanViet}")
            appendLine("Nghĩa trong app: ${kanji.meaning}")
            if (kanji.on.isNotEmpty()) appendLine("Âm On: ${kanji.on}")
        }
    }.trimEnd()

    /** [selected] là vị trí (từ 0) người dùng đã chọn, null nếu chưa trả lời. */
    fun build(question: Question, selected: Int? = null): String = buildString {
        val language = when (question.area) {
            Area.JA -> "tiếng Nhật"
            Area.BJT -> "tiếng Nhật thương mại"
            Area.LOGI -> "logistics"
            Area.ZH -> "tiếng Trung"
            Area.EN -> "tiếng Anh"
            Area.CUSTOM -> "ngoại ngữ"
        }
        appendLine("Hãy chọn đáp án đúng cho câu $language dưới đây và giải thích bằng tiếng Việt.")
        val graded = question.kind == QuestionKind.JA_GRAMMAR && question.itemId.startsWith("n:")
        val grade = if (graded) " ${JlptLevel.ofGrammarId(question.itemId)}" else ""
        appendLine("Dạng câu: ${question.kind.label}$grade")
        if (question.area == Area.ZH && question.kind == QuestionKind.READING) {
            appendLine("Nêu pinyin đúng, thanh điệu của từng âm tiết, âm Hán Việt và vì sao các cách đọc kia sai.")
        } else appendLine(question.kind.explainRequest)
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
