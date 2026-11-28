package com.funnylanguage.app.data.backup

import androidx.room3.withWriteTransaction
import com.funnylanguage.app.data.db.ActivityLogEntity
import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.db.IssueReportEntity
import com.funnylanguage.app.data.db.ItemProgressEntity
import com.funnylanguage.app.data.db.MeaningOverrideEntity
import com.funnylanguage.app.data.db.MilestoneShownEntity
import com.funnylanguage.app.data.db.ReviewLogEntity
import com.funnylanguage.app.data.db.RunningTimerEntity
import com.funnylanguage.app.data.db.SkillScheduleEntity
import com.funnylanguage.app.data.db.WeeklyGoalEntity
import com.funnylanguage.app.data.settings.Settings
import com.funnylanguage.app.data.settings.SettingsRepository
import com.funnylanguage.app.domain.ContentType
import com.funnylanguage.app.domain.SkillRules
import com.funnylanguage.app.domain.SrsRules
import java.time.Clock
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

/** Toàn bộ tiến độ và cài đặt. Nội dung học không nằm trong sao lưu vì đã đóng gói trong app. */
@Serializable
data class BackupData(
    val app: String,
    val formatVersion: Int,
    val exportedAt: Long,
    val settings: Settings,
    val progress: List<ItemProgressEntity>,
    val reviews: List<ReviewLogEntity>,
    val meaningOverrides: List<MeaningOverrideEntity>,
    val reports: List<IssueReportEntity>,
    val activities: List<ActivityLogEntity>,
    val skillSchedule: SkillScheduleEntity?,
    val runningTimer: RunningTimerEntity?,
    val weeklyGoals: List<WeeklyGoalEntity>,
    val milestones: List<MilestoneShownEntity>,
)

class BackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

class BackupRepository(
    private val db: AppDatabase,
    private val settings: SettingsRepository,
    private val clock: Clock,
) {
    private val dao = db.backupDao()

    suspend fun export(): String {
        val current = settings.settings.first()
        // Một giao dịch để các bảng khớp nhau.
        val data = db.withWriteTransaction {
            BackupData(
                app = APP,
                formatVersion = FORMAT,
                exportedAt = clock.millis(),
                settings = current,
                progress = dao.progress(),
                reviews = dao.reviews(),
                meaningOverrides = dao.overrides(),
                reports = dao.reports(),
                activities = dao.activities(),
                skillSchedule = dao.skill(),
                runningTimer = dao.timer(),
                weeklyGoals = dao.goals(),
                milestones = dao.milestones(),
            )
        }
        return json.encodeToString(data)
    }

    /** Đọc và kiểm tra file; không thay đổi gì. */
    fun parse(text: String): BackupData {
        val data = try {
            val root: JsonObject = json.parseToJsonElement(text).jsonObject
            if ((root["app"] as? JsonPrimitive)?.content != APP) {
                throw BackupException("Đây không phải file sao lưu của FunnyLanguage.")
            }
            val version = (root["formatVersion"] as? JsonPrimitive)?.intOrNull
            if (version != FORMAT) throw BackupException("File sao lưu thuộc định dạng app này chưa đọc được.")
            json.decodeFromString<BackupData>(text)
        } catch (e: SerializationException) {
            throw BackupException("File sao lưu bị hỏng.", e)
        } catch (e: IllegalArgumentException) {
            throw BackupException("File sao lưu bị hỏng.", e)
        }
        validate(data)
        return data
    }

    /** Thay toàn bộ tiến độ bằng [data]. Lỗi giữa chừng thì dữ liệu cũ còn nguyên. */
    suspend fun restore(data: BackupData) {
        // Đồng hồ đã quá giờ kết thúc không được khôi phục: không biết buổi đó có được học hết hay không.
        val timer = data.runningTimer?.takeIf { it.endAtMillis == null || it.endAtMillis > clock.millis() }
        db.withWriteTransaction {
            dao.clearProgress()
            dao.clearReviews()
            dao.clearOverrides()
            dao.clearReports()
            dao.clearActivities()
            dao.clearSkill()
            dao.clearTimer()
            dao.clearGoals()
            dao.clearMilestones()
            dao.insertProgress(data.progress)
            dao.insertReviews(data.reviews)
            dao.insertOverrides(data.meaningOverrides)
            dao.insertReports(data.reports)
            dao.insertActivities(data.activities)
            data.skillSchedule?.let { dao.insertSkill(it) }
            timer?.let { dao.insertTimer(it) }
            dao.insertGoals(data.weeklyGoals)
            dao.insertMilestones(data.milestones)
        }
        settings.restore(data.settings)
    }

    private fun validate(data: BackupData) {
        fun check(condition: Boolean) {
            if (!condition) throw BackupException("File sao lưu có dữ liệu không hợp lệ.")
        }
        fun unique(values: List<Any>) = check(values.size == values.toSet().size)

        data.progress.forEach {
            val type = ContentType.fromIdOrNull(it.itemId)
            check(type == it.type && it.area == it.type.area)
            check(it.level in 0..SrsRules.MAX_LEVEL && it.wrongCount >= 0)
        }
        data.reviews.forEach { check(ContentType.fromIdOrNull(it.itemId) == it.type && it.area == it.type.area) }
        data.reports.forEach { check(ContentType.fromIdOrNull(it.itemId)?.area == it.area) }
        data.activities.forEach { check(it.sessionKey.isNotBlank() && it.area == it.kind.area && it.minutes >= 0) }
        unique(data.progress.map { it.itemId })
        unique(data.reviews.map { it.id })
        unique(data.meaningOverrides.map { it.itemId })
        unique(data.reports.map { it.itemId })
        unique(data.activities.map { it.id })
        unique(data.activities.map { it.sessionKey })
        unique(data.weeklyGoals.map { it.habit })
        unique(data.milestones.map { it.area to it.days })
        data.weeklyGoals.forEach { check(it.daysPerWeek in 1..7) }
        data.skillSchedule?.let { check(it.id == 0 && it.turnIndex in SkillRules.CYCLE.indices) }
        data.runningTimer?.let {
            check(it.id == 0 && it.durationMillis > 0)
            check((it.endAtMillis == null) != (it.pausedRemainingMillis == null))
        }
        data.settings.reminders.values.forEach { check(it.minuteOfDay in 0 until 24 * 60) }
    }

    private companion object {
        const val APP = "com.funnylanguage.app"
        const val FORMAT = 1
        val json = Json { encodeDefaults = true }
    }
}
