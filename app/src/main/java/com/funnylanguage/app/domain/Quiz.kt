package com.funnylanguage.app.domain

import kotlin.random.Random

enum class QuestionKind(val label: String, val explainRequest: String) {
    MEANING("Chọn nghĩa", "Giải nghĩa từng lựa chọn, sắc thái khác nhau, cho 1 ví dụ với đáp án đúng."),
    WORD("Chọn từ", "Giải nghĩa từng lựa chọn, sắc thái khác nhau, cho 1 ví dụ với đáp án đúng."),
    CLOZE("Điền từ vào câu", "Dịch câu, giải thích vì sao từng từ hợp hoặc không hợp, nêu cụm từ hay đi cùng."),
    READING("Chọn cách đọc", "Nêu cách đọc đúng, âm Hán Việt, âm on/kun và bẫy trường âm, âm ngắt, âm đục."),
    SYNONYM("Từ đồng nghĩa", "So sánh sắc thái, ngữ cảnh và từ đi kèm của các lựa chọn."),
    JA_GRAMMAR("Ngữ pháp", "Dịch câu; với từng mẫu nêu nghĩa, cách nối và lý do đúng hoặc sai."),
    TOEIC_GRAMMAR(
        "Ngữ pháp TOEIC",
        "Chỉ ra dấu hiệu trong câu, cấu trúc áp dụng, lý do loại từng đáp án và bẫy thường gặp.",
    ),
    BJT(
        "Tiếng Nhật thương mại (BJT)",
        "Dịch câu, giải thích vì sao đáp án đúng hợp tình huống công việc, lỗi kính ngữ hoặc phép lịch sự của từng đáp án sai.",
    ),

    LOGI(
        "Logistics",
        "Giải thích khái niệm logistics liên quan, vì sao đáp án đúng, vì sao từng đáp án sai, kèm một ví dụ thực tế.",
    ),

    ZH(
        "Tiếng Trung",
        "Dịch câu kèm pinyin, giải thích vì sao đáp án đúng, vì sao từng đáp án sai, nêu điểm ngữ pháp HSK1 liên quan.",
    ),

    KANJI_MEANING(
        "Chữ Hán: chọn âm và nghĩa",
        "Nêu âm Hán Việt, nghĩa, âm on/kun của chữ đúng, cách nhớ chữ và phân biệt với các chữ dễ nhầm.",
    ),
    KANJI_CHAR(
        "Chữ Hán: chọn chữ",
        "Nêu âm Hán Việt và nghĩa của từng chữ, chỉ ra bộ phận khác nhau giữa các chữ để phân biệt.",
    ),

    /** Câu hỏi người dùng tự import. */
    CUSTOM("Trắc nghiệm", "Dịch câu, giải thích vì sao từng lựa chọn đúng hoặc sai."),
}

/** [prompt], [context] và [options] có thể chứa furigana; câu cách đọc thì không bao giờ có. */
data class Question(
    val itemId: String,
    val kind: QuestionKind,
    val prompt: String,
    val options: List<String>,
    val answerIndex: Int,
    val hint: String? = null,
    val note: String? = null,
    val context: String? = null,
    /** Câu nghe hiểu: [context] được đọc to và chỉ hiện chữ sau khi trả lời. */
    val listening: Boolean = false,
) {
    val area: Area get() = ContentType.fromId(itemId).area
}

object QuizGenerator {
    const val BLANK = "＿＿＿"
    const val DICTIONARY_FORM_NOTE = "Các đáp án ở dạng từ điển."
    private const val DISTRACTORS = 3
    private const val UNSEEN = Int.MAX_VALUE

    private val vocabKinds = listOf(
        QuestionKind.MEANING, QuestionKind.WORD, QuestionKind.CLOZE, QuestionKind.READING, QuestionKind.SYNONYM,
    )

    fun kinds(word: Word, pool: List<Word>): List<QuestionKind> {
        val random = Random(0)
        return vocabKinds.filter { build(word, pool, it, random) != null }
    }

    /** Chọn dạng câu ít dùng nhất trong số dạng làm được cho từ này, để đổi dạng liên tục. */
    /**
     * [familiar] là độ quen của các từ đã gặp (số nhỏ được chọn trước). Đáp án nhiễu lấy từ đã gặp trước,
     * để không đoán được đáp án chỉ vì nó là từ duy nhất trông quen.
     */
    fun generate(
        word: Word,
        pool: List<Word>,
        random: Random,
        used: Map<QuestionKind, Int> = emptyMap(),
        familiar: Map<String, Int> = emptyMap(),
    ): Question? =
        vocabKinds.shuffled(random)
            .sortedBy { used[it] ?: 0 }
            .firstNotNullOfOrNull { build(word, pool, it, random, familiar) }

