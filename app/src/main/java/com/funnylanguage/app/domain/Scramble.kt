package com.funnylanguage.app.domain

import kotlin.random.Random

/** Câu ví dụ dùng trong trò xếp câu. [itemId] là từ hay mẫu ngữ pháp có câu này. */
data class ScrambleSource(
    val itemId: String,
    val text: String,
    val translation: String,
    val target: String,
    val language: SpeechLanguage,
)

/** Câu đã cắt thành cụm theo đúng thứ tự (cú pháp furigana), [tail] là dấu kết câu đứng cố định. */
data class ChunkedSentence(val source: ScrambleSource, val chunks: List<String>, val tail: String)

data class ScramblePiece(val id: Int, val text: String)

data class ScramblePuzzle(
    val sentence: ChunkedSentence,
    /** Các cụm đúng thứ tự; số ô bằng số cụm. */
    val answer: List<String>,
    /** Đã xáo, gồm cả cụm mồi không thuộc câu. */
    val pieces: List<ScramblePiece>,
    /** Câu vàng: chỉ được kiểm tra một lần, không gợi ý, điểm gấp ba. */
    val golden: Boolean,
    /** Hiện sẵn bản dịch; tắt thì phải đổi giờ để xem. */
    val showTranslation: Boolean,
)

/** Cắt câu thành cụm có nghĩa (văn tiết tiếng Nhật, nhóm từ tiếng Anh) mà không cần từ điển. */
object SentenceChunks {
    const val MIN_CHUNKS = 3
    private const val ENDINGS = "。．.！？!?"
    private val PARTICLES = listOf(
        "から", "まで", "より", "には", "では", "とは", "にも", "でも", "とも", "を", "は", "が", "に", "で", "へ", "も", "と", "や",
    )
    private val LINKS = setOf("く", "て", "で", "に", "と")
    private val unitPattern = Regex("([\\u3400-\\u9fff々]+)\\{([^{}]*)\\}|.")

    private enum class Kind { HIRAGANA, KATAKANA, KANJI, PUNCT, OTHER }

    private data class Unit(val raw: String, val plain: String, val kind: Kind, val target: Boolean)

    fun split(source: ScrambleSource): ChunkedSentence {
        val trimmed = source.text.trim()
        val tail = trimmed.takeLastWhile { it in ENDINGS }
        val body = trimmed.dropLast(tail.length).trim()
        val chunks = when (source.language) {
            SpeechLanguage.JA -> japanese(body, source.target)
            SpeechLanguage.ZH -> chinese(body, source.target)
            SpeechLanguage.EN -> english(body, source.target)
        }
        return ChunkedSentence(source, chunks, tail)
    }

    /** Gộp cặp cụm liền nhau ngắn nhất cho đến khi còn tối đa [max] cụm. */
    fun fit(chunks: List<String>, max: Int): List<String> {
        val list = chunks.toMutableList()
        val japanese = chunks.any { it.any { c -> c.code >= 0x3000 } }
        while (list.size > max) {
            val i = (0 until list.lastIndex).minBy { Furigana.plain(list[it]).length + Furigana.plain(list[it + 1]).length }
            list[i] = if (japanese) list[i] + list[i + 1] else list[i] + " " + list[i + 1]
            list.removeAt(i + 1)
        }
        return list
    }

    private fun kind(c: Char): Kind = when {
        c in 'ぁ'..'ゟ' -> Kind.HIRAGANA
        c in '゠'..'ヿ' -> Kind.KATAKANA
        c in '㐀'..'鿿' || c == '々' -> Kind.KANJI
        c in "、。！？「」（）・…，：；“”" -> Kind.PUNCT
        else -> Kind.OTHER
    }

    private fun units(text: String, target: String): List<Unit> {
        val start = if (target.isEmpty()) -1 else text.indexOf(target)
        val range = if (start < 0) IntRange.EMPTY else start until start + target.length
        return unitPattern.findAll(text).map { m ->
            val kanji = m.groups[1]?.value
            val plain = kanji ?: m.value
            Unit(m.value, plain, if (kanji != null) Kind.KANJI else kind(plain[0]), m.range.first in range)
        }.toList()
    }

