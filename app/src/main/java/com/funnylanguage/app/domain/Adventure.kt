package com.funnylanguage.app.domain

import kotlin.random.Random

/**
 * Trò "Hành trình": chim đi trên bản đồ qua từng chặng. Mỗi chặng 5 câu về từ đã học; đúng từ 3 câu thì qua,
 * được 1–3 sao. Mỗi ngày mở tối đa [AdventureRules.DAILY_NEW] chặng mới; chặng cũ chơi lại thoải mái để lấy sao.
 * Cứ [AdventureRules.STAGES_PER_GIFT] chặng thì chim nhặt được một món trang trí cho tổ.
 */

enum class AdventureKind {
    /** Cho nghĩa, chọn từ. */
    MEANING_TO_WORD,
    /** Cho từ, chọn nghĩa. */
    WORD_TO_MEANING,
    /** Cho chữ kanji, chọn cách đọc. */
    READING,
}

/**
 * Một câu hỏi của chặng. [prompt] là nghĩa (MEANING_TO_WORD) hoặc chữ không furigana (hai loại còn lại);
 * [options] là từ (cú pháp furigana), nghĩa hoặc cách đọc tuỳ loại. [word] (có furigana) và [meaning] để hiện đáp án.
 */
data class AdventureQuestion(
    val itemId: String,
    val kind: AdventureKind,
    val prompt: String,
    val options: List<String>,
    val answer: Int,
    val word: String,
    val meaning: String,
)

data class AdventureGift(val icon: String, val name: String)

/** Một vùng trên bản đồ, đổi sau mỗi [AdventureRules.STAGES_PER_BIOME] chặng. */
enum class AdventureBiome(val title: String) {
    MEADOW("Đồng cỏ"),
    SAKURA("Rừng anh đào"),
    BEACH("Bờ biển"),
    MOUNTAIN("Núi đá"),
    SNOW("Xứ tuyết"),
}

object AdventureRules {
    const val STAGE_SIZE = 5
    const val PASS = 3
    const val DAILY_NEW = 3
    const val STAGES_PER_GIFT = 3
    const val STAGES_PER_BIOME = 8

    val GIFTS = listOf(
        AdventureGift("🪶", "Lông vũ"),
        AdventureGift("🌸", "Hoa anh đào"),
        AdventureGift("🍓", "Dâu tây"),
        AdventureGift("🔔", "Chuông nhỏ"),
        AdventureGift("🎀", "Nơ hồng"),
        AdventureGift("🍄", "Nấm đỏ"),
        AdventureGift("🐚", "Vỏ sò"),
        AdventureGift("💎", "Viên ngọc"),
        AdventureGift("🌻", "Hoa hướng dương"),
        AdventureGift("🍀", "Cỏ bốn lá"),
        AdventureGift("🧶", "Cuộn len"),
        AdventureGift("🏮", "Đèn lồng"),
        AdventureGift("🎐", "Chuông gió"),
        AdventureGift("🍒", "Anh đào đỏ"),
        AdventureGift("🌰", "Hạt dẻ"),
        AdventureGift("🪁", "Diều giấy"),
        AdventureGift("🧸", "Gấu bông"),
        AdventureGift("🌙", "Trăng khuyết"),
        AdventureGift("⭐", "Ngôi sao"),
        AdventureGift("🎵", "Nốt nhạc"),
        AdventureGift("🍯", "Hũ mật ong"),
        AdventureGift("🪴", "Chậu cây"),
        AdventureGift("🕯️", "Nến thơm"),
        AdventureGift("👑", "Vương miện"),
    )

    /** Sao theo số câu đúng: đúng hết 3 sao, sai một 2 sao, đủ qua 1 sao, chưa qua 0. */
    fun stars(correct: Int, total: Int): Int = when {
        correct >= total -> 3
        correct == total - 1 -> 2
        correct >= PASS -> 1
        else -> 0
    }

    /** Quà khi qua lần đầu chặng [stage] (đếm từ 0); null nếu chặng này không có quà. */
    fun giftFor(stage: Int): AdventureGift? =
        if ((stage + 1) % STAGES_PER_GIFT == 0) GIFTS.getOrNull((stage + 1) / STAGES_PER_GIFT - 1) else null

    fun biome(stage: Int): AdventureBiome {
        val all = AdventureBiome.entries
        return all[(stage.coerceAtLeast(0) / STAGES_PER_BIOME) % all.size]
    }
}

