package com.funnylanguage.app.data.progress

import androidx.room3.withWriteTransaction
import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.db.ItemMarkEntity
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
import kotlinx.coroutines.flow.Flow

class ProgressRepository(private val db: AppDatabase, private val clock: Clock) {
    private val dao = db.progressDao()

    /**
     * Ghi một câu trả lời (trắc nghiệm, hoặc tự chấm khi ôn). Không gọi khi chỉ xem flashcard:
     * mục mới chỉ được ghi nhận ở đây.
     * Trả về trạng thái của mục trước câu trả lời này, để [recordGuess] dùng lại.
     */
    suspend fun recordAnswer(itemId: String, correct: Boolean, context: AnswerContext): ItemProgressEntity? {
        val type = ContentType.fromId(itemId)
        val today = LocalDate.now(clock)
        return db.withWriteTransaction {
            val current = dao.progress(itemId)
            if (context.updatesSchedule && current?.status != ItemStatus.KNOWN) {
                val state = current?.let {
                    SrsState(it.level, LocalDate.ofEpochDay(it.dueDay), it.wrongCount)
                }
                val mark = dao.mark(itemId)
                val next = SrsRules.answer(state, correct, today, starred = mark != null)
                // Đã ở cấp cao nhất mà vẫn đúng thì hỏi có còn khó không; sai thì thôi hỏi.
                if (mark != null) {
                    val ask = correct && current?.level == SrsRules.MAX_LEVEL
                    if (ask != mark.askUnstar) dao.upsert(mark.copy(askUnstar = ask))
                }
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
            current
        }
    }

    /**
     * "Mình đoán thôi": câu vừa trả lời đúng được tính lại như trả lời sai. [before] là trạng thái trước câu đó.
     * Áp cho cả câu luyện thêm và Thử thách, vì người học đã nhận là chưa thuộc.
     */
    suspend fun recordGuess(itemId: String, before: ItemProgressEntity?) {
        val type = ContentType.fromId(itemId)
        val today = LocalDate.now(clock)
        db.withWriteTransaction {
            if (before?.status != ItemStatus.KNOWN) {
                val state = before?.let { SrsState(it.level, LocalDate.ofEpochDay(it.dueDay), it.wrongCount) }
                val mark = dao.mark(itemId)
                val next = SrsRules.answer(state, false, today, starred = mark != null)
                if (mark?.askUnstar == true) dao.upsert(mark.copy(askUnstar = false))
                dao.upsert(
                    ItemProgressEntity(
                        itemId = itemId,
                        area = type.area,
                        type = type,
                        status = ItemStatus.LEARNING,
                        level = next.level,
                        dueDay = next.dueDate.toEpochDay(),
                        wrongCount = next.wrongCount,
                        firstSeenDay = before?.firstSeenDay ?: today.toEpochDay(),
                        lastAnsweredDay = today.toEpochDay(),
                    )
                )
            }
            dao.markLastAnswerWrong(itemId)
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
        return ReviewQueue.select(due, today, limit, dao.markedIds(type).toSet())
    }

    fun watchMark(itemId: String): Flow<ItemMarkEntity?> = dao.watchMark(itemId)

    /**
     * Đánh dấu hoặc bỏ sao. Đánh dấu một mục đang học mà lịch hẹn còn xa thì kéo về ngày mai, giữ nguyên
     * cấp. Bỏ sao giữ ngày hẹn đang có.
     */
    suspend fun setStarred(itemId: String, starred: Boolean) {
        val type = ContentType.fromId(itemId)
        val today = LocalDate.now(clock).toEpochDay()
        db.withWriteTransaction {
            if (!starred) {
                dao.deleteMark(itemId)
            } else if (dao.mark(itemId) == null) {
                dao.upsert(ItemMarkEntity(itemId, type.area, type, today))
                val current = dao.progress(itemId)
                if (current?.status == ItemStatus.LEARNING && current.dueDay > today + 1) {
                    dao.upsert(current.copy(dueDay = today + 1))
                }
            }
        }
    }

    /**
     * Hẹn ôn sớm (ngày mai) các mục đang học vừa làm sai ngoài phiên học, giữ nguyên cấp.
     * Mục chưa học hoặc đã "Biết rồi" không bị đụng tới. Trả về số mục được kéo lịch.
     */
    suspend fun reviewSoon(itemIds: Collection<String>): Int {
        val tomorrow = LocalDate.now(clock).toEpochDay() + 1
        var moved = 0
        db.withWriteTransaction {
            for (id in itemIds.toSet()) {
                val current = dao.progress(id) ?: continue
                if (current.status == ItemStatus.LEARNING && current.dueDay > tomorrow) {
                    dao.upsert(current.copy(dueDay = tomorrow))
                    moved++
                }
            }
        }
        return moved
    }

    /** Trả lời "còn khó": giữ sao và thôi hỏi cho đến lần đạt tiếp theo. */
    suspend fun keepStarred(itemId: String) {
        db.withWriteTransaction {
            dao.mark(itemId)?.let { dao.upsert(it.copy(askUnstar = false)) }
        }
    }

    /** Số mục mới đã được ghi nhận hôm nay (không tính mục "Biết rồi"). */
    suspend fun introducedToday(type: ContentType): Int =
        dao.introducedOn(type, LocalDate.now(clock).toEpochDay())
}
