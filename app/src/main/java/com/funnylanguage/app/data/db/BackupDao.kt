package com.funnylanguage.app.data.db

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query

/** Đọc và thay toàn bộ các bảng tiến độ cho sao lưu. Thêm bảng tiến độ mới thì phải thêm ở đây. */
@Dao
interface BackupDao {
    @Query("SELECT * FROM item_progress ORDER BY itemId") suspend fun progress(): List<ItemProgressEntity>
    @Query("SELECT * FROM review_log ORDER BY id") suspend fun reviews(): List<ReviewLogEntity>
    @Query("SELECT * FROM meaning_override ORDER BY itemId") suspend fun overrides(): List<MeaningOverrideEntity>
    @Query("SELECT * FROM issue_report ORDER BY itemId") suspend fun reports(): List<IssueReportEntity>
    @Query("SELECT * FROM activity_log ORDER BY id") suspend fun activities(): List<ActivityLogEntity>
    @Query("SELECT * FROM skill_schedule WHERE id = 0") suspend fun skill(): SkillScheduleEntity?
    @Query("SELECT * FROM running_timer WHERE id = 0") suspend fun timer(): RunningTimerEntity?
    @Query("SELECT * FROM weekly_goal ORDER BY habit") suspend fun goals(): List<WeeklyGoalEntity>
    @Query("SELECT * FROM milestone_shown ORDER BY area, days") suspend fun milestones(): List<MilestoneShownEntity>

    @Query("SELECT * FROM item_mark ORDER BY itemId") suspend fun marks(): List<ItemMarkEntity>
    @Query("DELETE FROM item_mark") suspend fun clearMarks()
    @Insert suspend fun insertMarks(rows: List<ItemMarkEntity>)

    @Query("SELECT * FROM custom_topic ORDER BY id") suspend fun customTopics(): List<CustomTopicEntity>
    @Query("SELECT * FROM custom_word ORDER BY id") suspend fun customWords(): List<CustomWordEntity>
    @Query("SELECT * FROM custom_question ORDER BY id") suspend fun customQuestions(): List<CustomQuestionEntity>

    @Query("DELETE FROM custom_topic") suspend fun clearCustomTopics()
    @Query("DELETE FROM custom_word") suspend fun clearCustomWords()
    @Query("DELETE FROM custom_question") suspend fun clearCustomQuestions()

    @Insert suspend fun insertCustomTopics(rows: List<CustomTopicEntity>)
    @Insert suspend fun insertCustomWords(rows: List<CustomWordEntity>)
    @Insert suspend fun insertCustomQuestions(rows: List<CustomQuestionEntity>)

    @Query("DELETE FROM item_progress") suspend fun clearProgress()
    @Query("DELETE FROM review_log") suspend fun clearReviews()
    @Query("DELETE FROM meaning_override") suspend fun clearOverrides()
    @Query("DELETE FROM issue_report") suspend fun clearReports()
    @Query("DELETE FROM activity_log") suspend fun clearActivities()
    @Query("DELETE FROM skill_schedule") suspend fun clearSkill()
    @Query("DELETE FROM running_timer") suspend fun clearTimer()
    @Query("DELETE FROM weekly_goal") suspend fun clearGoals()
    @Query("DELETE FROM milestone_shown") suspend fun clearMilestones()

    @Insert suspend fun insertProgress(rows: List<ItemProgressEntity>)
    @Insert suspend fun insertReviews(rows: List<ReviewLogEntity>)
    @Insert suspend fun insertOverrides(rows: List<MeaningOverrideEntity>)
    @Insert suspend fun insertReports(rows: List<IssueReportEntity>)
    @Insert suspend fun insertActivities(rows: List<ActivityLogEntity>)
    @Insert suspend fun insertSkill(row: SkillScheduleEntity)
    @Insert suspend fun insertTimer(row: RunningTimerEntity)
    @Insert suspend fun insertGoals(rows: List<WeeklyGoalEntity>)
    @Insert suspend fun insertMilestones(rows: List<MilestoneShownEntity>)
}
