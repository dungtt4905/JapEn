package com.funnylanguage.app.data.study

import androidx.room3.withWriteTransaction
import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.db.RunningTimerEntity
import com.funnylanguage.app.data.db.SkillScheduleEntity
import com.funnylanguage.app.domain.Countdown
import com.funnylanguage.app.domain.N2Skill
import com.funnylanguage.app.domain.SkillDay
import com.funnylanguage.app.domain.SkillRules
import com.funnylanguage.app.domain.SkillState
import java.time.Clock
import java.time.Instant
import java.time.LocalDate

/** Báo thức của hệ thống cho thời điểm hết giờ. */
interface TimerAlarm {
    fun schedule(atMillis: Long)
    fun cancel()
}

/** Rung và gửi thông báo khi hết giờ. */
fun interface TimerNotifier {
    fun notifyFinished(skill: N2Skill, minutes: Int)
}

data class RunningTimer(val skill: N2Skill, val countdown: Countdown)

data class FinishedTimer(val skill: N2Skill, val minutes: Int, val day: LocalDate)

class SkillRepository(
    private val db: AppDatabase,
    private val habits: HabitRepository,
    private val alarm: TimerAlarm,
    private val notifier: TimerNotifier,
    private val clock: Clock,
    private val enabledSkills: suspend () -> Set<N2Skill> = { N2Skill.entries.toSet() },
) {
    private val dao = db.habitDao()

    private fun today() = LocalDate.now(clock)

    private suspend fun state(): SkillState = dao.skillSchedule()?.let {
        SkillState(it.turnIndex, it.overrideDay?.let(LocalDate::ofEpochDay), it.overrideSkill)
    } ?: SkillState()

    private suspend fun save(state: SkillState) {
        dao.upsert(SkillScheduleEntity(0, state.turnIndex, state.overrideDay?.toEpochDay(), state.overrideSkill))
    }

    private suspend fun skillDoneOn(day: LocalDate): N2Skill? {
        val kinds = dao.activitiesOn(day.toEpochDay()).map { it.kind }
        return kinds.firstNotNullOfOrNull { kind -> N2Skill.entries.firstOrNull { it.kind == kind } }
    }

    suspend fun day(): SkillDay {
        val today = today()
        return SkillRules.day(state(), today, skillDoneOn(today), enabledSkills())
    }

    /** Đổi kỹ năng của riêng hôm nay; không đổi được khi đã học xong hoặc đồng hồ đang chạy. */
    suspend fun changeToday(skill: N2Skill) {
        db.withWriteTransaction {
            val today = today()
            if (skillDoneOn(today) == null && dao.runningTimer() == null) {
                save(SkillRules.override(state(), today, skill))
            }
        }
    }

    /** Hoàn thành buổi ngữ pháp của hôm nay. */
    suspend fun completeGrammar() {
        db.withWriteTransaction {
            val today = today()
            complete(N2Skill.GRAMMAR, "${N2Skill.GRAMMAR.kind.name}:${today.toEpochDay()}", today, clock.millis(), 0)
        }
    }

    /** Gọi bên trong giao dịch ghi. */
    private suspend fun complete(skill: N2Skill, key: String, day: LocalDate, completedAt: Long, minutes: Int) {
        val enabled = enabledSkills()
        val firstOfDay = skillDoneOn(day) == null
        if (habits.log(skill.kind, key, day, completedAt, minutes)) {
            save(SkillRules.complete(state(), skill, firstOfDay, enabled))
        }
    }

    private fun RunningTimerEntity.countdown() = Countdown(durationMillis, endAtMillis, pausedRemainingMillis)

    suspend fun runningTimer(): RunningTimer? = dao.runningTimer()?.let { RunningTimer(it.skill, it.countdown()) }

    /** Bắt đầu đếm ngược. Bỏ qua nếu đã có đồng hồ đang chạy hoặc hôm nay đã học xong kỹ năng. */
    suspend fun startTimer(skill: N2Skill, minutes: Int) {
        require(skill != N2Skill.GRAMMAR && minutes > 0)
        val started = db.withWriteTransaction<Countdown?> {
            if (dao.runningTimer() != null || skillDoneOn(today()) != null) return@withWriteTransaction null
            val now = clock.millis()
            val countdown = Countdown.start(minutes * MINUTE, now)
            dao.upsert(
                RunningTimerEntity(0, "timer:$now", skill, countdown.durationMillis, countdown.endAtMillis, null)
            )
            countdown
        }
        started?.endAtMillis?.let(alarm::schedule)
    }

    suspend fun pauseTimer() = changeTimer { it.pause(clock.millis()) }

    suspend fun resumeTimer() = changeTimer { it.resume(clock.millis()) }

    private suspend fun changeTimer(change: (Countdown) -> Countdown) {
        val updated = db.withWriteTransaction<Countdown?> {
            val row = dao.runningTimer() ?: return@withWriteTransaction null
            val next = change(row.countdown())
            dao.upsert(row.copy(endAtMillis = next.endAtMillis, pausedRemainingMillis = next.pausedRemainingMillis))
            next
        } ?: return
        val end = updated.endAtMillis
        if (end == null) alarm.cancel() else alarm.schedule(end)
        finishIfDue()
    }

    /** Hủy giữa chừng thì không tính. Nếu đã hết giờ thì buổi học vẫn được ghi. */
    suspend fun cancelTimer() {
        if (finishIfDue() != null) return
        dao.deleteTimer()
        alarm.cancel()
    }

    /**
     * Nếu đồng hồ đã hết giờ: ghi hoàn thành, chuyển lượt, xóa đồng hồ trong một giao dịch rồi thông báo.
     * Báo thức, màn hình đếm ngược và lúc mở app đều gọi hàm này; buổi học chỉ được ghi đúng một lần.
     * Ngày được tính theo thời điểm hết giờ, không phải lúc app xử lý.
     */
    suspend fun finishIfDue(): FinishedTimer? {
        // Đọc trước để không mở giao dịch ghi khi chưa đến giờ (màn hình đếm ngược gọi liên tục).
        if (dao.runningTimer()?.countdown()?.isDue(clock.millis()) != true) return null
        val finished = db.withWriteTransaction<FinishedTimer?> {
            val row = dao.runningTimer() ?: return@withWriteTransaction null
            if (!row.countdown().isDue(clock.millis())) return@withWriteTransaction null
            val end = row.endAtMillis!!
            val day = Instant.ofEpochMilli(end).atZone(clock.zone).toLocalDate()
            val minutes = (row.durationMillis / MINUTE).toInt()
            complete(row.skill, row.sessionKey, day, end, minutes)
            dao.deleteTimer()
            FinishedTimer(row.skill, minutes, day)
        } ?: return null
        alarm.cancel()
        notifier.notifyFinished(finished.skill, finished.minutes)
        return finished
    }

    /** Đặt lại báo thức theo dữ liệu hiện tại (sau khi khôi phục sao lưu). */
    suspend fun resetAlarm() {
        alarm.cancel()
        restoreAlarm()
    }

    /** Sau khi khởi động lại máy hoặc cập nhật app, hệ thống đã mất báo thức. */
    suspend fun restoreAlarm() {
        if (finishIfDue() != null) return
        dao.runningTimer()?.endAtMillis?.let(alarm::schedule)
    }

    private companion object {
        const val MINUTE = 60_000L
    }
}
