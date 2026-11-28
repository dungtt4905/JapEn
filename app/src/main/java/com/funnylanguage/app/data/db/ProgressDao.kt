package com.funnylanguage.app.data.db

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Upsert
import com.funnylanguage.app.domain.ContentType

@Dao
interface ProgressDao {
    @Query("SELECT * FROM item_progress WHERE itemId = :itemId")
    suspend fun progress(itemId: String): ItemProgressEntity?

    @Upsert suspend fun upsert(progress: ItemProgressEntity)

    /** Mục đang học đã đến hạn, bỏ qua mục không còn trong nội dung hiện tại. */
    @Query(
        """
        SELECT * FROM item_progress
        WHERE type = :type AND status = 'LEARNING' AND dueDay <= :today
        AND itemId IN (
            SELECT id FROM ja_word WHERE retired = 0
            UNION ALL SELECT id FROM en_word WHERE retired = 0
            UNION ALL SELECT id FROM grammar_pattern WHERE retired = 0
            UNION ALL SELECT id FROM toeic_question WHERE retired = 0
        )
        """
    )
    suspend fun due(type: ContentType, today: Long): List<ItemProgressEntity>

    @Query("SELECT COUNT(*) FROM item_progress WHERE type = :type AND status = 'LEARNING' AND firstSeenDay = :day")
    suspend fun introducedOn(type: ContentType, day: Long): Int

    @Insert suspend fun log(entry: ReviewLogEntity)

    @Query("SELECT * FROM review_log WHERE itemId = :itemId ORDER BY id")
    suspend fun logsFor(itemId: String): List<ReviewLogEntity>
}
