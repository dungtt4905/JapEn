package com.funnylanguage.app.data.content

import com.funnylanguage.app.data.db.EnWordEntity
import com.funnylanguage.app.data.db.Example
import com.funnylanguage.app.data.db.GrammarPatternEntity
import com.funnylanguage.app.data.db.GrammarQuestionEntity
import com.funnylanguage.app.data.db.JaKanjiEntity
import com.funnylanguage.app.data.db.JaWordEntity
import com.funnylanguage.app.data.db.ToeicQuestionEntity
import com.funnylanguage.app.data.db.ToeicTopicEntity
import com.funnylanguage.app.domain.ContentType
import com.funnylanguage.app.domain.JlptLevel
import java.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Đọc một file theo đường dẫn tương đối trong thư mục nội dung. */
fun interface ContentSource {
    fun read(path: String): String
}

class ContentException(message: String, cause: Throwable? = null) : Exception(message, cause)

data class ContentBundle(
    val version: Int,
    val jaWords: List<JaWordEntity>,
    val enWords: List<EnWordEntity>,
    val patterns: List<GrammarPatternEntity>,
    val grammarQuestions: List<GrammarQuestionEntity>,
    val toeicTopics: List<ToeicTopicEntity>,
    val toeicQuestions: List<ToeicQuestionEntity>,
    val kanji: List<JaKanjiEntity> = emptyList(),
)

/**
 * Đọc và kiểm tra cấu trúc nội dung (đủ để nạp an toàn).
 * Kiểm tra chất lượng và số lượng là việc của script kiểm tra dữ liệu.
 */
class ContentParser(private val source: ContentSource) {
    private val json = Json

    fun manifest(): Manifest = decode(MANIFEST)

    fun parse(manifest: Manifest): ContentBundle {
        val ja = items<JaWordJson>(manifest, FileType.JA_WORD)
        val en = items<EnWordJson>(manifest, FileType.EN_WORD)
        val patterns = items<PatternJson>(manifest, FileType.N2_PATTERN)
        val topics = items<ToeicTopicJson>(manifest, FileType.TOEIC_TOPIC)
        val toeic = items<ToeicQuestionJson>(manifest, FileType.TOEIC_QUESTION)
        val kanji = items<KanjiJson>(manifest, FileType.KANJI)

        val seen = HashSet<String>()
        fun unique(id: String) = require(seen.add(id)) { "ID trùng: $id" }
        fun itemId(id: String, type: ContentType) {
            require(id.startsWith(type.prefix) && id.length > type.prefix.length) {
                "ID $id phải bắt đầu bằng ${type.prefix}"
            }
            unique(id)
        }
        // Từ khu BJT nằm chung loại file với từ tiếng Nhật, từ Logistics chung với từ tiếng Anh, câu BJT và Logistics
        // chung với câu TOEIC; phân biệt bằng tiền tố ID.
        // Khu tiếng Trung: từ chung loại file với từ tiếng Nhật, câu chung với câu TOEIC.
        fun oneOf(id: String, vararg types: ContentType) =
            itemId(id, types.firstOrNull { id.startsWith(it.prefix) } ?: types.first())

        ja.forEach {
            oneOf(it.id, ContentType.JA_WORD, ContentType.BJT_WORD, ContentType.ZH_WORD)
            filled(it.id, it.word, it.kana, it.pos, it.meaningVi, it.meaningEn)
            // Ví dụ N1 chuyển từ file Excel có câu không chứa nguyên từ nên đoạn đích được để trống.
            examples(it.id, it.examples, targetOptional = it.level == JlptLevel.N1)
        }
        kanji.forEach {
            itemId(it.id, ContentType.KANJI)
            filled(it.id, it.kanji, it.hanViet, it.meaning)
            require(it.kanji.codePointCount(0, it.kanji.length) == 1) { "${it.id}: mỗi mục là một chữ" }
        }
        en.forEach {
            oneOf(it.id, ContentType.EN_WORD, ContentType.LOGI_WORD)
            filled(it.id, it.word, it.pos, it.meaningVi, it.meaningEn)
            examples(it.id, it.examples)
        }
        patterns.forEach { p ->
            itemId(p.id, ContentType.N2_PATTERN)
            filled(p.id, p.pattern, p.meaningVi, p.connection)
            examples(p.id, p.examples)
            require(p.questions.isNotEmpty()) { "${p.id}: mẫu không có câu hỏi" }
            p.questions.forEach { q ->
                require(q.id.startsWith("${p.id}#")) { "ID câu hỏi ${q.id} phải bắt đầu bằng ${p.id}#" }
                unique(q.id)
                question(q.id, q.prompt, q.options, q.answerIndex)
            }
        }
        topics.forEach {
            require(TOPIC_PREFIXES.any(it.id::startsWith)) { "ID chủ điểm ${it.id} phải bắt đầu bằng ${TOPIC_PREFIXES.joinToString(" hoặc ")}" }
            unique(it.id)
            filled(it.id, it.name, it.structure)
        }
        val topicIds = topics.mapTo(HashSet()) { it.id }
        toeic.forEach {
            oneOf(
                it.id, ContentType.TOEIC_QUESTION, ContentType.BJT_QUESTION, ContentType.BJT_REVIEW, ContentType.LOGI_QUESTION,
                ContentType.LOGI_REVIEW, ContentType.ZH_QUESTION, ContentType.ZH_REVIEW,
            )
            require(TOPIC_PREFIXES.none(it.id::startsWith)) { "${it.id}: câu hỏi dùng tiền tố của chủ điểm" }
            val bjt = it.id.startsWith("bq:") || it.id.startsWith(ContentType.BJT_REVIEW.prefix)
            require(bjt == it.topicId.startsWith(BJT_TOPIC_PREFIX)) { "${it.id}: câu và chủ điểm khác khu" }
            val logi = it.id.startsWith("lq:") || it.id.startsWith(ContentType.LOGI_REVIEW.prefix)
            require(logi == it.topicId.startsWith(LOGI_TOPIC_PREFIX)) { "${it.id}: câu và chủ điểm khác khu" }
            val zh = it.id.startsWith(ContentType.ZH_QUESTION.prefix) || it.id.startsWith(ContentType.ZH_REVIEW.prefix)
            require(zh == it.topicId.startsWith(ZH_TOPIC_PREFIX)) { "${it.id}: câu và chủ điểm khác khu" }
            require(it.topicId in topicIds) { "${it.id}: không có chủ điểm ${it.topicId}" }
            question(it.id, it.prompt, it.options, it.answerIndex)
        }

        return ContentBundle(
            version = manifest.version,
            jaWords = ja.mapIndexed { i, w ->
                JaWordEntity(
                    w.id, w.word, w.kana, w.pos, w.hanViet, w.meaningVi, w.meaningEn, w.examples, i,
                    level = w.level, synonyms = w.synonyms, collocations = w.collocations,
                )
            },
            enWords = en.mapIndexed { i, w ->
                EnWordEntity(
                    w.id, w.word, w.pos, w.meaningVi, w.meaningEn,
                    w.collocations, w.synonyms, w.wordFamily, w.examples, i, ipa = w.ipa,
                )
            },
            patterns = patterns.mapIndexed { i, p ->
                GrammarPatternEntity(
                    p.id, p.pattern, p.meaningVi, p.connection, p.notes, p.confusables, p.examples, i,
                    level = p.level,
                )
            },
            grammarQuestions = patterns.flatMap { p ->
                p.questions.map {
                    GrammarQuestionEntity(it.id, p.id, it.context, it.prompt, it.options, it.answerIndex, it.explanation)
                }
            },
            kanji = kanji.mapIndexed { i, k ->
                JaKanjiEntity(k.id, k.kanji, k.hanViet, k.meaning, k.on, k.mnemonics, i, level = k.level)
            },
            toeicTopics = topics.mapIndexed { i, t -> ToeicTopicEntity(t.id, t.name, t.structure, i) },
            toeicQuestions = toeic.mapIndexed { i, q ->
                ToeicQuestionEntity(
                    q.id, q.topicId, q.context, q.prompt, q.options, q.answerIndex,
                    q.explanation, q.note, q.structure, i, listening = q.listening,
                )
            },
        )
    }

