package com.funnylanguage.app.domain

/** Một đoạn chữ; [reading] khác null khi đoạn đó có furigana. */
data class RubySegment(val base: String, val reading: String? = null)

/** Furigana ghi dạng 漢字{かんじ}: cách đọc áp cho cụm kanji liền ngay trước dấu {. */
object Furigana {
    private const val KANJI_CLASS = "[\\u3400-\\u9fff々]"
    private val kanjiRun = Regex("$KANJI_CLASS+")
    private val annotated = Regex("($KANJI_CLASS+)\\{([^{}]*)\\}")

    fun hasKanji(text: String): Boolean = text.any { it in '㐀'..'鿿' || it == '々' }

    fun parse(text: String): List<RubySegment> {
        val segments = mutableListOf<RubySegment>()
        var last = 0
        for (match in annotated.findAll(text)) {
            if (match.range.first > last) segments += RubySegment(text.substring(last, match.range.first))
            segments += RubySegment(match.groupValues[1], match.groupValues[2])
            last = match.range.last + 1
        }
        if (last < text.length) segments += RubySegment(text.substring(last))
        return segments
    }

    /** Văn bản thuần: bỏ phần đọc và mọi dấu { }. */
    fun plain(text: String): String = parse(text).joinToString("") { it.base }.replace("{", "").replace("}", "")

    /** Chữ đưa cho bộ đọc: kanji có furigana thay bằng cách đọc để không bị đọc sai. */
    fun spoken(text: String): String =
        parse(text).joinToString("") { it.reading ?: it.base }.replace("{", "").replace("}", "")

    /**
     * Chữ đưa cho bộ đọc theo ngôn ngữ: tiếng Nhật dùng cách đọc furigana; tiếng Trung và tiếng Anh giữ chữ gốc
     * (đưa pinyin cho bộ đọc tiếng Trung sẽ bị đọc từng chữ cái, sai thanh điệu).
     */
    fun spokenFor(text: String, language: SpeechLanguage): String =
        if (language == SpeechLanguage.JA) spoken(text) else plain(text)

    /** Ghép furigana cho từ đầu mục, tách phần kana đi kèm: (引っ掛かる, ひっかかる) → 引{ひ}っ掛{か}かる. */
    fun annotate(word: String, kana: String): String {
        val runs = kanjiRun.findAll(word).toList()
        if (runs.isEmpty()) return word
        val pattern = StringBuilder("^")
        var last = 0
        for (run in runs) {
            pattern.append(Regex.escape(word.substring(last, run.range.first))).append("(.+?)")
            last = run.range.last + 1
        }
        pattern.append(Regex.escape(word.substring(last))).append('$')
        val readings = Regex(pattern.toString()).find(kana) ?: return "$word{$kana}"
        val result = StringBuilder()
        last = 0
        runs.forEachIndexed { i, run ->
            result.append(word, last, run.range.first).append(run.value)
                .append('{').append(readings.groupValues[i + 1]).append('}')
            last = run.range.last + 1
        }
        return result.append(word.substring(last)).toString()
    }

    /**
     * Tìm đoạn trong [text] ứng với [target], không kể furigana và chữ hoa thường. Trả về đúng đoạn gốc
     * (còn nguyên phần đọc) để thay bằng chỗ trống không làm lộ cách đọc; null nếu không có.
     * Chữ Latin phải khớp trọn từ.
     */
    fun locate(text: String, target: String): String? {
        val wanted = plain(target).trim()
        if (wanted.isEmpty()) return null
        // Vị trí trong [text] của từng ký tự văn bản thuần.
        val shown = StringBuilder()
        val starts = mutableListOf<Int>()
        val ends = mutableListOf<Int>()
        var reading = false
        text.forEachIndexed { i, char ->
            when {
                char == '{' -> reading = true
                char == '}' -> {
                    reading = false
                    if (ends.isNotEmpty()) ends[ends.lastIndex] = i + 1
                }
                !reading -> {
                    shown.append(char)
                    starts += i
                    ends += i + 1
                }
            }
        }
        fun latin(index: Int) = shown.getOrNull(index)?.let { it.code < 0x3000 && it.isLetterOrDigit() } == true
        var from = shown.indexOf(wanted, ignoreCase = true)
        while (from >= 0) {
            val to = from + wanted.length
            val cutsWord = (latin(from) && latin(from - 1)) || (latin(to - 1) && latin(to))
            if (!cutsWord) return text.substring(starts[from], ends[to - 1])
            from = shown.indexOf(wanted, from + 1, ignoreCase = true)
        }
        return null
    }

    private const val NO_LINE_START = "、。，．！？!?」』）)】〉》・：；:;,.ー〜…ぁぃぅぇぉっゃゅょゎァィゥェォッャュョヮ々"
    private const val NO_LINE_END = "「『（(【〈《"

    /**
     * Chia thành các cụm không được ngắt dòng ở giữa: mỗi cụm furigana, mỗi chữ Nhật, mỗi từ Latin hay số.
     * Dấu câu đi cùng cụm trước, dấu mở ngoặc đi cùng cụm sau.
     */
    fun units(segments: List<RubySegment>): List<List<RubySegment>> {
        val units = mutableListOf<MutableList<RubySegment>>()
        var joinNext = false
        var previousAscii = false
        fun add(segment: RubySegment, joinPrevious: Boolean) {
            if ((joinPrevious || joinNext) && units.isNotEmpty()) units.last() += segment
            else units += mutableListOf(segment)
            joinNext = false
        }
        for (segment in segments) {
            if (segment.reading != null) {
                add(segment, false)
                previousAscii = false
                continue
            }
            for (char in segment.base) {
                // Chữ Latin (kể cả có dấu tiếng Việt) và chữ số nằm dưới khối kana, kanji.
                val ascii = char.code < 0x3000 && char.isLetterOrDigit()
                add(RubySegment(char.toString()), (ascii && previousAscii) || char in NO_LINE_START)
                if (char in NO_LINE_END) joinNext = true
                previousAscii = ascii
            }
        }
        // Gộp các đoạn chữ thường liền nhau trong cùng cụm.
        return units.map { unit ->
            unit.fold(mutableListOf()) { merged, next ->
                val last = merged.lastOrNull()
                if (last != null && last.reading == null && next.reading == null) {
                    merged[merged.lastIndex] = RubySegment(last.base + next.base)
                } else merged += next
                merged
            }
        }
    }
}
