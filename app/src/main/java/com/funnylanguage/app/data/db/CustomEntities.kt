package com.funnylanguage.app.data.db

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.funnylanguage.app.domain.VocabFormat
import kotlinx.serialization.Serializable

// Chủ đề người dùng tự import. Đây là dữ liệu của người dùng, không đóng gói trong app,
// nên phải nằm trong file sao lưu và không bao giờ bị việc nạp nội dung đụng tới.

@Serializable
@Entity(tableName = "custom_topic")
data class CustomTopicEntity(
    @PrimaryKey val id: String,
    val name: String,
    val newWordsPerDay: Int,
    val newQuestionsPerDay: Int,
    /** Loại file từ vựng chọn lần gần nhất; null khi chưa chọn. */
    val vocabFormat: VocabFormat?,
    val createdAt: Long,
)

@Serializable
@Entity(tableName = "custom_word", indices = [Index("topicId")])
data class CustomWordEntity(
    @PrimaryKey val id: String,
    val topicId: String,
    /** Khóa nhận ra cùng một từ khi import lại. */
    val itemKey: String,
    val format: VocabFormat,
    val word: String,
    val meaningVi: String,
    val reading: String?,
    val hanViet: String?,
    val phonetic: String?,
    val pos: String,
    val meaningEn: String,
    val examples: List<Example>,
    val synonyms: List<String>,
    val collocations: List<String>,
    val wordFamily: List<String>,
    val sortOrder: Int,
)

@Serializable
@Entity(tableName = "custom_question", indices = [Index("topicId")])
data class CustomQuestionEntity(
    @PrimaryKey val id: String,
    val topicId: String,
    val itemKey: String,
    val context: String?,
    val prompt: String,
    val options: List<String>,
    val answerIndex: Int,
    val explanation: String,
    val note: String,
    val structure: String,
    val sortOrder: Int,
)
