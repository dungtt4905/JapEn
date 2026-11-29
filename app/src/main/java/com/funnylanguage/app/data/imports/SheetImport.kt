package com.funnylanguage.app.data.imports

import com.funnylanguage.app.domain.Furigana
import com.funnylanguage.app.domain.QUIZ_SCHEMA
import com.funnylanguage.app.domain.SheetColumn
import com.funnylanguage.app.domain.SheetSchema
import com.funnylanguage.app.domain.VocabFormat
import java.text.Normalizer

/** Một từ đọc được từ file; [key] dùng để nhận ra từ đã có khi import lại. */
data class VocabDraft(
    val key: String,
    val word: String,
    val meaningVi: String,
    val reading: String?,
    val hanViet: String?,
    val phonetic: String?,
    val pos: String,
    val meaningEn: String,
    val example: String,
    val exampleTranslation: String,
    /** Đoạn của [example] chứa từ; rỗng nếu không xác định được. */
    val exampleTarget: String,
    val synonyms: List<String>,
    val collocations: List<String>,
    val wordFamily: List<String>,
)

data class QuestionDraft(
    val key: String,
    val context: String?,
    val prompt: String,
    val options: List<String>,
    val answerIndex: Int,
    val explanation: String,
    val note: String,
    val structure: String,
)

data class RowError(val row: Int, val message: String)

/** Kết quả đọc file: dòng dùng được, dòng lỗi và các cột không thuộc loại file đã chọn. */
data class SheetResult<T>(val items: List<T>, val errors: List<RowError>, val ignoredColumns: List<String>)

object SheetImport {
    private val knownPos = listOf("n", "v", "adj", "adj-i", "adj-na", "adv")

    fun vocab(rows: List<SheetRow>, format: VocabFormat): SheetResult<VocabDraft> =
        read(rows, format.schema, { it.key }) { cell ->
            val word = cell(SheetColumn.WORD)
            val reading = cell(SheetColumn.READING).ifEmpty { null }
            val example = cell(SheetColumn.EXAMPLE)
            val target = cell(SheetColumn.TARGET)
            val located = if (example.isEmpty()) null else Furigana.locate(example, target.ifEmpty { word })
            // Người dùng đã chỉ rõ đoạn đích mà không tìm thấy thì gần như chắc là gõ nhầm.
            if (target.isNotEmpty() && example.isNotEmpty() && located == null) {
                throw RowProblem("câu ví dụ không chứa \"$target\"")
            }
            val pos = cell(SheetColumn.POS)
            VocabDraft(
                key = key(word, reading.orEmpty()),
                word = word,
                meaningVi = cell(SheetColumn.MEANING),
                reading = reading,
                hanViet = cell(SheetColumn.HAN_VIET).ifEmpty { null },
                phonetic = cell(SheetColumn.PHONETIC).ifEmpty { null },
                pos = knownPos.firstOrNull { it.equals(pos, ignoreCase = true) } ?: pos,
                meaningEn = cell(SheetColumn.MEANING_EN),
                example = example,
                exampleTranslation = cell(SheetColumn.EXAMPLE_VI),
                exampleTarget = located.orEmpty(),
                synonyms = list(cell(SheetColumn.SYNONYMS)),
                collocations = list(cell(SheetColumn.COLLOCATIONS)),
                wordFamily = list(cell(SheetColumn.FAMILY)),
            )
        }

