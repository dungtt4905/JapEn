package com.funnylanguage.app.domain

import kotlin.math.min
import kotlin.random.Random

/**
 * Trò "Chữ rơi": nghĩa tiếng Việt rơi từ trên xuống với tốc độ không đổi, người chơi chạm vào từ đúng trong
 * bốn từ ở đáy trước khi nghĩa chạm đất. Chạm sai hoặc để rơi chạm đất thì mất một tim.
 * Từ tiếng Nhật có kanji: chọn đúng chữ thì nghĩa dừng lại và hỏi tiếp cách đọc (sai chỉ mất chuỗi, không mất tim).
 * Ngữ pháp: câu có chỗ trống rơi xuống; mẫu tiếng Nhật chọn đúng thì hỏi tiếp cách nối.
 */

/**
 * Một lượt rơi: [meaning] là nghĩa ngắn rơi xuống, [options] là bốn từ (cú pháp furigana) để chọn.
 * [readings] là bốn lựa chọn của bước hai: cách đọc (kana) của từ, hoặc cách nối của mẫu ngữ pháp; null là không có.
 * [sentence] là câu ngữ pháp: [meaning] là câu có chỗ trống, [title] là tên mẫu (tiếng Anh không có).
 */
data class RainQuestion(
    val itemId: String,
    val meaning: String,
    val fullMeaning: String,
    val options: List<String>,
    val answer: Int,
    val readings: List<String>? = null,
    val readingAnswer: Int = 0,
    val sentence: Boolean = false,
    val title: String? = null,
    val label: String? = null,
    /** Có giải thích (TOEIC Part 5) thì trả lời xong đứng yên, chờ người chơi bấm sang câu. */
    val explanation: Part5Explanation? = null,
) {
    val held: Boolean get() = explanation != null
    val word: String get() = options[answer]
    /** Câu đã điền đáp án. */
    val filled: String get() = meaning.replace(RainGrammar.BLANK) { word }
    val fallTime: Float
        get() = when {
            held -> RainRules.PART5_FALL_TIME
            sentence -> RainRules.SENTENCE_FALL_TIME
            else -> RainRules.FALL_TIME
        }
    val plain: String get() = Furigana.plain(word)
    val reading: String? get() = readings?.get(readingAnswer)
}

enum class RainPhase {
    /** Nghĩa đang rơi, chờ chọn chữ. */
    FALLING,
    /** Đã chọn đúng chữ, nghĩa dừng lại, chờ chọn cách đọc. */
    READING,
    /** Vừa xong lượt: hiện đáp án một lúc. */
    REVEAL,
    OVER,
}

sealed interface RainEvent {
    data object Correct : RainEvent
    data object Wrong : RainEvent
    /** Nghĩa rơi chạm đất mà chưa chọn. */
    data object Missed : RainEvent
    data object ReadingCorrect : RainEvent
    data object ReadingWrong : RainEvent
    data object Next : RainEvent
    data object Over : RainEvent
}

object RainRules {
    const val HEARTS = 3
    /** Thời gian một nghĩa rơi từ đỉnh tới đáy (giây); không đổi suốt trò. */
    const val FALL_TIME = 7f
    /** Câu ngữ pháp rơi chậm hơn cho kịp đọc. */
    const val SENTENCE_FALL_TIME = 12f
    /** Câu Part 5: cỡ thời gian cho một câu khi thi thật. */
    const val PART5_FALL_TIME = 20f
    const val BASE_POINTS = 10
    /** Điểm thưởng tối đa khi chọn ngay lúc vừa rơi; giảm dần theo độ rơi. */
    const val QUICK_BONUS = 10
    /** Điểm cho cách đọc đúng (trước khi nhân). */
    const val READING_POINTS = 10
    const val MAX_MULTIPLIER = 5
    const val SHOW_CORRECT = 0.6f
    const val SHOW_WRONG = 1.4f
    /** Cách đọc sai: để lâu hơn chút cho kịp nhìn cách đọc đúng. */
    const val SHOW_READING_WRONG = 1.8f

    fun multiplier(combo: Int): Int = min(1 + combo / 3, MAX_MULTIPLIER)

