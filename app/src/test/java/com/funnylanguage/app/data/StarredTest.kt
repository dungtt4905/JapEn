package com.funnylanguage.app.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.funnylanguage.app.data.content.ContentImporter
import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.progress.ProgressRepository
import com.funnylanguage.app.domain.AnswerContext
import com.funnylanguage.app.domain.ContentType
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StarredTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val start = LocalDate.of(2027, 1, 10)
    private lateinit var db: AppDatabase

    private fun repo(day: LocalDate) =
        ProgressRepository(db, Clock.fixed(day.atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC))

    private suspend fun progress(id: String) = db.progressDao().progress(id)!!

    private suspend fun dueIn(id: String, from: LocalDate) = progress(id).dueDay - from.toEpochDay()

    @Before
    fun open() = runTest {
        db = AppDatabase.open(context)
        val words = (1..6).map { TestContent.jaWord("w$it") }
        ContentImporter(db, TestContent.source(1, jaWords = words)).importIfNewer()
    }

    @After
    fun close() = db.close()

    /** Trả lời đúng mỗi khi đến hạn, trả về các ngày ôn tính từ ngày học. */
    private suspend fun reviewDays(id: String, times: Int): List<Long> {
        var day = start
        return (1..times).map {
            repo(day).recordAnswer(id, true, AnswerContext.SCHEDULED)
            day = LocalDate.ofEpochDay(progress(id).dueDay)
            day.toEpochDay() - start.toEpochDay()
        }
    }

    @Test
    fun starredItemsComeBackMoreOften() = runTest {
        repo(start).setStarred("j:w1", true)
        assertEquals(listOf<Long>(1, 3, 7, 13, 23, 37, 51), reviewDays("j:w1", 7))
        assertEquals(listOf<Long>(1, 4, 11, 25, 55, 115, 175), reviewDays("j:w2", 7))
    }

    @Test
    fun starringPullsAFarReviewToTomorrowAndKeepsLevel() = runTest {
        reviewDays("j:w1", 5)
        val before = progress("j:w1")
        val today = start.plusDays(30)
        repo(today).setStarred("j:w1", true)
        assertEquals(1, dueIn("j:w1", today))
        assertEquals(before.level, progress("j:w1").level)

        // Bỏ sao giữ ngày hẹn; lần trả lời sau dùng lịch bình thường.
        repo(today).setStarred("j:w1", false)
        assertEquals(1, dueIn("j:w1", today))
        repo(today.plusDays(1)).recordAnswer("j:w1", true, AnswerContext.SCHEDULED)
        assertEquals(60, dueIn("j:w1", today.plusDays(1)))
    }

    @Test
    fun starringAnUnstartedItemDoesNotStartIt() = runTest {
        repo(start).setStarred("j:w1", true)
        assertNull(db.progressDao().progress("j:w1"))
        assertEquals(0, repo(start).introducedToday(ContentType.JA_WORD))
    }

    @Test
    fun asksToUnstarOnlyAfterSucceedingAtTheTopLevel() = runTest {
        val repo = repo(start)
        repo.setStarred("j:w1", true)
        suspend fun asked() = db.progressDao().mark("j:w1")!!.askUnstar
        // Sáu lần đúng đưa lên cấp cao nhất; lần đúng tiếp theo mới hỏi.
        repeat(6) { repo.recordAnswer("j:w1", true, AnswerContext.SCHEDULED) }
        assertEquals(false, asked())
        repo.recordAnswer("j:w1", true, AnswerContext.SCHEDULED)
        assertEquals(true, asked())
        repo.keepStarred("j:w1")
        assertEquals(false, asked())
        repo.recordAnswer("j:w1", true, AnswerContext.SCHEDULED)
        assertEquals(true, asked())
        repo.recordAnswer("j:w1", false, AnswerContext.SCHEDULED)
        assertEquals(false, asked())
    }

    @Test
    fun overflowingReviewsGiveStarredItemsAtMostHalf() = runTest {
        // w1..w6 đến hạn theo thứ tự tên; ba từ cuối được đánh dấu sao.
        (1..6).forEach { repo(start.plusDays(it.toLong())).recordAnswer("j:w$it", true, AnswerContext.SCHEDULED) }
        listOf("j:w4", "j:w5", "j:w6").forEach { repo(start).setStarred(it, true) }
        val later = repo(start.plusDays(30))
        val picked = later.dueReviews(ContentType.JA_WORD, 4).map { it.id }.toSet()
        assertEquals(setOf("j:w1", "j:w2"), picked.filter { it < "j:w4" }.toSet())
        assertEquals(2, picked.count { it >= "j:w4" })
    }
}
