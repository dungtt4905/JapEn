package com.funnylanguage.app.data.db

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert

@Dao
interface CustomDao {
    @Query("SELECT * FROM custom_topic ORDER BY createdAt, id")
    suspend fun topics(): List<CustomTopicEntity>

    @Query("SELECT * FROM custom_topic WHERE id = :id")
    suspend fun topic(id: String): CustomTopicEntity?

    @Upsert suspend fun upsert(topic: CustomTopicEntity)

    @Query("SELECT * FROM custom_word WHERE topicId = :topicId ORDER BY sortOrder, id")
    suspend fun words(topicId: String): List<CustomWordEntity>

    @Query("SELECT * FROM custom_word WHERE id = :id")
    suspend fun word(id: String): CustomWordEntity?

    @Query("SELECT * FROM custom_question WHERE topicId = :topicId ORDER BY sortOrder, id")
    suspend fun questions(topicId: String): List<CustomQuestionEntity>

    @Query("SELECT * FROM custom_question WHERE id = :id")
    suspend fun question(id: String): CustomQuestionEntity?

    @Upsert suspend fun upsertWords(words: List<CustomWordEntity>)

    @Upsert suspend fun upsertQuestions(questions: List<CustomQuestionEntity>)

    // Xóa một chủ đề: xóa phần phụ thuộc trước khi xóa danh sách mục.
    @Query("DELETE FROM item_progress WHERE itemId IN ($ITEMS_OF_TOPIC)")
    suspend fun deleteProgress(topicId: String)

    @Query("DELETE FROM review_log WHERE itemId IN ($ITEMS_OF_TOPIC)")
    suspend fun deleteReviews(topicId: String)

    @Query("DELETE FROM meaning_override WHERE itemId IN ($ITEMS_OF_TOPIC)")
    suspend fun deleteOverrides(topicId: String)

    @Query("DELETE FROM issue_report WHERE itemId IN ($ITEMS_OF_TOPIC)")
    suspend fun deleteReports(topicId: String)

    @Query("DELETE FROM item_mark WHERE itemId IN ($ITEMS_OF_TOPIC)")
    suspend fun deleteMarks(topicId: String)

    @Query("DELETE FROM custom_word WHERE topicId = :topicId")
    suspend fun deleteWords(topicId: String)

    @Query("DELETE FROM custom_question WHERE topicId = :topicId")
    suspend fun deleteQuestions(topicId: String)

    @Query("DELETE FROM custom_topic WHERE id = :topicId")
    suspend fun deleteTopic(topicId: String)

    private companion object {
        const val ITEMS_OF_TOPIC = "SELECT id FROM custom_word WHERE topicId = :topicId " +
            "UNION ALL SELECT id FROM custom_question WHERE topicId = :topicId"
    }
}