    /** Điểm khi chọn đúng ở độ rơi [fall] (0 = đỉnh, 1 = đáy) với [combo] câu đúng liền trước. */
    fun points(fall: Float, combo: Int): Int =
        (BASE_POINTS + (QUICK_BONUS * (1f - fall)).toInt()) * multiplier(combo)
}

class RainGame(private val questions: List<RainQuestion>, private val random: Random = Random.Default) {
    var phase = if (questions.isEmpty()) RainPhase.OVER else RainPhase.FALLING
        private set
    var index = 0
        private set
    val question: RainQuestion get() = questions[index % questions.size]

    /** Độ rơi của nghĩa hiện tại: 0 ở đỉnh, 1 chạm đáy. */
    var fall = 0f
        private set
    /** Vị trí ngang của nghĩa đang rơi (0..1), đổi mỗi lượt cho đỡ đơn điệu. */
    var lane = 0.5f
        private set
    var hearts = RainRules.HEARTS
        private set
    var points = 0
        private set
    var combo = 0
        private set
    var bestCombo = 0
        private set
    /** Ô chữ vừa chọn; null khi để rơi chạm đất. */
    var chosen: Int? = null
        private set
    /** Ô cách đọc vừa chọn. */
    var readingChosen: Int? = null
        private set
    /** Lượt này đã sang bước hỏi cách đọc (kể cả lúc hiện đáp án sau đó). */
    val askedReading: Boolean get() = readingChosen != null || phase == RainPhase.READING
    /** Kết quả lượt vừa xong: đúng cả chữ lẫn cách đọc. */
    var success = false
        private set
    /** Điểm của lượt vừa đúng, để hiện "+n". */
    var gained = 0
        private set
    val answers = mutableListOf<Pair<RainQuestion, Boolean>>()

    private var reveal = 0f

    init {
        lane = nextLane()
    }

    fun update(dt: Float): List<RainEvent> {
        when (phase) {
            RainPhase.FALLING -> {
                fall = (fall + dt / question.fallTime).coerceAtMost(1f)
                if (fall >= 1f) {
                    chosen = null
                    miss()
                    return listOf(RainEvent.Missed)
                }
            }
            RainPhase.REVEAL -> if (!question.held) {
                reveal -= dt
                if (reveal <= 0f) return advance()
            }
            RainPhase.READING, RainPhase.OVER -> Unit
        }
        return emptyList()
    }

    /** Sang câu sau khi đang đứng yên ở câu có giải thích. */
    fun proceed(): RainEvent? = if (phase == RainPhase.REVEAL && question.held) advance().single() else null

    /** Chạm ô [option]: ô chữ khi nghĩa đang rơi, ô cách đọc khi đang hỏi cách đọc. */
    fun choose(option: Int): RainEvent? = when (phase) {
        RainPhase.FALLING -> chooseWord(option)
        RainPhase.READING -> chooseReading(option)
        else -> null
    }

    private fun chooseWord(option: Int): RainEvent {
        chosen = option
        if (option != question.answer) {
            miss()
            return RainEvent.Wrong
        }
        gained = RainRules.points(fall, combo)
        points += gained
        combo++
        bestCombo = maxOf(bestCombo, combo)
        if (question.readings != null) {
            phase = RainPhase.READING
        } else {
            finish(true, RainRules.SHOW_CORRECT)
        }
        return RainEvent.Correct
    }

    private fun chooseReading(option: Int): RainEvent {
        readingChosen = option
        return if (option == question.readingAnswer) {
            val bonus = RainRules.READING_POINTS * RainRules.multiplier(combo)
            points += bonus
            gained += bonus
            finish(true, RainRules.SHOW_CORRECT)
            RainEvent.ReadingCorrect
        } else {
            combo = 0
            finish(false, RainRules.SHOW_READING_WRONG)
            RainEvent.ReadingWrong
        }
    }

    private fun miss() {
        gained = 0
        hearts--
        combo = 0
        finish(false, RainRules.SHOW_WRONG)
    }

    private fun finish(ok: Boolean, show: Float) {
        success = ok
        answers += question to ok
        phase = RainPhase.REVEAL
        reveal = show
    }

