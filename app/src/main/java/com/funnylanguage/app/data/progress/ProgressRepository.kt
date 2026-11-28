package com.funnylanguage.app.data.progress

import androidx.room3.withWriteTransaction
import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.db.ItemProgressEntity
import com.funnylanguage.app.data.db.ItemStatus
import com.funnylanguage.app.data.db.ReviewLogEntity
import com.funnylanguage.app.domain.AnswerContext
import com.funnylanguage.app.domain.ContentType
import com.funnylanguage.app.domain.DueItem
import com.funnylanguage.app.domain.ReviewQueue
import com.funnylanguage.app.domain.SrsRules
import com.funnylanguage.app.domain.SrsState
import java.time.Clock
import java.time.LocalDate

class ProgressRepository(private val db: AppDatabase, private val clock: Clock) {
    private val dao = db.progressDao()

    /**
     * Ghi một câu trả lời (trắc nghiệm, hoặc tự chấm khi ôn). Không gọi khi chỉ xem flashcard:
     * mục mới chỉ được ghi nhận ở đây.
     */
    suspend fun recordAnswer(itemId: String, correct: Boolean, context: AnswerContext) {
        val type = ContentType.fromId(itemId)
        val today = LocalDate.now(clock)
        db.withWriteTransaction {
            val current = dao.progress(itemId)
            if (context.updatesSchedule && current?.status != ItemStatus.KNOWN) {
                val state = current?.let {
                    SrsState(it.level, LocalDate.ofEpochDay(it.dueDay), it.wrongCount)
                }
                val next = SrsRules.answer(state, correct, today)
                dao.upsert(
                    ItemProgressEntity(
                        itemId = itemId,
                        area = type.area,
                        type = type,
                        status = ItemStatus.LEARNING,
                        level = next.level,
                        dueDay = next.dueDate.toEpochDay(),
                        wrongCount = next.wrongCount,
                        firstSeenDay = current?.firstSeenDay ?: today.toEpochDay(),
                        lastAnsweredDay = today.toEpochDay(),
                    )
                )
            }
            dao.log(
                ReviewLogEntity(
                    itemId = itemId,
                    area = type.area,
                    type = type,
                    context = context,
                    correct = correct,
                    day = today.toEpochDay(),
                    answeredAt = clock.millis(),
                )
            )
        }
    }

    /** "Biết rồi": loại mục khỏi việc học; không tính vào chỉ tiêu mục mới. */
    suspend fun markKnown(itemId: String) {
        val type = ContentType.fromId(itemId)
        val today = LocalDate.now(clock).toEpochDay()
        db.withWriteTransaction {
            val current = dao.progress(itemId)
            dao.upsert(
                ItemProgressEntity(
                    itemId = itemId,
                    area = type.area,
                    type = type,
                    status = ItemStatus.KNOWN,
                    level = current?.level ?: 0,
                    dueDay = current?.dueDay ?: today,
                    wrongCount = current?.wrongCount ?: 0,
                    firstSeenDay = current?.firstSeenDay ?: today,
                    lastAnsweredDay = today,
                )
            )
        }
    }

    /** Các mục cần ôn hôm nay, đã áp giới hạn của phiên. */
    suspend fun dueReviews(type: ContentType, limit: Int): List<DueItem> {
        val today = LocalDate.now(clock)
        val due = dao.due(type, today.toEpochDay())
            .map { DueItem(it.itemId, LocalDate.ofEpochDay(it.dueDay)) }
        return ReviewQueue.select(due, today, limit)
    }

    /** Số mục mới đã được ghi nhận hôm nay (không tính mục "Biết rồi"). */
    suspend fun introducedToday(type: ContentType): Int =
        dao.introducedOn(type, LocalDate.now(clock).toEpochDay())
}