    fun build(
        word: Word,
        pool: List<Word>,
        kind: QuestionKind,
        random: Random,
        familiar: Map<String, Int> = emptyMap(),
    ): Question? {
        // Đáp án nhiễu luôn cùng từ loại và không trùng nghĩa với từ đang hỏi.
        // So nghĩa tốn thời gian nên chỉ so tới khi đủ đáp án, không so cả danh sách.
        val others = pool.filter { it.area == word.area && it.posGroup == word.posGroup }
            .shuffled(random)
            .sortedBy { familiar[it.id] ?: UNSEEN }
            .asSequence()
            .filter { !sameMeaning(word, it) }
        return when (kind) {
            QuestionKind.MEANING -> question(
                word, kind, word.ruby, word.meaningVi, others.map { it.meaningVi }, random,
            )
            QuestionKind.WORD -> question(word, kind, word.meaningVi, word.ruby, others.map { it.ruby }, random)
            QuestionKind.CLOZE -> {
                // Ví dụ tự import có thể không chứa từ; khi đó không đục lỗ được.
                val example = word.examples.filter { it.target.isNotEmpty() && it.target in it.text }
                    .randomOrNull(random) ?: return null
                val inflected = !Furigana.plain(example.target).equals(word.headword, ignoreCase = true)
                question(
                    word, kind, example.text.replaceFirst(example.target, BLANK), word.ruby,
                    others.map { it.ruby }, random,
                    hint = example.translation,
                    note = DICTIONARY_FORM_NOTE.takeIf { inflected },
                )
            }
            QuestionKind.READING -> {
                val kana = word.kana ?: return null
                if (!Furigana.hasKanji(word.headword)) return null
                // Tiếng Trung: cùng âm khác thanh trước, thiếu thì lấy pinyin của từ khác.
                val distractors = if (word.area == Area.ZH) {
                    Pinyin.toneVariants(kana, random).asSequence() +
                        pool.filter { it.area == Area.ZH && it.kana != null && it.kana != kana }
                            .shuffled(random).map { it.kana!! }
                } else readingDistractors(word, pool, random, familiar)
                question(word, kind, word.headword, kana, distractors, random)
            }
            QuestionKind.SYNONYM -> {
                if (word.area.japanese) return null
                val correct = word.synonyms.randomOrNull(random) ?: return null
                val forbidden = (word.synonyms + word.headword).mapTo(HashSet()) { it.lowercase() }
                val distractors = others.flatMap { it.synonyms.shuffled(random).take(1) + it.synonyms }
                    .filter { it.lowercase() !in forbidden }
                question(word, kind, word.headword, correct, distractors, random)
            }
            QuestionKind.JA_GRAMMAR, QuestionKind.TOEIC_GRAMMAR, QuestionKind.BJT, QuestionKind.LOGI, QuestionKind.ZH,
            QuestionKind.CUSTOM, QuestionKind.KANJI_MEANING, QuestionKind.KANJI_CHAR -> null
        }
    }

    private fun question(
        word: Word,
        kind: QuestionKind,
        prompt: String,
        correct: String,
        distractors: Sequence<String>,
        random: Random,
        hint: String? = null,
        note: String? = null,
    ): Question? {
        val correctKey = Furigana.plain(correct).lowercase()
        val wrong = distractors.distinctBy { Furigana.plain(it).lowercase() }
            .filter { Furigana.plain(it).lowercase() != correctKey }
            .take(DISTRACTORS)
            .toList()
        if (wrong.size < DISTRACTORS) return null
        val options = (wrong + correct).shuffled(random)
        return Question(word.id, kind, prompt, options, options.indexOf(correct), hint, note)
    }

    /**
     * Ưu tiên cách đọc có cùng đuôi kana với từ đang hỏi (nếu không, đuôi sẽ lộ đáp án),
     * thiếu thì ghép đuôi đó vào cách đọc của từ khác.
     */
    private fun readingDistractors(
        word: Word,
        pool: List<Word>,
        random: Random,
        familiar: Map<String, Int>,
    ): Sequence<String> {
        val kana = word.kana!!
        val suffix = word.headword.takeLastWhile { !Furigana.hasKanji(it.toString()) }
        val candidates = pool.filter {
            it.kana != null && it.kana != kana && it.headword != word.headword && Furigana.hasKanji(it.headword)
        }.shuffled(random)
        val samePos = candidates.sortedWith(
            compareBy<Word> { if (it.pos == word.pos) 0 else 1 }.thenBy { familiar[it.id] ?: UNSEEN }
        )
        val matching = samePos.filter { it.kana!!.endsWith(suffix) }
            .sortedBy { kotlin.math.abs(it.kana!!.length - kana.length) }
            .map { it.kana!! }
            .asSequence()
        if (suffix.isEmpty()) return matching
        val composed = samePos.asSequence().mapNotNull { other ->
            val otherSuffix = other.headword.takeLastWhile { !Furigana.hasKanji(it.toString()) }
            val stem = other.kana!!.removeSuffix(otherSuffix)
            (stem + suffix).takeIf { stem.isNotEmpty() && it != kana }
        }
        return matching + composed
    }

    private val parenthesized = Regex("\\([^)]*\\)|（[^）]*）")

    private fun senses(text: String): Set<String> =
        text.replace(parenthesized, "")
            .split(',', ';', '/')
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()

    /** Coi là trùng nghĩa (hoặc dễ thành hai đáp án đúng) nên không dùng làm đáp án nhiễu. */
    fun sameMeaning(a: Word, b: Word): Boolean {
        if (a.id == b.id || a.headword.equals(b.headword, ignoreCase = true)) return true
        if (a.kana != null && a.kana == b.kana) return true
        if (senses(a.meaningVi).intersect(senses(b.meaningVi)).isNotEmpty()) return true
        if (senses(a.meaningEn).intersect(senses(b.meaningEn)).isNotEmpty()) return true
        val aSynonyms = a.synonyms.map { it.lowercase() }.toSet()
        val bSynonyms = b.synonyms.map { it.lowercase() }.toSet()
        return a.headword.lowercase() in bSynonyms || b.headword.lowercase() in aSynonyms ||
            aSynonyms.intersect(bSynonyms).isNotEmpty()
    }
}