    private fun advance(): List<RainEvent> {
        if (hearts <= 0) {
            phase = RainPhase.OVER
            return listOf(RainEvent.Over)
        }
        index++
        fall = 0f
        chosen = null
        readingChosen = null
        success = false
        lane = nextLane()
        phase = RainPhase.FALLING
        return listOf(RainEvent.Next)
    }

    private fun nextLane(): Float = 0.25f + random.nextFloat() * 0.5f
}

/**
 * Thứ tự một ván: mục đã học (xáo trộn) trước, hết thì tới mục chưa học; cứ hai từ thì một câu ngữ pháp.
 * Lượt chỉ được dựng khi rơi tới, vì số mục chưa học có thể lên hàng nghìn.
 */
class RainSource(
    private val learned: List<(Random) -> RainQuestion> = emptyList(),
    private val fresh: List<(Random) -> RainQuestion> = emptyList(),
    private val later: List<(Random) -> RainQuestion> = emptyList(),
) {
    fun order(random: Random) = learned.shuffled(random) + fresh.shuffled(random) + later.shuffled(random)
}

class RainDeck(private val words: RainSource, private val grammar: RainSource = RainSource()) {
    fun deal(random: Random = Random.Default): List<RainQuestion> {
        val items = mix(words.order(random), grammar.order(random))
        return object : AbstractList<RainQuestion>() {
            private val built = HashMap<Int, RainQuestion>()
            override val size = items.size
            override fun get(index: Int) = built.getOrPut(index) { items[index](random) }
        }
    }

    private fun <T> mix(words: List<T>, grammar: List<T>): List<T> = buildList {
        var w = 0
        var g = 0
        while (w < words.size || g < grammar.size) {
            repeat(WORDS_PER_GRAMMAR) { if (w < words.size) add(words[w++]) }
            if (g < grammar.size) add(grammar[g++])
        }
    }

    private companion object {
        const val WORDS_PER_GRAMMAR = 2
    }
}

/** Câu ngữ pháp rơi: câu điền chỗ trống có sẵn trong nội dung, bốn lựa chọn xáo lại. */
object RainGrammar {
    val BLANK = Regex("＿+|_{2,}")

    fun question(
        itemId: String,
        prompt: String,
        options: List<String>,
        answer: Int,
        explanation: String,
        random: Random,
        title: String? = null,
        connection: String? = null,
    ): RainQuestion {
        val shuffled = options.shuffled(random)
        val second = connection?.let { RainConnections.choices(it, random) }
        return RainQuestion(
            itemId = itemId,
            meaning = prompt,
            fullMeaning = explanation,
            options = shuffled,
            answer = shuffled.indexOf(options[answer]),
            readings = second?.first,
            readingAnswer = second?.second ?: 0,
            sentence = true,
            title = title,
        )
    }
}

/**
 * Câu hỏi cách nối của mẫu tiếng Nhật: "trước mẫu này là dạng nào?". Phương án sai chỉ dùng những dạng mà
 * quy tắc nối không nhắc tới ở đâu cả, để không có hai đáp án cùng đúng. Quy tắc quá phức tạp thì không hỏi.
 */
object RainConnections {
    private enum class Kind { N, NA, RU, TA, TE, NAI, STEM, I, VOL, BA }

    /** Thể thường gồm cả những dạng này. */
    private val plain = setOf(Kind.RU, Kind.TA, Kind.NAI, Kind.I)

    /** [kinds]: quy tắc nhắc tới một trong số này thì dạng không được làm phương án sai. */
    private class Form(val label: String, val kinds: Set<Kind>, vararg val aliases: String)