    fun quiz(rows: List<SheetRow>): SheetResult<QuestionDraft> =
        read(rows, QUIZ_SCHEMA, { it.key }) { cell ->
            val options = listOf(
                SheetColumn.OPTION_A, SheetColumn.OPTION_B, SheetColumn.OPTION_C, SheetColumn.OPTION_D,
            ).map(cell)
            if (options.map { normalize(Furigana.plain(it)) }.toSet().size != options.size) {
                throw RowProblem("4 đáp án phải khác nhau")
            }
            val answer = cell(SheetColumn.ANSWER)
            val answerIndex = listOf("A", "B", "C", "D").indexOfFirst { it.equals(answer, ignoreCase = true) }
            if (answerIndex < 0) throw RowProblem("cột Đáp án phải là A, B, C hoặc D (đang là \"$answer\")")
            val prompt = cell(SheetColumn.PROMPT)
            val context = cell(SheetColumn.CONTEXT).ifEmpty { null }
            QuestionDraft(
                key = key(prompt, context.orEmpty(), *options.sorted().toTypedArray()),
                context = context,
                prompt = prompt,
                options = options,
                answerIndex = answerIndex,
                explanation = cell(SheetColumn.EXPLANATION),
                note = cell(SheetColumn.NOTE),
                structure = cell(SheetColumn.STRUCTURE),
            )
        }

    /** Dữ liệu file mẫu: dòng tên cột và vài dòng ví dụ. */
    fun vocabTemplate(format: VocabFormat): List<List<String>> = template(format.schema, Samples.vocab(format))

    fun quizTemplate(): List<List<String>> = template(QUIZ_SCHEMA, Samples.quiz)

    private fun template(schema: SheetSchema, samples: List<Map<SheetColumn, String>>): List<List<String>> =
        listOf(schema.columns.map { it.header }) +
            samples.map { sample -> schema.columns.map { sample[it].orEmpty() } }

    private class RowProblem(message: String) : Exception(message)

    private fun <T> read(
        rows: List<SheetRow>,
        schema: SheetSchema,
        keyOf: (T) -> String,
        build: ((SheetColumn) -> String) -> T,
    ): SheetResult<T> {
        val header = rows.firstOrNull { it.number == 1 }
            ?: throw SheetException("Dòng 1 phải là tên các cột.")
        val positions = LinkedHashMap<SheetColumn, Int>()
        val ignored = mutableListOf<String>()
        header.cells.forEachIndexed { index, raw ->
            val name = normalize(raw)
            if (name.isEmpty()) return@forEachIndexed
            val column = schema.columns.firstOrNull { normalize(it.header) == name }
            when {
                column == null -> ignored += raw.trim()
                column in positions -> throw SheetException("Cột \"${column.header}\" xuất hiện hai lần.")
                else -> positions[column] = index
            }
        }
        val missing = schema.required.filter { it !in positions }
        if (missing.isNotEmpty()) {
            throw SheetException("File thiếu cột bắt buộc: ${missing.joinToString(", ") { it.header }}.")
        }

        val items = mutableListOf<T>()
        val errors = mutableListOf<RowError>()
        val seen = HashMap<String, Int>()
        for (row in rows) {
            if (row.number == header.number) continue
            val cell = { column: SheetColumn ->
                positions[column]?.let(row.cells::getOrNull)?.let(::clean).orEmpty()
            }
            // Dòng chỉ có chữ ở cột không dùng tới thì coi như dòng trống.
            if (positions.keys.all { cell(it).isEmpty() }) continue
            val empty = schema.required.filter { cell(it).isEmpty() }
            if (empty.isNotEmpty()) {
                errors += RowError(row.number, "thiếu ${empty.joinToString(", ") { it.header }}")
                continue
            }
            try {
                val item = build(cell)
                val first = seen.putIfAbsent(keyOf(item), row.number)
                if (first != null) errors += RowError(row.number, "trùng với dòng $first")
                else items += item
            } catch (e: RowProblem) {
                errors += RowError(row.number, e.message.orEmpty())
            }
        }
        return SheetResult(items, errors, ignored)
    }

    /** Bỏ khoảng trắng thừa (kể cả khoảng trắng toàn khổ) và đưa dấu tiếng Việt về một dạng. */
    private fun clean(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFC).trim { it.isWhitespace() || it == ' ' }

    private val spaces = Regex("[\\s\\u00a0\\u3000]+")

    private fun normalize(text: String): String = clean(text).replace(spaces, " ").lowercase()

    private fun key(vararg parts: String): String = parts.joinToString("\u001f") { normalize(it) }

    private fun list(text: String): List<String> =
        text.split(';', '；', '\n').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
}
