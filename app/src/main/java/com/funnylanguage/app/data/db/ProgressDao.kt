package com.funnylanguage.app.data.db

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Upsert
import com.funnylanguage.app.domain.ActivityKind
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.ContentType
import kotlinx.coroutines.flow.Flow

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
            UNION ALL SELECT id FROM ja_kanji WHERE retired = 0
        )
        """
    )
    suspend fun due(type: ContentType, today: Long): List<ItemProgressEntity>

    @Query("SELECT COUNT(*) FROM item_progress WHERE type = :type AND status = 'LEARNING' AND firstSeenDay = :day")
    suspend fun introducedOn(type: ContentType, day: Long): Int

    @Query("SELECT * FROM item_progress WHERE type = :type")
    suspend fun allProgress(type: ContentType): List<ItemProgressEntity>

    @Query("SELECT COUNT(*) FROM review_log WHERE type = :type AND day = :day")
    suspend fun answersOn(type: ContentType, day: Long): Int

    @Query("SELECT COUNT(*) FROM review_log WHERE type = :type AND day = :day AND context = 'SCHEDULED'")
    suspend fun scheduledAnswersOn(type: ContentType, day: Long): Int

    @Query("SELECT * FROM review_log WHERE type = :type")
    suspend fun logsOfType(type: ContentType): List<ReviewLogEntity>

    /** Trả về -1 nếu buổi này đã được ghi. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun logActivity(entry: ActivityLogEntity): Long

    @Query("SELECT COUNT(*) FROM activity_log WHERE kind = :kind AND day = :day")
    suspend fun activityCount(kind: ActivityKind, day: Long): Int

    @Query("SELECT * FROM meaning_override WHERE itemId LIKE :prefix || '%'")
    suspend fun overrides(prefix: String): List<MeaningOverrideEntity>

    @Upsert suspend fun upsert(override: MeaningOverrideEntity)

    @Query("DELETE FROM meaning_override WHERE itemId = :itemId")
    suspend fun deleteOverride(itemId: String)

    @Query("SELECT * FROM issue_report WHERE area = :area ORDER BY reportedAt DESC")
    suspend fun reports(area: Area): List<IssueReportEntity>

    @Upsert suspend fun upsert(report: IssueReportEntity)

    @Query("DELETE FROM issue_report WHERE itemId = :itemId")
    suspend fun deleteReport(itemId: String)

    @Query("SELECT * FROM item_mark WHERE itemId = :itemId")
    suspend fun mark(itemId: String): ItemMarkEntity?

    @Query("SELECT * FROM item_mark WHERE itemId = :itemId")
    fun watchMark(itemId: String): Flow<ItemMarkEntity?>

    @Query("SELECT * FROM item_mark WHERE area = :area ORDER BY markedDay DESC, itemId")
    suspend fun marks(area: Area): List<ItemMarkEntity>

    @Query("SELECT itemId FROM item_mark WHERE type = :type")
    suspend fun markedIds(type: ContentType): List<String>

    @Upsert suspend fun upsert(mark: ItemMarkEntity)

    @Query("DELETE FROM item_mark WHERE itemId = :itemId")
    suspend fun deleteMark(itemId: String)

    @Insert suspend fun log(entry: ReviewLogEntity)

    @Query("UPDATE review_log SET correct = 0 WHERE id = (SELECT MAX(id) FROM review_log WHERE itemId = :itemId)")
    suspend fun markLastAnswerWrong(itemId: String)

    @Query("SELECT * FROM review_log WHERE itemId = :itemId ORDER BY id")
    suspend fun logsFor(itemId: String): List<ReviewLogEntity>
}
