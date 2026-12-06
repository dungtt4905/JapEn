package com.funnylanguage.app.domain

import kotlin.random.Random

/**
 * Pinyin có dấu thanh (xuéshēng, māma). Dùng để tạo đáp án nhiễu cùng âm khác thanh cho câu "chọn cách đọc"
 * của khu tiếng Trung: người mới hay nhớ đúng âm nhưng sai thanh.
 */
object Pinyin {
    /** Mỗi nguyên âm và bốn dạng có dấu thanh 1–4. */
    private val MARKS = mapOf(
        'a' to "āáǎà", 'e' to "ēéěè", 'i' to "īíǐì", 'o' to "ōóǒò", 'u' to "ūúǔù", 'ü' to "ǖǘǚǜ",
    )
    private val BASE: Map<Char, Pair<Char, Int>> = buildMap {
        MARKS.forEach { (vowel, marked) -> marked.forEachIndexed { i, c -> put(c, vowel to i + 1) } }
    }

    /** Thanh của chữ cái có dấu (1–4); null với chữ không dấu. */
    fun toneOf(char: Char): Int? = BASE[char.lowercaseChar()]?.second

    /** Bỏ dấu thanh, giữ ü. */
    fun bare(text: String): String = text.map { BASE[it]?.first ?: it }.joinToString("")

    /** Đặt dấu [tone] (1–4) lên nguyên âm ở [index]; tone 0 là bỏ dấu (thanh nhẹ). */
    private fun mark(text: String, index: Int, tone: Int): String {
        val base = BASE[text[index]]?.first ?: text[index]
        val replaced = if (tone == 0) base else MARKS.getValue(base)[tone - 1]
        return text.substring(0, index) + replaced + text.substring(index + 1)
    }

    /**
     * Vị trí đặt dấu trong một âm tiết không dấu: a hoặc e trước; "ou" đặt ở o; còn lại là nguyên âm cuối.
     * Null khi không có nguyên âm.
     */
    fun markIndex(syllable: String): Int? {
        val lower = syllable.lowercase()
        lower.indexOfFirst { it == 'a' || it == 'e' }.takeIf { it >= 0 }?.let { return it }
        lower.indexOf("ou").takeIf { it >= 0 }?.let { return it }
        return lower.indexOfLast { it in "iouü" }.takeIf { it >= 0 }
    }

    /**
     * Các cách ghi cùng âm nhưng khác thanh, không gồm chính [pinyin]. Đổi thanh của một hoặc hai âm tiết có dấu;
     * từ chỉ có thanh nhẹ (de, ma) thì thêm dấu vào âm tiết đó.
     */
    fun toneVariants(pinyin: String, random: Random): List<String> {
        val marked = pinyin.indices.filter { BASE[pinyin[it]] != null }
        val results = LinkedHashSet<String>()
        if (marked.isEmpty()) {
            val at = markIndex(pinyin) ?: return emptyList()
            (1..4).shuffled(random).forEach { results += mark(pinyin, at, it) }
            return results.toList()
        }
        // Đổi một âm tiết trước (gần đáp án nhất), rồi mới đổi hai âm tiết.
        for (at in marked.shuffled(random)) {
            val tone = BASE.getValue(pinyin[at]).second
            (1..4).filter { it != tone }.shuffled(random).forEach { results += mark(pinyin, at, it) }
        }
        if (marked.size >= 2) {
            val pairs = marked.flatMap { a -> marked.filter { it > a }.map { a to it } }.shuffled(random)
            for ((a, b) in pairs) {
                val first = (1..4).filter { it != BASE.getValue(pinyin[a]).second }.random(random)
                val second = (1..4).filter { it != BASE.getValue(pinyin[b]).second }.random(random)
                results += mark(mark(pinyin, a, first), b, second)
            }
        }
        results -= pinyin
        // Xáo nhưng giữ biến thể đổi một âm tiết lên trước.
        val single = results.filter { variant -> variant.indices.count { variant[it] != pinyin[it] } == 1 }.shuffled(random)
        return single + results.filter { it !in single }.shuffled(random)
    }
}