    private inline fun <reified T> items(manifest: Manifest, type: FileType): List<T> =
        manifest.files.filter { it.type == type }.flatMap { decode<ItemsFile<T>>(it.path).items }

    private inline fun <reified T> decode(path: String): T = try {
        json.decodeFromString<T>(source.read(path))
    } catch (e: SerializationException) {
        throw ContentException("File $path sai định dạng: ${e.message}", e)
    } catch (e: IOException) {
        throw ContentException("Không đọc được file $path", e)
    }

    private inline fun require(condition: Boolean, message: () -> String) {
        if (!condition) throw ContentException(message())
    }

    private fun filled(id: String, vararg values: String) =
        require(values.all { it.isNotBlank() }) { "$id: có trường bắt buộc bị trống" }

    private fun examples(id: String, examples: List<Example>, targetOptional: Boolean = false) {
        require(examples.isNotEmpty()) { "$id: không có ví dụ" }
        examples.forEach {
            filled(id, it.text, it.translation)
            if (!targetOptional) filled(id, it.target)
            require(it.target in it.text) { "$id: ví dụ không chứa đoạn đích '${it.target}'" }
        }
    }

    private fun question(id: String, prompt: String, options: List<String>, answerIndex: Int) {
        filled(id, prompt)
        require(options.size == 4 && options.all { it.isNotBlank() } && options.toSet().size == 4) {
            "$id: cần đúng 4 đáp án khác nhau"
        }
        require(answerIndex in 0..3) { "$id: answerIndex ngoài khoảng 0..3" }
    }

    companion object {
        const val MANIFEST = "manifest.json"
        const val TOPIC_PREFIX = "g:topic:"
        const val BJT_TOPIC_PREFIX = "bt:topic:"
        const val LOGI_TOPIC_PREFIX = "lt:topic:"
        const val ZH_TOPIC_PREFIX = "zt:topic:"
        val TOPIC_PREFIXES = listOf(TOPIC_PREFIX, BJT_TOPIC_PREFIX, LOGI_TOPIC_PREFIX, ZH_TOPIC_PREFIX)
    }
}