    private fun japanese(text: String, target: String): List<String> {
        val units = units(text, target)
        val result = mutableListOf<MutableList<Unit>>()
        var current = mutableListOf<Unit>()
        fun flush() {
            if (current.isNotEmpty()) result += current
            current = mutableListOf()
        }
        fun plainAt(from: Int, length: Int) = units.drop(from).take(length).joinToString("") { it.plain }
        /** Độ dài trợ từ bắt đầu ở [from] và đứng cuối cụm (sau nó không còn hiragana), 0 nếu không có. */
        fun particle(from: Int): Int {
            for (p in PARTICLES) {
                if (plainAt(from, p.length) != p) continue
                if (units.drop(from).take(p.length).any { it.kind != Kind.HIRAGANA || it.target }) continue
                val next = units.getOrNull(from + p.length)
                if (next == null || next.kind != Kind.HIRAGANA || next.target) return p.length
            }
            return 0
        }

        var i = 0
        while (i < units.size) {
            val unit = units[i]
            // Đoạn đích (từ đang học, mẫu ngữ pháp) luôn đứng thành cụm riêng.
            if (unit.target && i > 0 && !units[i - 1].target) flush()
            current += unit
            val endsTarget = unit.target && (i + 1 == units.size || !units[i + 1].target)
            val content = unit.kind == Kind.KANJI || unit.kind == Kind.KATAKANA || unit.kind == Kind.OTHER || endsTarget
            if (content) {
                val next = units.getOrNull(i + 1)
                val length = if (next != null && next.kind == Kind.HIRAGANA && !next.target) particle(i + 1) else 0
                if (length > 0) {
                    current += units.subList(i + 1, i + 1 + length)
                    i += length
                }
                if (length > 0 || endsTarget) {
                    if (units.getOrNull(i + 1)?.plain == "、") current += units[++i]
                    flush()
                    i++
                    continue
                }
            }
            if (unit.plain == "、") flush()
            i++
        }
        flush()

        // Ít cụm quá thì tách cụm dài nhất: ưu tiên chỗ kana chuyển sang kanji, sau đó chỗ sau く/て/に/で/と
        // còn kana đi tiếp (赤く|なった); chọn chỗ gần giữa nhất.
        while (result.size < MIN_CHUNKS) {
            val longest = result.maxByOrNull { chunk -> chunk.sumOf { it.plain.length } } ?: break
            val kanaToKanji = (1 until longest.size).filter {
                longest[it - 1].kind == Kind.HIRAGANA && longest[it].kind in setOf(Kind.KANJI, Kind.KATAKANA)
            }
            val afterLink = (2 until longest.size).filter {
                longest[it - 1].plain in LINKS && longest[it - 2].kind == Kind.KANJI && longest[it].kind == Kind.HIRAGANA
            }
            val cuts = kanaToKanji.ifEmpty { afterLink }
            val cut = cuts.minByOrNull { kotlin.math.abs(it - longest.size / 2) } ?: break
            val index = result.indexOf(longest)
            result[index] = longest.subList(0, cut).toMutableList()
            result.add(index + 1, longest.subList(cut, longest.size).toMutableList())
        }
        return result.map { chunk -> chunk.joinToString("") { it.raw } }
    }

    /**
     * Câu tiếng Trung ghi pinyin cho từng từ (我{wǒ}是{shì}学生{xuéshēng}), nên mỗi từ có pinyin là một cụm.
     * Đoạn đích gộp thành một cụm; dấu câu đi theo cụm trước.
     */
    private fun chinese(text: String, target: String): List<String> {
        val result = mutableListOf<String>()
        var inTarget = false
        for (unit in units(text, target)) {
            val punct = unit.kind == Kind.PUNCT || unit.plain.isBlank()
            when {
                result.isEmpty() -> result += unit.raw
                punct || (unit.target && inTarget) -> result[result.lastIndex] = result.last() + unit.raw
                else -> result += unit.raw
            }
            if (!punct) inTarget = unit.target
        }
        return result.map { it.trim() }.filter { it.isNotEmpty() }
    }

    private fun english(text: String, target: String): List<String> {
        val words = text.split(' ').filter { it.isNotBlank() }
        val start = if (target.isEmpty()) -1 else text.indexOf(target)
        val end = start + target.length
        val result = mutableListOf<String>()
        var offset = 0
        var inTarget = false
        for (word in words) {
            val at = text.indexOf(word, offset)
            offset = at + word.length
            val overlaps = start >= 0 && at < end && offset > start
            if (overlaps && inTarget) result[result.lastIndex] = result.last() + " " + word else result += word
            inTarget = overlaps
        }
        return result
    }
}

/** Luật điểm, giờ và độ khó của trò xếp câu. Độ khó tăng theo số câu đã xếp đúng. */
object ScrambleRules {
    const val START_MILLIS = 90_000L
    const val MAX_MILLIS = 150_000L
    const val WRONG_MILLIS = 5_000L
    const val LISTEN_MILLIS = 4_000L
    const val TRANSLATION_MILLIS = 3_000L
    /** Sai đến lần này thì lộ đáp án và sang câu khác. */
    const val MAX_ATTEMPTS = 3
    const val MAX_MULTIPLIER = 5

    fun bonusMillis(pieces: Int, golden: Boolean): Long = 3_000L + 1_000L * pieces + if (golden) 5_000L else 0L

    fun desiredPieces(solved: Int): Int = when {
        solved < 3 -> 4
        solved < 8 -> 5
        else -> 6
    }

    fun decoys(solved: Int): Int = when {
        solved < 3 -> 0
        solved < 8 -> 1
        else -> 2
    }

    fun showsTranslation(solved: Int): Boolean = solved < 6

