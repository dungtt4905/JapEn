package com.funnylanguage.app.domain

import java.text.Normalizer
import kotlin.random.Random

/** Một chữ Hán của phần Chiết tự. [mnemonics] là nguyên văn tài liệu nguồn, không được sửa hay cắt. */
data class Kanji(
    val id: String,
    val char: String,
    val hanViet: String,
    val meaning: String,
    /** Âm On; rỗng khi chữ không có âm On. */
    val on: String,
    val mnemonics: List<String>,
    val level: JlptLevel,
) {
    /** Âm Hán Việt và nghĩa, dùng làm đáp án và đề. */
    val label: String get() = "$hanViet · $meaning"

    /** Các chữ nằm trong ngoặc của mẹo ghi nhớ: bộ phận cấu thành, dùng để tìm chữ dễ nhầm. */
    val parts: Set<Char> by lazy {
        mnemonics.flatMap { text -> PARENTHESIZED.findAll(text).flatMap { it.groupValues[1].asIterable() } }
            .filter { it.code >= CJK_START && !it.isWhitespace() && it !in FULLWIDTH_PARENS }
            .toSet()
    }

    /** Tìm theo chữ, âm Hán Việt (không cần dấu) hoặc nghĩa. */
    fun matches(query: String): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return true
        if (q == char) return true
        val plain = unaccented(q)
        return unaccented(hanViet).contains(plain) || unaccented(meaning).contains(plain)
    }

    private companion object {
        val PARENTHESIZED = Regex("[(（]([^()（）]*)[)）]")
        const val FULLWIDTH_PARENS = "（）"

        /** Từ đây trở đi là bộ thủ, nét và chữ Hán. */
        const val CJK_START = 0x2E80
        val MARKS = Regex("\\p{M}")

        fun unaccented(text: String): String =
            Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD).replace(MARKS, "").replace('đ', 'd')
    }
}

object KanjiRules {
    private const val MIN_CUSTOM_REVIEW = 20

    /** Chữ mới mỗi ngày theo mức học của khu tiếng Nhật; mức Tùy chỉnh dùng số từ mới đã đặt. */
    fun quota(level: StudyLevel, custom: CustomAmount = CustomAmount()): DailyQuota = when (level) {
        StudyLevel.BUSY -> DailyQuota(3, 0, 20)
        StudyLevel.NORMAL -> DailyQuota(6, 0, 45)
        StudyLevel.FREE -> DailyQuota(10, 0, 90)
        StudyLevel.CUSTOM -> {
            val count = custom.newWords.coerceIn(0, QuotaRules.MAX_CUSTOM)
            DailyQuota(count, 0, maxOf(MIN_CUSTOM_REVIEW, 6 * count))
        }
    }
}

object KanjiQuiz {
    private const val DISTRACTORS = 3

    /** Số chữ giống nhất được bốc ngẫu nhiên làm đáp án nhiễu, để mỗi lần hỏi không y hệt nhau. */
    private const val SIMILAR_POOL = 6
    private val kinds = listOf(QuestionKind.KANJI_MEANING, QuestionKind.KANJI_CHAR)

    /**
     * Câu hỏi về [kanji], đổi dạng theo [used]. Đáp án nhiễu ưu tiên chữ dễ nhầm (chung bộ phận, chữ này nằm
     * trong chữ kia), thiếu thì lấy chữ đã gặp trước ([familiar] nhỏ trước). Không dùng mẹo làm đề vì nhiều mẹo
     * chứa luôn đáp án. Null khi [pool] không đủ đáp án nhiễu.
     */
    fun generate(
        kanji: Kanji,
        pool: List<Kanji>,
        random: Random,
        used: Map<QuestionKind, Int> = emptyMap(),
        familiar: Map<String, Int> = emptyMap(),
    ): Question? {
        val kind = kinds.shuffled(random).minBy { used[it] ?: 0 }
        val meaning = kanji.meaning.trim().lowercase()
        val others = pool
            .filter { it.id != kanji.id && it.char != kanji.char && it.meaning.trim().lowercase() != meaning }
            .shuffled(random)
        val similar = others.map { it to similarity(kanji, it) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(SIMILAR_POOL)
            .map { it.first }
            .shuffled(random)
        val rest = others.sortedBy { familiar[it.id] ?: Int.MAX_VALUE }
        fun text(item: Kanji) = if (kind == QuestionKind.KANJI_MEANING) item.label else item.char
        val correct = text(kanji)
        val wrong = (similar.asSequence() + rest.asSequence()).map(::text)
            .filter { !it.equals(correct, ignoreCase = true) }
            .distinctBy { it.lowercase() }
            .take(DISTRACTORS)
            .toList()
        if (wrong.size < DISTRACTORS) return null
        val options = (wrong + correct).shuffled(random)
        val prompt = if (kind == QuestionKind.KANJI_MEANING) kanji.char else kanji.label
        return Question(kanji.id, kind, prompt, options, options.indexOf(correct))
    }

    fun similarity(a: Kanji, b: Kanji): Int {
        var score = 2 * a.parts.count { it in b.parts }
        // Chữ ngoài BMP (như 𠮟) gồm hai Char nên không bao giờ nằm trong parts.
        if (a.char.singleOrNull()?.let { it in b.parts } == true || b.char.singleOrNull()?.let { it in a.parts } == true) score += 3
        if (a.hanViet == b.hanViet) score += 1
        return score
    }
}
