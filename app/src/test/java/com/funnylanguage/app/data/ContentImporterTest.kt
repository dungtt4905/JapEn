package com.funnylanguage.app.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.funnylanguage.app.data.content.ContentException
import com.funnylanguage.app.data.content.ContentImporter
import com.funnylanguage.app.data.content.ContentParser
import com.funnylanguage.app.data.content.ImportResult
import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.progress.ProgressRepository
import com.funnylanguage.app.domain.AnswerContext
import com.funnylanguage.app.domain.ContentType
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ContentImporterTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val clock = Clock.fixed(Instant.parse("2027-01-10T08:00:00Z"), ZoneOffset.UTC)
    private lateinit var db: AppDatabase

    @Before
    fun open() {
        db = AppDatabase.open(context)
    }

    @After
    fun close() = db.close()

    @Test
    fun importsOnceAndSkipsSameOrOlderVersion() = runTest {
        val v2 = TestContent.source(2, jaWords = listOf(TestContent.jaWord("a")), enWords = listOf(TestContent.enWord("b")))
        assertEquals(ImportResult.IMPORTED, ContentImporter(db, v2).importIfNewer())
        assertEquals(ImportResult.UP_TO_DATE, ContentImporter(db, v2).importIfNewer())
        val older = TestContent.source(1)
        assertEquals(ImportResult.UP_TO_DATE, ContentImporter(db, older).importIfNewer())
        assertEquals(1, db.contentDao().jaWordCount())
        assertEquals(1, db.contentDao().enWordCount())
    }

    @Test
    fun updateUpsertsByIdAndKeepsProgress() = runTest {
        val words = listOf(TestContent.jaWord("keep", "cũ"), TestContent.jaWord("gone"))
        ContentImporter(db, TestContent.source(1, jaWords = words)).importIfNewer()
        val progress = ProgressRepository(db, clock)
        progress.recordAnswer("j:keep", true, AnswerContext.SCHEDULED)
        progress.recordAnswer("j:gone", true, AnswerContext.SCHEDULED)
        val before = db.progressDao().progress("j:keep")

        val next = listOf(TestContent.jaWord("keep", "mới"), TestContent.jaWord("added"))
        ContentImporter(db, TestContent.source(2, jaWords = next)).importIfNewer()

        assertEquals("mới", db.contentDao().jaWord("j:keep")?.meaningVi)
        assertEquals(before, db.progressDao().progress("j:keep"))
        // Mục bị bỏ chỉ bị đánh dấu retired; tiến độ vẫn còn.
        assertTrue(db.contentDao().jaWord("j:gone")!!.retired)
        assertEquals(1, db.progressDao().progress("j:gone")?.level)
        assertEquals(2, db.contentDao().jaWordCount())
    }

    @Test
    fun retiredItemsAreNotReviewedAndComeBackWithProgress() = runTest {
        val both = listOf(TestContent.jaWord("a"), TestContent.jaWord("b"))
        ContentImporter(db, TestContent.source(1, jaWords = both)).importIfNewer()
        val progress = ProgressRepository(db, clock)
        progress.recordAnswer("j:a", false, AnswerContext.SCHEDULED)
        progress.recordAnswer("j:b", false, AnswerContext.SCHEDULED)
        val later = ProgressRepository(db, Clock.offset(clock, java.time.Duration.ofDays(2)))

        ContentImporter(db, TestContent.source(2, jaWords = both.take(1))).importIfNewer()
        assertEquals(listOf("j:a"), later.dueReviews(ContentType.JA_WORD, 20).map { it.id })

        ContentImporter(db, TestContent.source(3, jaWords = both)).importIfNewer()
        assertEquals(listOf("j:a", "j:b"), later.dueReviews(ContentType.JA_WORD, 20).map { it.id })
    }

    @Test
    fun invalidUpdateLeavesExistingContentUntouched() = runTest {
        ContentImporter(db, TestContent.source(1, jaWords = listOf(TestContent.jaWord("a")))).importIfNewer()
        val duplicated = TestContent.source(2, jaWords = listOf(TestContent.jaWord("b"), TestContent.jaWord("b")))
        val error = runCatching { ContentImporter(db, duplicated).importIfNewer() }.exceptionOrNull()
        assertTrue(error is ContentException)
        assertEquals(1, db.contentDao().contentVersion())
        assertEquals(false, db.contentDao().jaWord("j:a")?.retired)
        assertEquals(null, db.contentDao().jaWord("j:b"))
    }

    @Test
    fun dataSurvivesReopeningTheDatabase() = runTest {
        ContentImporter(db, TestContent.source(1, jaWords = listOf(TestContent.jaWord("a")))).importIfNewer()
        ProgressRepository(db, clock).recordAnswer("j:a", true, AnswerContext.SCHEDULED)
        db.close()
        db = AppDatabase.open(context)
        ContentImporter(db, TestContent.source(2, jaWords = listOf(TestContent.jaWord("a", "mới")))).importIfNewer()
        assertEquals(1, db.progressDao().progress("j:a")?.level)
        assertEquals("mới", db.contentDao().jaWord("j:a")?.meaningVi)
    }

    @Test
    fun parserRejectsBadContent() {
        fun parse(item: String) {
            val parser = ContentParser(TestContent.source(1, jaWords = listOf(item)))
            parser.parse(parser.manifest())
        }
        val good = TestContent.jaWord("a")
        parse(good)
        listOf(
            good.replace("\"j:a\"", "\"e:a\""),
            good.replace("\"kana\":\"かな\"", "\"kana\":\" \""),
            good.replace("\"target\":\"a\"", "\"target\":\"không có\""),
            good.replace("\"pos\":\"noun\",", ""),
        ).forEach { bad ->
            assertThrows(ContentException::class.java) { parse(bad) }
        }
    }

    @Test
    fun grammarContentIsParsedAndImported() = runTest {
        val question = """{"id":"n:p#1","prompt":"問","options":["1","2","3","4"],"answerIndex":0,"explanation":"x"}"""
        val files = mapOf(
            "manifest.json" to """{"version":1,"files":[
                {"type":"n2_pattern","path":"n.json"},
                {"type":"toeic_topic","path":"t.json"},
                {"type":"toeic_question","path":"q.json"}]}""",
            "n.json" to """{"items":[{"id":"n:p","pattern":"p","meaningVi":"m","connection":"c","notes":"",
                "confusables":[{"pattern":"q","difference":"d"}],
                "examples":[{"text":"pの例","translation":"v","target":"p"}],"questions":[$question]}]}""",
            "t.json" to """{"items":[{"id":"g:topic:tense","name":"Thì","structure":"S + V"}]}""",
            "q.json" to """{"items":[{"id":"g:q1","topicId":"g:topic:tense","prompt":"He ___.",
                "options":["a","b","c","d"],"answerIndex":3,"explanation":"x","note":"n","structure":"s"}]}""",
        )
        val parser = ContentParser(TestContent.files(files))
        val bundle = parser.parse(parser.manifest())
        assertEquals(listOf("n:p#1"), bundle.grammarQuestions.map { it.id })
        assertEquals(listOf("g:q1"), bundle.toeicQuestions.map { it.id })

        val badAnswer = files + ("q.json" to files.getValue("q.json").replace("\"answerIndex\":3", "\"answerIndex\":4"))
        val badParser = ContentParser(TestContent.files(badAnswer))
        assertThrows(ContentException::class.java) { badParser.parse(badParser.manifest()) }

        ContentImporter(db, TestContent.files(files)).importIfNewer()
        assertEquals(1, db.contentDao().patternCount())
        assertEquals(1, db.contentDao().toeicQuestionCount())
    }

    /** Nội dung đóng gói thật trong app phải luôn đọc được. */
    @Test
    fun packagedAssetsParse() = runTest {
        val parser = ContentParser { path ->
            context.assets.open("content/$path").bufferedReader().use { it.readText() }
        }
        parser.parse(parser.manifest())
    }
}