/** Tiến độ: [stars] là số sao của từng chặng đã qua (theo thứ tự); [newToday] chặng mới đã qua trong ngày [day]. */
data class AdventureProgress(val stars: List<Int> = emptyList(), val day: Long = 0, val newToday: Int = 0) {
    val cleared: Int get() = stars.size
    val totalStars: Int get() = stars.sum()
    val gifts: List<AdventureGift> get() = AdventureRules.GIFTS.take(cleared / AdventureRules.STAGES_PER_GIFT)

    fun newLeft(today: Long): Int = AdventureRules.DAILY_NEW - if (day == today) newToday else 0

    /** Ghi kết quả chặng [stage] với [earned] sao. Chặng mới chỉ ghi khi còn lượt trong ngày; chặng cũ giữ sao cao nhất. */
    fun record(stage: Int, earned: Int, today: Long): AdventureProgress {
        if (earned <= 0) return this
        return when {
            stage < cleared -> copy(stars = stars.toMutableList().also { it[stage] = maxOf(it[stage], earned) })
            stage == cleared && newLeft(today) > 0 ->
                AdventureProgress(stars + earned, today, (if (day == today) newToday else 0) + 1)
            else -> this
        }
    }

    fun encodeStars(): String = stars.joinToString(",")

    companion object {
        fun decodeStars(text: String?): List<Int> =
            text.orEmpty().split(',').mapNotNull { it.trim().toIntOrNull()?.coerceIn(1, 3) }
    }
}

/** Một lượt chơi chặng: trả lời lần lượt từng câu. */
class AdventureStage(val questions: List<AdventureQuestion>) {
    var index = 0
        private set
    /** Ô vừa chọn của câu hiện tại; null khi chưa chọn. */
    var chosen: Int? = null
        private set
    val results = mutableListOf<Boolean>()

    val finished: Boolean get() = index >= questions.size
    val question: AdventureQuestion get() = questions[index.coerceAtMost(questions.size - 1)]
    val correct: Int get() = results.count { it }
    val passed: Boolean get() = correct >= AdventureRules.PASS
    val stars: Int get() = AdventureRules.stars(correct, questions.size)

    /** Chọn ô; trả về đúng/sai, hoặc null nếu câu này đã chọn rồi. */
    fun choose(option: Int): Boolean? {
        if (finished || chosen != null) return null
        chosen = option
        val ok = option == question.answer
        results += ok
        return ok
    }

    fun next() {
        if (chosen == null) return
        index++
        chosen = null
    }
}

object AdventureQuestions {
    /** Dựng câu hỏi cho [words] (theo thứ tự), xoay vòng các loại câu; từ nhiễu lấy trong [pool]. */
    fun build(words: List<Word>, pool: List<Word>, random: Random): List<AdventureQuestion> {
        val base = RainQuestions.build(words, pool, random)
        val offset = random.nextInt(3)
        return base.mapIndexedNotNull { i, q ->
            val word = words.firstOrNull { it.id == q.itemId } ?: return@mapIndexedNotNull null
            val kinds = buildList {
                add(AdventureKind.MEANING_TO_WORD)
                add(AdventureKind.WORD_TO_MEANING)
                if (q.readings != null) add(AdventureKind.READING)
            }
            when (kinds[(i + offset) % kinds.size]) {
                AdventureKind.MEANING_TO_WORD ->
                    AdventureQuestion(q.itemId, AdventureKind.MEANING_TO_WORD, q.meaning, q.options, q.answer, q.word, q.fullMeaning)
                AdventureKind.READING ->
                    AdventureQuestion(q.itemId, AdventureKind.READING, q.plain, q.readings!!, q.readingAnswer, q.word, q.fullMeaning)
                AdventureKind.WORD_TO_MEANING -> {
                    val own = q.meaning
                    val others = pool.asSequence()
                        .filter { !QuizGenerator.sameMeaning(word, it) }
                        .map { RainQuestions.shortMeaning(it.meaningVi) }
                        .filter { it != own }
                        .distinct()
                        .toList()
                        .shuffled(random)
                        .take(RainQuestions.OPTIONS - 1)
                    if (others.size < RainQuestions.OPTIONS - 1) {
                        AdventureQuestion(q.itemId, AdventureKind.MEANING_TO_WORD, q.meaning, q.options, q.answer, q.word, q.fullMeaning)
                    } else {
                        val answer = random.nextInt(RainQuestions.OPTIONS)
                        val options = others.toMutableList().apply { add(answer, own) }
                        AdventureQuestion(q.itemId, AdventureKind.WORD_TO_MEANING, q.plain, options, answer, q.word, q.fullMeaning)
                    }
                }
            }
        }
    }
}
