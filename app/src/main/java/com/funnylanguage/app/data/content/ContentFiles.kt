package com.funnylanguage.app.data.content

import com.funnylanguage.app.data.db.Confusable
import com.funnylanguage.app.data.db.Example
import com.funnylanguage.app.domain.JlptLevel
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Định dạng file JSON trong assets/content/.

@Serializable
data class Manifest(val version: Int, val files: List<ManifestFile>)

@Serializable
data class ManifestFile(val type: FileType, val path: String)

@Serializable
enum class FileType {
    @SerialName("ja_word") JA_WORD,
    @SerialName("en_word") EN_WORD,
    @SerialName("n2_pattern") N2_PATTERN,
    @SerialName("toeic_topic") TOEIC_TOPIC,
    @SerialName("toeic_question") TOEIC_QUESTION,
    @SerialName("kanji") KANJI,
}

@Serializable
data class ItemsFile<T>(val items: List<T>)

@Serializable
data class JaWordJson(
    val id: String,
    val word: String,
    val kana: String,
    val pos: String,
    val hanViet: String? = null,
    val meaningVi: String,
    val meaningEn: String,
    val examples: List<Example>,
    val level: JlptLevel = JlptLevel.DEFAULT,
    val synonyms: List<String> = emptyList(),
    val collocations: List<String> = emptyList(),
)

@Serializable
data class KanjiJson(
    val id: String,
    val kanji: String,
    val hanViet: String,
    val meaning: String,
    val on: String = "",
    val mnemonics: List<String>,
    val level: JlptLevel,
)

@Serializable
data class EnWordJson(
    val id: String,
    val word: String,
    val pos: String,
    val meaningVi: String,
    val meaningEn: String,
    val collocations: List<String>,
    val synonyms: List<String>,
    val wordFamily: List<String>,
    val examples: List<Example>,
    val ipa: String? = null,
)

@Serializable
data class QuestionJson(
    val id: String,
    val context: String? = null,
    val prompt: String,
    val options: List<String>,
    val answerIndex: Int,
    val explanation: String,
)

@Serializable
data class PatternJson(
    val id: String,
    val pattern: String,
    val meaningVi: String,
    val connection: String,
    val notes: String,
    val confusables: List<Confusable>,
    val examples: List<Example>,
    val questions: List<QuestionJson>,
    val level: JlptLevel = JlptLevel.DEFAULT,
)

@Serializable
data class ToeicTopicJson(val id: String, val name: String, val structure: String)

@Serializable
data class ToeicQuestionJson(
    val id: String,
    val topicId: String,
    val context: String? = null,
    val prompt: String,
    val options: List<String>,
    val answerIndex: Int,
    val explanation: String,
    val note: String,
    val structure: String,
    val listening: Boolean = false,
)