    /** Câu thứ 5, 10, 15... là câu vàng. */
    fun golden(index: Int): Boolean = index % 5 == 4

    /** Hệ số nhân theo số câu đúng ngay lần đầu liên tiếp trước câu này. */
    fun multiplier(combo: Int): Int = minOf(1 + combo / 2, MAX_MULTIPLIER)

    fun points(pieces: Int, combo: Int, golden: Boolean, firstTry: Boolean): Int {
        val base = 10 * pieces
        val bonus = if (firstTry) multiplier(combo) else 1
        return base * bonus * if (golden) 3 else 1
    }
}

/** Dựng câu đố: chọn câu hợp độ khó, gộp cụm, thêm cụm mồi lấy từ câu khác. */
object ScramblePuzzles {
    /** Lấy trong vài câu kế tiếp câu có số cụm gần với độ khó mong muốn nhất. */
    fun pick(queue: List<ChunkedSentence>, solved: Int, lookahead: Int = 8): Int {
        val wanted = ScrambleRules.desiredPieces(solved)
        return queue.take(lookahead).withIndex().minBy { kotlin.math.abs(it.value.chunks.size - wanted) }.index
    }

    fun build(
        sentence: ChunkedSentence,
        others: List<ChunkedSentence>,
        solved: Int,
        index: Int,
        random: Random,
    ): ScramblePuzzle {
        val golden = ScrambleRules.golden(index)
        val answer = SentenceChunks.fit(sentence.chunks, ScrambleRules.desiredPieces(solved) + if (golden) 1 else 0)
        val used = answer.map(Furigana::plain).toSet()
        val decoys = others.asSequence()
            .filter { it.source.text != sentence.source.text }
            .flatMap { it.chunks.asSequence() }
            .filter { Furigana.plain(it) !in used && it.isNotBlank() }
            .distinctBy(Furigana::plain)
            .toList()
            .shuffled(random)
            .take(ScrambleRules.decoys(solved))
        val all = (answer + decoys).mapIndexed { i, text -> ScramblePiece(i, text) }
        // Không để mảnh nằm sẵn đúng thứ tự.
        var pieces = all.shuffled(random)
        var tries = 1
        while (tries < 5 && pieces.take(answer.size).map { it.text } == answer) {
            pieces = all.shuffled(random)
            tries++
        }
        return ScramblePuzzle(sentence, answer, pieces, golden, ScrambleRules.showsTranslation(solved) && !golden)
    }
}

/** Trạng thái một câu đang xếp. [placed] là mảnh trong từng ô, [locked] là ô đã xác nhận đúng. */
data class ScrambleBoard(
    val puzzle: ScramblePuzzle,
    val placed: List<Int?> = List(puzzle.answer.size) { null },
    val locked: Set<Int> = emptySet(),
    val attempts: Int = 0,
) {
    val pool: List<ScramblePiece> get() = puzzle.pieces.filter { it.id !in placed }
    val full: Boolean get() = placed.all { it != null }

    fun piece(slot: Int): ScramblePiece? = placed[slot]?.let { id -> puzzle.pieces.first { it.id == id } }

    /** Đặt mảnh vào ô trống đầu tiên. */
    fun place(pieceId: Int): ScrambleBoard {
        val slot = placed.indexOfFirst { it == null }
        if (slot < 0 || pieceId in placed) return this
        return copy(placed = placed.toMutableList().also { it[slot] = pieceId })
    }

    /** Bỏ mảnh khỏi ô; ô đã khóa thì giữ nguyên. */
    fun remove(slot: Int): ScrambleBoard {
        if (slot in locked || placed[slot] == null) return this
        return copy(placed = placed.toMutableList().also { it[slot] = null })
    }

    private fun correctAt(slot: Int) = piece(slot)?.text?.let(Furigana::plain) == Furigana.plain(puzzle.answer[slot])

    val solved: Boolean get() = full && placed.indices.all(::correctAt)

    /** Chấm khi đã đủ ô: ô đúng được khóa, mảnh ở ô sai trả về khay. */
    fun check(): ScrambleBoard {
        val right = placed.indices.filter(::correctAt).toSet()
        return copy(
            placed = placed.mapIndexed { i, id -> if (i in right) id else null },
            locked = right,
            attempts = attempts + 1,
        )
    }

    /** Đặt sẵn mảnh đúng vào ô đầu tiên chưa khóa (gợi ý). */
    fun revealNext(): ScrambleBoard {
        val slot = placed.indices.firstOrNull { it !in locked } ?: return this
        val wanted = Furigana.plain(puzzle.answer[slot])
        val lockedIds = locked.mapNotNull { placed[it] }.toSet()
        val piece = puzzle.pieces.firstOrNull { Furigana.plain(it.text) == wanted && it.id !in lockedIds } ?: return this
        val cleared = placed.map { if (it == piece.id) null else it }.toMutableList()
        cleared[slot] = piece.id
        return copy(placed = cleared, locked = locked + slot)
    }
}