    private val forms = listOf(
        Form("N", setOf(Kind.N), "N"),
        Form("N + の", setOf(Kind.N), "N + の", "Nの"),
        Form("V-る", setOf(Kind.RU), "V-る", "V辞書形"),
        Form("V-た", setOf(Kind.TA), "V-た", "Vた形"),
        Form("V-て", setOf(Kind.TE), "V-て", "Vて形"),
        Form("V-ている", setOf(Kind.TE, Kind.RU), "V-ている", "Vている形"),
        Form("V-ない", setOf(Kind.NAI), "V-ない", "Vない形"),
        Form("V-ます (bỏ ます)", setOf(Kind.STEM), "V-ます", "Vます形"),
        Form("Aい", setOf(Kind.I), "Aい"),
        Form("Aな", setOf(Kind.NA), "Aな"),
        Form("Aな + な", setOf(Kind.NA), "Aな + な", "Aなな"),
        Form("Thể thường", plain + Kind.N + Kind.NA, "Thể thường", "Thể thông thường", "V thể thường", "V普通形"),
        Form("V-(よ)う", setOf(Kind.VOL), "V-(よ)う", "V意向形"),
        Form("V-ば", setOf(Kind.BA), "V-ば"),
    )
    private const val PLAIN = "Thể thường"
    private const val NAI_STEM = "V-ない (bỏ ない)"
    private const val MAX_FORMS = 3

    /** Bốn phương án "dạng + ～" và vị trí đáp án đúng; null khi không hỏi được. */
    fun choices(connection: String, random: Random): Pair<List<String>, Int>? {
        val text = Furigana.plain(connection)
        val correct = parse(text) ?: return null
        val used = mentioned(text)
        val free = forms.filter { form -> form.kinds.none { it in used } }
        val wrong = combinations(free, correct.size).filter(::sensible).shuffled(random).take(RainQuestions.OPTIONS - 1)
        if (wrong.size < RainQuestions.OPTIONS - 1) return null
        val answer = random.nextInt(RainQuestions.OPTIONS)
        val options = wrong.map { combo -> label(combo.map { it.label }) }.toMutableList()
        options.add(answer, label(correct))
        return options to answer
    }

    private fun label(parts: List<String>) = parts.joinToString(" / ") + " + ～"

    /** Không ghép hai dạng trùng nhau, như "N / N + の" hay "Thể thường / V-る". */
    private fun sensible(combo: List<Form>): Boolean {
        if (combo.count { it.label == "N" || it.label == "N + の" } > 1) return false
        if (combo.count { Kind.NA in it.kinds && it.label != PLAIN } > 1) return false
        return combo.none { it.label == PLAIN } || combo.none { form -> form.label != PLAIN && form.kinds.any { it in plain } }
    }

    /** Các dạng đứng trước mẫu, xếp theo thứ tự của [forms]. */
    private fun parse(text: String): List<String>? {
        val segments = text.replace("V-(よ)う", "V意向形")
            .replace(Regex("""\([^)]*\)|（[^）]*）"""), "")
            .replace(Regex("""[ \t]+"""), " ")
            .split(';', '｜').map { it.trim() }
        val found = HashSet<Int>()
        for (part in segments.first().split('/', '・').map { it.trim() }.filter { it.isNotEmpty() }) {
            val match = forms.indices.flatMap { i -> forms[i].aliases.map { i to it } }
                .filter { (_, alias) -> part == alias || part.startsWith("$alias + ") }
                .maxByOrNull { it.second.length }
            when {
                match != null -> found += match.first
                // Vế bắt đầu bằng kana là biến thể của chính mẫu ("に基づく + N"), không phải dạng đứng trước.
                found.isNotEmpty() && part.first() in 'ぁ'..'ヿ' -> Unit
                else -> return null
            }
        }
        // Vế sau thường bổ sung riêng danh từ: "...; N + の + ついでに".
        if (segments.drop(1).any { it.startsWith("N + の + ") }) found += forms.indexOfFirst { it.label == "N + の" }
        if (found.isEmpty() || found.size > MAX_FORMS) return null
        val naiStem = "bỏ ない" in text
        return found.sorted().map { if (naiStem && forms[it].label == "V-ない") NAI_STEM else forms[it].label }
    }

