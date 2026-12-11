package com.funnylanguage.app.data.db

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.funnylanguage.app.domain.JlptLevel
import kotlinx.serialization.Serializable

// Bảng nội dung: chỉ được ghi bằng upsert theo ID.
// Mục bị bỏ khỏi bản mới được đánh dấu retired, không xóa.

/** [text] có furigana dạng 漢字{かんじ}; [target] là đoạn trong [text] chứa từ đang học (có thể đã chia). */
@Serializable
data class Example(val text: String, val translation: String, val target: String)

@Serializable
data class Confusable(val pattern: String, val difference: String)

@Entity(tableName = "ja_word")
data class JaWordEntity(
    @PrimaryKey val id: String,
    val word: String,
    val kana: String,
    val pos: String,
    val hanViet: String?,
    val meaningVi: String,
    val meaningEn: String,
    val examples: List<Example>,
    val sortOrder: Int,
    val retired: Boolean = false,
    @ColumnInfo(defaultValue = "N2") val level: JlptLevel = JlptLevel.DEFAULT,
    @ColumnInfo(defaultValue = "[]") val synonyms: List<String> = emptyList(),
    @ColumnInfo(defaultValue = "[]") val collocations: List<String> = emptyList(),
)

@Entity(tableName = "en_word")
data class EnWordEntity(
    @PrimaryKey val id: String,
    val word: String,
    val pos: String,
    val meaningVi: String,
    val meaningEn: String,
    val collocations: List<String>,
    val synonyms: List<String>,
    val wordFamily: List<String>,
    val examples: List<Example>,
    val sortOrder: Int,
    val retired: Boolean = false,
    /** Phiên âm IPA giọng Mỹ, có dấu gạch chéo. */
    val ipa: String? = null,
)

@Entity(tableName = "grammar_pattern")
data class GrammarPatternEntity(
    @PrimaryKey val id: String,
    val pattern: String,
    val meaningVi: String,
    val connection: String,
    val notes: String,
    val confusables: List<Confusable>,
    val examples: List<Example>,
    val sortOrder: Int,
    val retired: Boolean = false,
    @ColumnInfo(defaultValue = "N2") val level: JlptLevel = JlptLevel.DEFAULT,
)

/** Câu hỏi của mẫu ngữ pháp tiếng Nhật; lịch ôn tính theo mẫu, không theo câu. */
@Entity(tableName = "grammar_question", indices = [Index("patternId")])
data class GrammarQuestionEntity(
    @PrimaryKey val id: String,
    val patternId: String,
    val context: String?,
    val prompt: String,
    val options: List<String>,
    val answerIndex: Int,
    val explanation: String,
    val retired: Boolean = false,
)

@Entity(tableName = "toeic_topic")
data class ToeicTopicEntity(
    @PrimaryKey val id: String,
    val name: String,
    val structure: String,
    val sortOrder: Int,
    val retired: Boolean = false,
)

@Entity(tableName = "toeic_question", indices = [Index("topicId")])
data class ToeicQuestionEntity(
    @PrimaryKey val id: String,
    val topicId: String,
    val context: String?,
    val prompt: String,
    val options: List<String>,
    val answerIndex: Int,
    val explanation: String,
    val note: String,
    val structure: String,
    val sortOrder: Int,
    val retired: Boolean = false,
    /** Câu nghe hiểu (khu BJT): [context] là hội thoại được đọc to, chữ ẩn đến khi trả lời. */
    @ColumnInfo(defaultValue = "0") val listening: Boolean = false,
)

/** Chữ Hán của phần Chiết tự; [mnemonics] là mẹo ghi nhớ nguyên văn tài liệu. */
@Entity(tableName = "ja_kanji")
data class JaKanjiEntity(
    @PrimaryKey val id: String,
    val kanji: String,
    val hanViet: String,
    val meaning: String,
    val onReading: String,
    val mnemonics: List<String>,
    val sortOrder: Int,
    val retired: Boolean = false,
    val level: JlptLevel,
)

@Entity(tableName = "content_meta")
data class ContentMetaEntity(@PrimaryKey val id: Int = 0, val version: Int)
