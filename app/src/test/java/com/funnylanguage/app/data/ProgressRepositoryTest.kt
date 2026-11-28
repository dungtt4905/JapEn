package com.funnylanguage.app.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.funnylanguage.app.data.content.ContentImporter
import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.db.ItemStatus
import com.funnylanguage.app.data.progress.ProgressRepository
import com.funnylanguage.app.domain.AnswerContext
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.ContentType
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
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
class ProgressRepositoryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val day1 = LocalDate.of(2027, 1, 10)
    private lateinit var db: AppDatabase

    private fun repo(day: LocalDate, zone: ZoneId = ZoneOffset.UTC) =
        ProgressRepository(db, Clock.fixed(day.atTime(12, 0).atZone(zone).toInstant(), zone))

    @Before
    fun open() = runTest {
        db = AppDatabase.open(context)
        val ja = (1..30).map { TestContent.jaWord("w%02d".format(it)) }
        ContentImporter(db, TestContent.source(1, jaWords = ja, enWords = listOf(TestContent.enWord("x")))).importIfNewer()
    }

    @After
    fun close() = db.close()

    @Test
    fun newItemIsRecordedOnlyByAnAnswer() = runTest {
        val repo = repo(day1)
        assertNull(db.progressDao().progress("j:w01"))
        assertEquals(0, repo.introducedToday(ContentType.JA_WORD))
        repo.recordAnswer("j:w01", true, AnswerContext.SCHEDULED)
        val progress = db.progressDao().progress("j:w01")!!
        assertEquals(1, progress.level)
        assertEquals(day1.plusDays(1).toEpochDay(), progress.dueDay)
        assertEquals(1, repo.introducedToday(ContentType.JA_WORD))
        assertEquals(0, repo(day1.plusDays(1)).introducedToday(ContentType.JA_WORD))
    }

    @Test
    fun retryChallengeAndPracticeNeverChangeSchedule() = runTest {
        val repo = repo(day1)
        repo.recordAnswer("j:w01", false, AnswerContext.SCHEDULED)
        val before = db.progressDao().progress("j:w01")
        listOf(AnswerContext.RETRY, AnswerContext.CHALLENGE, AnswerContext.PRACTICE).forEach {
            repo.recordAnswer("j:w01", true, it)
            repo.recordAnswer("j:w01", false, it)
            repo.recordAnswer("j:w02", true, it)
        }
        assertEquals(before, db.progressDao().progress("j:w01"))
        assertNull(db.progressDao().progress("j:w02"))
        assertEquals(7, db.progressDao().logsFor("j:w01").size)
    }

    @Test
    fun wrongAnswersAccumulateAndFirstSeenDayIsKept() = runTest {
        repo(day1).recordAnswer("j:w01", false, AnswerContext.SCHEDULED)
        repo(day1.plusDays(1)).recordAnswer("j:w01", false, AnswerContext.SCHEDULED)
        val progress = db.progressDao().progress("j:w01")!!
        assertEquals(2, progress.wrongCount)
        assertEquals(day1.toEpochDay(), progress.firstSeenDay)
        assertEquals(day1.plusDays(1).toEpochDay(), progress.lastAnsweredDay)
    }

    @Test
    fun reviewLimitTakesMostOverdueAndLeavesTheRest() = runTest {
        // w30 học sớm nhất nên quá hạn lâu nhất.
        (1..30).forEach { n ->
            repo(day1.minusDays(n.toLong())).recordAnswer("j:w%02d".format(n), true, AnswerContext.SCHEDULED)
        }
        val repo = repo(day1)
        val session = repo.dueReviews(ContentType.JA_WORD, 20)
        assertEquals((30 downTo 11).map { "j:w%02d".format(it) }, session.map { it.id })
        session.forEach { repo.recordAnswer(it.id, true, AnswerContext.SCHEDULED) }
        assertEquals((10 downTo 1).map { "j:w%02d".format(it) }, repo.dueReviews(ContentType.JA_WORD, 20).map { it.id })
    }

    @Test
    fun knownItemLeavesStudyAndDoesNotCountAsNew() = runTest {
        val repo = repo(day1)
        repo.markKnown("j:w01")
        assertEquals(ItemStatus.KNOWN, db.progressDao().progress("j:w01")?.status)
        assertEquals(0, repo.introducedToday(ContentType.JA_WORD))
        assertEquals(emptyList<Any>(), repo(day1.plusDays(100)).dueReviews(ContentType.JA_WORD, 20))
        repo.recordAnswer("j:w01", false, AnswerContext.SCHEDULED)
        assertEquals(ItemStatus.KNOWN, db.progressDao().progress("j:w01")?.status)
    }

    @Test
    fun areasDoNotMix() = runTest {
        val repo = repo(day1)
        repo.recordAnswer("j:w01", false, AnswerContext.SCHEDULED)
        repo.recordAnswer("e:x", false, AnswerContext.SCHEDULED)
        assertEquals(1, repo.introducedToday(ContentType.JA_WORD))
        assertEquals(1, repo.introducedToday(ContentType.EN_WORD))
        val later = repo(day1.plusDays(1))
        assertEquals(listOf("j:w01"), later.dueReviews(ContentType.JA_WORD, 20).map { it.id })
        assertEquals(listOf("e:x"), later.dueReviews(ContentType.EN_WORD, 20).map { it.id })
        assertEquals(Area.EN, db.progressDao().progress("e:x")?.area)
    }

    @Test
    fun dayFollowsLocalTimeAcrossMidnight() = runTest {
        val zone = ZoneId.of("Asia/Ho_Chi_Minh")
        fun at(utc: String) = ProgressRepository(db, Clock.fixed(Instant.parse(utc), zone))
        at("2027-01-10T16:59:00Z").recordAnswer("j:w01", true, AnswerContext.SCHEDULED) // 23:59 ngày 10
        at("2027-01-10T17:01:00Z").recordAnswer("j:w02", true, AnswerContext.SCHEDULED) // 00:01 ngày 11
        assertEquals(day1.toEpochDay(), db.progressDao().progress("j:w01")?.firstSeenDay)
        assertEquals(day1.plusDays(1).toEpochDay(), db.progressDao().progress("j:w02")?.firstSeenDay)
    }
}