    /** Mọi dạng quy tắc nhắc tới, kể cả ngoại lệ và vế sau. */
    private fun mentioned(text: String): Set<Kind> = buildSet {
        fun has(vararg marks: String) = marks.any { text.contains(it, ignoreCase = true) }
        if (has("N")) add(Kind.N)
        if (has("Aな")) add(Kind.NA)
        if (has("V-る", "辞書")) add(Kind.RU)
        if (has("V-た", "Vた")) add(Kind.TA)
        if (has("V-て", "Vて")) add(Kind.TE)
        if (has("V-ない", "Vない")) add(Kind.NAI)
        if (has("V-ます", "Vます")) add(Kind.STEM)
        if (has("Aい", "Aく", "Aけ")) add(Kind.I)
        if (has("意向", "(よ)う")) add(Kind.VOL)
        if (has("V-ば", "条件")) add(Kind.BA)
        if (has("thể thường", "thông thường", "普通形")) addAll(plain + Kind.N + Kind.NA)
        // "V" đứng một mình: mọi dạng động từ.
        if (Regex("""V(?=\s|・|/|$)""").containsMatchIn(text)) {
            addAll(listOf(Kind.RU, Kind.TA, Kind.TE, Kind.NAI, Kind.STEM, Kind.VOL, Kind.BA))
        }
    }

    private fun <T> combinations(items: List<T>, size: Int): List<List<T>> =
        if (size == 0) listOf(emptyList())
        else items.indices.flatMap { i -> combinations(items.drop(i + 1), size - 1).map { listOf(items[i]) + it } }
}

/** Dựng lượt rơi: nghĩa ngắn của từ, ba từ nhiễu khác nghĩa, ưu tiên cùng từ loại. */
object RainQuestions {
    const val OPTIONS = 4
    const val MAX_MEANING = 40

    /** Nghĩa ngắn để rơi: bỏ phần trong ngoặc, lấy tối đa hai nghĩa đầu. */
    fun shortMeaning(meaning: String): String {
        val senses = meaning.replace(Regex("""\([^)]*\)|（[^）]*）"""), "")
            .split(',', ';', '/').map { it.trim() }.filter { it.isNotEmpty() }
        val text = senses.take(2).joinToString(", ").ifEmpty { meaning.trim() }
        return if (text.length <= MAX_MEANING) text else text.take(MAX_MEANING - 1).trimEnd() + "…"
    }

    /** [words] đã xếp theo thứ tự muốn hỏi; [pool] là nơi lấy từ nhiễu. */
    fun build(words: List<Word>, pool: List<Word>, random: Random): List<RainQuestion> {
        val poolKana = pool.mapNotNull { it.kana }.distinct()
        return words.mapNotNull { word ->
            val candidates = pool.filter { !QuizGenerator.sameMeaning(word, it) && it.headword != word.headword }
            val samePos = candidates.filter { it.posGroup == word.posGroup }.shuffled(random)
            val others = candidates.filter { it.pos != word.pos }.shuffled(random)
            val distractors = (samePos + others).distinctBy { it.headword }.take(OPTIONS - 1)
            if (distractors.size < OPTIONS - 1) return@mapNotNull null
            val answer = random.nextInt(OPTIONS)
            val options = distractors.map { it.ruby }.toMutableList().apply { add(answer, word.ruby) }
            val kana = word.kana
            val wrongReadings = if (kana != null && Furigana.hasKanji(word.headword)) {
                // Tiếng Trung: hỏi đúng thanh (cùng âm, khác dấu thanh).
                val wrong = if (word.area == Area.ZH) Pinyin.toneVariants(kana, random).take(OPTIONS - 1)
                else RainReadings.distractors(word.headword, kana, poolKana, random)
                wrong.takeIf { it.size == OPTIONS - 1 }
            } else {
                null
            }
            val readingAnswer = random.nextInt(OPTIONS)
            RainQuestion(
                itemId = word.id,
                meaning = shortMeaning(word.meaningVi),
                fullMeaning = word.meaningVi,
                options = options,
                answer = answer,
                readings = wrongReadings?.toMutableList()?.apply { add(readingAnswer, kana!!) },
                readingAnswer = readingAnswer,
            )
        }
    }
}

/**
 * Cách đọc sai mà trông giống thật: đổi âm đục/trong (さ↔ざ), thêm bớt trường âm (こう↔こ, けい↔け),
 * thêm bớt âm ngắt っ, đổi ゃゅょ. Chỉ đổi phần ứng với kanji, giữ nguyên okurigana (固[かた]まる).
 */
