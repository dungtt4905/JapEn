package com.funnylanguage.app.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Một câu TOEIC Part 5 trong content/en/part5.json (tạo bằng tools/content/prepare-part5.mjs). */
@Serializable
data class Part5Question(
    val id: String,
    val test: Int,
    val number: Int,
    val kind: String = "",
    val prompt: String,
    val options: List<String>,
    val answer: Int,
    val explanation: String,
) {
    /** Giữ thứ tự A–D như trong tài liệu vì phần giải thích nhắc tới chữ cái. */
    fun toRain() = RainQuestion(
        itemId = id,
        meaning = prompt,
        fullMeaning = explanation,
        options = options,
        answer = answer,
        sentence = true,
        label = "Đề $test · câu $number",
        explanation = Part5Explanation.of(kind, explanation),
    )
}

/** Một dòng từ vựng: [term] là từ (kèm từ loại), [meaning] là nghĩa. */
data class VocabEntry(val term: String, val meaning: String)

/** Phần giải thích tách sẵn thành từng mục để hiện thành từng khối; mục nào không có thì để trống. */
data class Part5Explanation(
    val kind: String,
    val note: String,
    val reason: String,
    val translation: String,
    val vocabulary: List<VocabEntry>,
) {
    companion object {
        private val REASON = Regex("^Giải thích:\\s*")
        private val TRANSLATION = Regex("^Dịch( nghĩa)?(:\\s*|$)")
        private val VOCABULARY = Regex("^Từ vựng:?\\s*")
        private val BULLET = Regex("^[-–•+*]\\s*")

        /** "price (n): giá", "as soon as possible = sớm nhất", "qualification (n) chuyên môn". */
        private val ENTRY = listOf(Regex("^(.+?)\\s*[:=]\\s*(.+)$"), Regex("^(.+?\\))\\s+(.+)$"))

        fun of(kind: String, text: String): Part5Explanation {
            val note = mutableListOf<String>()
            val reason = mutableListOf<String>()
            val translation = mutableListOf<String>()
            val vocabulary = mutableListOf<String>()
            var section = reason
            for (line in text.split('\n')) {
                // Ghi chú sửa đáp án chỉ là một dòng riêng.
                if (line.startsWith("PDF ghi")) {
                    note += line
                    continue
                }
                val marker = listOf(REASON to reason, TRANSLATION to translation, VOCABULARY to vocabulary)
                    .firstOrNull { it.first.containsMatchIn(line) }
                val rest = if (marker == null) {
                    line
                } else {
                    section = marker.second
                    line.replaceFirst(marker.first, "")
                }
                if (rest.isNotBlank()) section += rest.trim()
            }
            return Part5Explanation(
                kind = kind,
                note = note.joinToString("\n"),
                reason = reason.joinToString("\n"),
                translation = translation.joinToString("\n"),
                vocabulary = vocabulary.map { it.replaceFirst(BULLET, "") }.filter { it.isNotBlank() }.map(::entry),
            )
        }

        private fun entry(line: String): VocabEntry {
            val match = ENTRY.firstNotNullOfOrNull { it.find(line) } ?: return VocabEntry(line, "")
            return VocabEntry(match.groupValues[1], match.groupValues[2])
        }
    }
}

/** Câu đã làm đúng và câu còn sai; làm lại đúng thì rời nhóm sai. */
data class Part5Progress(val right: Set<String> = emptySet(), val wrong: Set<String> = emptySet()) {
    fun record(id: String, correct: Boolean) =
        if (correct) Part5Progress(right + id, wrong - id) else Part5Progress(right - id, wrong + id)
}

object Part5 {
    fun parse(text: String): List<Part5Question> = Json.decodeFromString(text)

    /** Câu còn sai rơi trước, rồi câu chưa làm; câu đã đúng để sau cùng. */
    fun deck(questions: List<Part5Question>, progress: Part5Progress): RainDeck {
        val (missed, others) = questions.partition { it.id in progress.wrong }
        val (done, fresh) = others.partition { it.id in progress.right }
        fun rain(list: List<Part5Question>) = list.map { question -> { _: kotlin.random.Random -> question.toRain() } }
        return RainDeck(RainSource(rain(missed), rain(fresh), rain(done)))
    }
}
