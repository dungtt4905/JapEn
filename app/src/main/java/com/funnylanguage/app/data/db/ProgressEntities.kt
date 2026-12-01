package com.funnylanguage.app.data.db

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.funnylanguage.app.domain.ActivityKind
import com.funnylanguage.app.domain.AnswerContext
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.ContentType
import com.funnylanguage.app.domain.Habit
import com.funnylanguage.app.domain.N2Skill
import kotlinx.serialization.Serializable

// Bảng tiến độ: tách khỏi nội dung, không khóa ngoại, cập nhật nội dung không bao giờ đụng tới.
// Ngày lưu dạng epoch day theo giờ địa phương; thời điểm lưu dạng epoch millis.
// Chuỗi ngày và ngày nghỉ bù được tính ra từ activity_log nên không có bảng riêng.

enum class ItemStatus { LEARNING, KNOWN }

/** Không có dòng nào nghĩa là mục chưa học. */
@Serializable
@Entity(tableName = "item_progress", indices = [Index("type", "status", "dueDay")])
data class ItemProgressEntity(
    @PrimaryKey val itemId: String,
    val area: Area,
    val type: ContentType,
    val status: ItemStatus,
    val level: Int,
    val dueDay: Long,
    val wrongCount: Int,
    val firstSeenDay: Long,
    val lastAnsweredDay: Long,
)

/** Mục người dùng đánh dấu sao: ôn dày hơn. [askUnstar] bật khi đã nhớ lâu, để hỏi có bỏ sao không. */
@Serializable
@Entity(tableName = "item_mark", indices = [Index("area")])
data class ItemMarkEntity(
    @PrimaryKey val itemId: String,
    val area: Area,
    val type: ContentType,
    val markedDay: Long,
    val askUnstar: Boolean = false,
)

@Serializable
@Entity(tableName = "review_log",indices = [Index("area", "day"), Index("itemId")])
data class ReviewLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemId: String,
    val area: Area,
    val type: ContentType,
    val context: AnswerContext,
    val correct: Boolean,
    val day: Long,
    val answeredAt: Long,
)

@Serializable
@Entity(tableName = "meaning_override")
data class MeaningOverrideEntity(
    @PrimaryKey val itemId: String,
    val meaningVi: String?,
    val meaningEn: String?,
    val updatedAt: Long,
)

@Serializable
@Entity(tableName = "issue_report")
data class IssueReportEntity(
    @PrimaryKey val itemId: String,
    val area: Area,
    val note: String,
    val reportedAt: Long,
)

/** Nhật ký hoạt động đã hoàn thành. [sessionKey] duy nhất để một buổi chỉ được ghi một lần. */
@Serializable
@Entity(tableName = "activity_log", indices = [Index("sessionKey", unique = true), Index("day")])
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionKey: String,
    val kind: ActivityKind,
    val area: Area,
    val day: Long,
    val completedAt: Long,
    val minutes: Int,
)

/** Một dòng duy nhất: vị trí trong vòng kỹ năng và kỹ năng đổi riêng cho một ngày. */
@Serializable
@Entity(tableName = "skill_schedule")
data class SkillScheduleEntity(
    @PrimaryKey val id: Int = 0,
    val turnIndex: Int,
    val overrideDay: Long?,
    val overrideSkill: N2Skill?,
)

/** Đồng hồ đang chạy (tối đa một). Lưu thời điểm kết thúc; khi tạm dừng lưu thời gian còn lại. */
@Serializable
@Entity(tableName = "running_timer")
data class RunningTimerEntity(
    @PrimaryKey val id: Int = 0,
    val sessionKey: String,
    val skill: N2Skill,
    val durationMillis: Long,
    val endAtMillis: Long?,
    val pausedRemainingMillis: Long?,
)

@Serializable
@Entity(tableName = "weekly_goal")
data class WeeklyGoalEntity(@PrimaryKey val habit: Habit, val daysPerWeek: Int)

/** Cột mốc đã chúc mừng. */
@Serializable
@Entity(tableName = "milestone_shown", primaryKeys = ["area", "days"])
data class MilestoneShownEntity(val area: Area, val days: Int, val shownDay: Long)