object RainReadings {
    private val voicing = listOf(
        "かが", "きぎ", "くぐ", "けげ", "こご", "さざ", "しじ", "すず", "せぜ", "そぞ",
        "ただ", "ちぢ", "つづ", "てで", "とど", "はばぱ", "ひびぴ", "ふぶぷ", "へべぺ", "ほぼぽ",
    )
    private val voiceAlternatives: Map<Char, List<Char>> = buildMap {
        for (group in voicing) for (c in group) put(c, group.filter { it != c }.toList())
    }
    private const val O_ROW = "おこそとのほもよろごぞどぼぽょ"
    private const val U_LONG = "ゅくすつふむゆるぐずづぶぷう"
    private const val E_ROW = "えけせてねへめれげぜでべぺ"
    private const val GEMINATE_BEFORE = "かきくけこさしすせそたちつてとぱぴぷぺぽ"
    private const val SMALL_Y = "ゃゅょ"
    private const val SMALL = "ゃゅょっぁぃぅぇぉ"

    fun distractors(headword: String, kana: String, poolKana: List<String>, random: Random): List<String> {
        val prefix = commonPrefix(headword, kana)
        val suffix = commonSuffix(headword.drop(prefix), kana.drop(prefix))
        val core = kana.substring(prefix, kana.length - suffix)
        val wrap = { mid: String -> kana.take(prefix) + mid + kana.takeLast(suffix) }

        val single = mutations(core).filter { valid(it) && it != core }.distinct()
        val picked = single.shuffled(random).take(WRONG).toMutableList()
        if (picked.size < WRONG) {
            val double = single.flatMap { mutations(it) }.filter { valid(it) && it != core && it !in picked }.distinct()
            picked += double.shuffled(random).take(WRONG - picked.size)
        }
        val result = picked.map(wrap).filter { it != kana }.distinct().take(WRONG).toMutableList()
        if (result.size < WRONG) {
            // Thiếu thì mượn cách đọc của từ khác có độ dài gần bằng.
            result += poolKana.filter { it != kana && it !in result && kotlin.math.abs(it.length - kana.length) <= 1 }
                .shuffled(random).take(WRONG - result.size)
        }
        return result.take(WRONG)
    }

    private const val WRONG = 3

    /** Mọi cách đổi một chỗ của [s]. */
    fun mutations(s: String): List<String> = buildList {
        for (i in s.indices) {
            val c = s[i]
            voiceAlternatives[c]?.forEach { add(s.replaceRange(i, i + 1, it.toString())) }
            val next = s.getOrNull(i + 1)
            // Trường âm う sau hàng o / ゅ.
            if (c in O_ROW || c in U_LONG) {
                if (next == 'う') add(s.removeRange(i + 1, i + 2)) else if (c != 'う') add(s.substring(0, i + 1) + "う" + s.substring(i + 1))
            }
            // Trường âm い sau hàng e.
            if (c in E_ROW) {
                if (next == 'い') add(s.removeRange(i + 1, i + 2)) else add(s.substring(0, i + 1) + "い" + s.substring(i + 1))
            }
            if (c == 'っ') add(s.removeRange(i, i + 1))
            if (i > 0 && c in GEMINATE_BEFORE && s[i - 1] != 'っ' && s[i - 1] != 'ん') {
                add(s.substring(0, i) + "っ" + s.substring(i))
            }
            if (c in SMALL_Y) SMALL_Y.filter { it != c }.forEach { add(s.replaceRange(i, i + 1, it.toString())) }
        }
    }

    private fun valid(s: String): Boolean =
        s.isNotEmpty() && s.first() !in SMALL && s.first() != 'ん' && s.last() != 'っ' && "っっ" !in s

    private fun commonPrefix(a: String, b: String): Int {
        var n = 0
        while (n < a.length && n < b.length && a[n] == b[n]) n++
        return n
    }

    private fun commonSuffix(a: String, b: String): Int {
        var n = 0
        while (n < a.length && n < b.length && a[a.length - 1 - n] == b[b.length - 1 - n]) n++
        return n
    }
}
