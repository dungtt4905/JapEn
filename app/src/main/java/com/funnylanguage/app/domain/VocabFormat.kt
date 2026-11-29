package com.funnylanguage.app.domain

/** Cột trong file Excel; [header] là tên người dùng ghi ở dòng đầu. */
enum class SheetColumn(val header: String, val hint: String) {
    WORD("Từ", "từ cần học"),
    MEANING("Nghĩa", "nghĩa tiếng Việt"),
    READING("Cách đọc", "kana, dùng cho furigana và câu hỏi cách đọc"),
    HAN_VIET("Hán Việt", "âm Hán Việt"),
    PHONETIC("Phiên âm", "ví dụ /ˈkɒnsept/, pinyin"),
    POS("Từ loại", "n, v, adj, adj-i, adj-na, adv hoặc tự ghi"),
    MEANING_EN("Nghĩa Anh", "nghĩa tiếng Anh"),
    EXAMPLE("Ví dụ", "một câu ví dụ, cần cho câu điền từ"),
    EXAMPLE_VI("Dịch ví dụ", "bản dịch câu ví dụ"),
    TARGET("Từ trong ví dụ", "chỉ cần khi từ bị chia trong câu"),
    SYNONYMS("Đồng nghĩa", "cách nhau bằng dấu ;"),
    COLLOCATIONS("Từ đi kèm", "cách nhau bằng dấu ;"),
    FAMILY("Họ từ", "cách nhau bằng dấu ;"),

    PROMPT("Câu hỏi", "chỗ trống ghi tùy ý, ví dụ ＿＿＿"),
    OPTION_A("A", "đáp án thứ nhất"),
    OPTION_B("B", "đáp án thứ hai"),
    OPTION_C("C", "đáp án thứ ba"),
    OPTION_D("D", "đáp án thứ tư"),
    ANSWER("Đáp án", "A, B, C hoặc D"),
    EXPLANATION("Giải thích", "hiện sau khi trả lời"),
    CONTEXT("Ngữ cảnh", "đoạn văn đọc hiểu"),
    NOTE("Lưu ý", "hiện sau khi trả lời"),
    STRUCTURE("Cấu trúc", "hiện sau khi trả lời"),
}

/** Cấu trúc của một loại file: [required] bắt buộc có và không được trống, [optional] có hay không cũng được. */
data class SheetSchema(val required: List<SheetColumn>, val optional: List<SheetColumn>) {
    val columns: List<SheetColumn> get() = required + optional
}

private val VOCAB_REQUIRED = listOf(SheetColumn.WORD, SheetColumn.MEANING)

/** Loại file từ vựng người dùng chọn trước khi import. */
enum class VocabFormat(val label: String, val schema: SheetSchema) {
    JAPANESE(
        "Tiếng Nhật",
        SheetSchema(
            VOCAB_REQUIRED,
            listOf(
                SheetColumn.READING, SheetColumn.HAN_VIET, SheetColumn.POS, SheetColumn.MEANING_EN,
                SheetColumn.EXAMPLE, SheetColumn.EXAMPLE_VI, SheetColumn.TARGET, SheetColumn.SYNONYMS,
                SheetColumn.COLLOCATIONS,
            ),
        ),
    ),
    ENGLISH(
        "Tiếng Anh",
        SheetSchema(
            VOCAB_REQUIRED,
            listOf(
                SheetColumn.PHONETIC, SheetColumn.POS, SheetColumn.MEANING_EN, SheetColumn.EXAMPLE,
                SheetColumn.EXAMPLE_VI, SheetColumn.TARGET, SheetColumn.SYNONYMS, SheetColumn.COLLOCATIONS,
                SheetColumn.FAMILY,
            ),
        ),
    ),
    OTHER(
        "Ngôn ngữ khác",
        SheetSchema(
            VOCAB_REQUIRED,
            listOf(
                SheetColumn.PHONETIC, SheetColumn.POS, SheetColumn.EXAMPLE, SheetColumn.EXAMPLE_VI,
                SheetColumn.TARGET,
            ),
        ),
    ),
}

/** File quiz dùng chung cho mọi ngôn ngữ. */
val QUIZ_SCHEMA = SheetSchema(
    required = listOf(
        SheetColumn.PROMPT, SheetColumn.OPTION_A, SheetColumn.OPTION_B, SheetColumn.OPTION_C,
        SheetColumn.OPTION_D, SheetColumn.ANSWER,
    ),
    optional = listOf(SheetColumn.EXPLANATION, SheetColumn.CONTEXT, SheetColumn.NOTE, SheetColumn.STRUCTURE),
)
