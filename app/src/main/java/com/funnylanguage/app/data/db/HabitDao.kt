package com.funnylanguage.app.data.db

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM activity_log ORDER BY completedAt")
    suspend fun activities(): List<ActivityLogEntity>

    @Query("SELECT * FROM activity_log WHERE day = :day ORDER BY completedAt")
    suspend fun activitiesOn(day: Long): List<ActivityLogEntity>

    @Query("SELECT * FROM skill_schedule WHERE id = 0")
    suspend fun skillSchedule(): SkillScheduleEntity?

    @Upsert suspend fun upsert(schedule: SkillScheduleEntity)

    @Query("SELECT * FROM running_timer WHERE id = 0")
    suspend fun runningTimer(): RunningTimerEntity?

    /** Phát lại mỗi khi đồng hồ được đặt, tạm dừng hoặc xoá. */
    @Query("SELECT * FROM running_timer WHERE id = 0")
    fun watchTimer(): Flow<RunningTimerEntity?>

    @Upsert suspend fun upsert(timer: RunningTimerEntity)

    @Query("DELETE FROM running_timer")
    suspend fun deleteTimer()

    @Query("SELECT * FROM weekly_goal")
    suspend fun weeklyGoals(): List<WeeklyGoalEntity>

    @Upsert suspend fun upsert(goal: WeeklyGoalEntity)

    @Query("SELECT * FROM milestone_shown")
    suspend fun milestones(): List<MilestoneShownEntity>

    @Upsert suspend fun upsert(milestone: MilestoneShownEntity)
}
