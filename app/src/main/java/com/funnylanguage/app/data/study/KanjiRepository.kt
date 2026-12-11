package com.funnylanguage.app.data.study

import com.funnylanguage.app.data.db.ActivityLogEntity
import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.db.ItemProgressEntity
import com.funnylanguage.app.data.db.ItemStatus
import com.funnylanguage.app.data.progress.ProgressRepository
import com.funnylanguage.app.data.settings.SettingsRepository
import com.funnylanguage.app.domain.ActivityKind
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.ContentType
import com.funnylanguage.app.domain.DailyQuota
import com.funnylanguage.app.domain.JlptLevel
import com.funnylanguage.app.domain.Kanji
import com.funnylanguage.app.domain.KanjiRules
import com.funnylanguage.app.domain.QuotaRules
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.first

data class KanjiOverview(
    val level: JlptLevel,
    val quota: DailyQuota,
    /** Số chữ của cấp đang học. */
    val total: Int,
    /** Số chữ của cấp đang học đã gặp, tính cả chữ "Biết rồi". */
    val started: Int,
    val newToday: Int,
    val dueNow: Int,
    val doneToday: Boolean,
    val finishDate: LocalDate?,
)

/**
 * Phần Chiết tự của khu tiếng Nhật. Lịch ôn tách khỏi từ vựng; học xong phiên là xong thói quen chiết tự.
 * Như từ vựng: cấp độ quyết định chữ mới và tiến độ, còn chữ đã học ở cấp khác vẫn đến hạn ôn.
 */
class KanjiRepository(
    private val db: AppDatabase,
    private val progress: ProgressRepository,
    private val settings: SettingsRepository,
    private val clock: Clock,
) {
    private val content = db.contentDao()
    private val dao = db.progressDao()

    private fun today() = LocalDate.now(clock).toEpochDay()

    /** Chữ của mọi cấp, theo thứ tự trong tài liệu. */
    suspend fun all(): List<Kanji> = content.kanji().map {
        Kanji(it.id, it.kanji, it.hanViet, it.meaning, it.onReading, it.mnemonics, it.level)
    }

    suspend fun level(): JlptLevel = settings.settings.first().studyLevel

    private suspend fun quota(): DailyQuota {
        val chosen = settings.settings.first().area(Area.JA)
        return KanjiRules.quota(chosen.level, chosen.custom)
    }

    suspend fun states(): Map<String, ItemProgressEntity> =
        dao.allProgress(ContentType.KANJI).associateBy { it.itemId }

    private suspend fun unstarted(all: List<Kanji>): List<Kanji> {
        val level = level()
        val started = states().keys
        return all.filter { it.level == level && it.id !in started }
    }

    /** [extra] là "Học thêm": lấy thêm một lượt chữ mới đúng bằng chỉ tiêu. */
    suspend fun plan(extra: Boolean): SessionPlan {
        val quota = quota()
        val count = if (extra) quota.newWords
        else QuotaRules.remainingNew(quota.newWords, progress.introducedToday(ContentType.KANJI))
        return SessionPlan(
            newIds = unstarted(all()).take(count).map { it.id },
            reviewIds = progress.dueReviews(ContentType.KANJI, quota.reviewLimit).map { it.id },
        )
    }

    /** Chữ thế chỗ khi người dùng bấm "Biết rồi"; bỏ qua các chữ đã nằm trong phiên. */
    suspend fun replacement(inSession: Collection<String>): String? =
        unstarted(all()).firstOrNull { it.id !in inSession }?.id

    /** Hôm nay đã trả lời câu chiết tự nào chưa; quyết định phiên rỗng có tính là hoàn thành. */
    suspend fun answeredToday(): Boolean = dao.answersOn(ContentType.KANJI, today()) > 0

    /** Ghi nhận đã học xong phiên chiết tự của ngày. Gọi nhiều lần chỉ ghi một lần mỗi ngày. */
    suspend fun completeSession() {
        val day = today()
        dao.logActivity(
            ActivityLogEntity(
                sessionKey = "${ActivityKind.JA_KANJI.name}:$day",
                kind = ActivityKind.JA_KANJI,
                area = Area.JA,
                day = day,
                completedAt = clock.millis(),
                minutes = 0,
            )
        )
    }

    /** Xem [StudyRepository.familiarity]. */
    suspend fun familiarity(): Map<String, Int> {
        val since = today() - 7
        return states().mapValues { if (it.value.lastAnsweredDay >= since) 0 else 1 }
    }

    suspend fun overview(): KanjiOverview {
        val today = today()
        val level = level()
        val quota = quota()
        val all = all()
        val rows = states()
        val current = all.filter { it.level == level }
        val started = current.count { it.id in rows }
        val ids = all.mapTo(HashSet()) { it.id }
        val due = rows.values.count { it.status == ItemStatus.LEARNING && it.dueDay <= today && it.itemId in ids }
        val introduced = progress.introducedToday(ContentType.KANJI)
        val newToday = minOf(QuotaRules.remainingNew(quota.newWords, introduced), current.size - started)
        return KanjiOverview(
            level = level,
            quota = quota,
            total = current.size,
            started = started,
            newToday = newToday,
            dueNow = due,
            doneToday = newToday == 0 && due == 0 && dao.answersOn(ContentType.KANJI, today) > 0,
            finishDate = QuotaRules.finishDate(current.size - started, quota.newWords, introduced, LocalDate.now(clock)),
        )
    }
}
