package com.funnylanguage.app.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.funnylanguage.app.data.backup.BackupException
import com.funnylanguage.app.data.backup.BackupRepository
import com.funnylanguage.app.data.backup.ReportExport
import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.imports.SheetImport
import com.funnylanguage.app.data.imports.SheetRow
import com.funnylanguage.app.data.study.CustomRepository
import com.funnylanguage.app.domain.VocabFormat
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import com.funnylanguage.app.data.db.RunningTimerEntity
import com.funnylanguage.app.data.db.SkillScheduleEntity
import com.funnylanguage.app.data.db.WeeklyGoalEntity
import com.funnylanguage.app.data.db.MilestoneShownEntity
import com.funnylanguage.app.data.progress.ProgressRepository
import com.funnylanguage.app.data.settings.SettingsRepository
import com.funnylanguage.app.data.study.HabitRepository
import com.funnylanguage.app.data.study.ReportedItem
import com.funnylanguage.app.domain.ActivityKind
import com.funnylanguage.app.domain.AnswerContext
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.CustomAmount
import com.funnylanguage.app.domain.Habit
import com.funnylanguage.app.domain.N2Skill
import com.funnylanguage.app.domain.Reminder
import com.funnylanguage.app.domain.StudyLevel
import com.funnylanguage.app.domain.TimerMinutes
import java.io.File
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BackupTest {
    @get:Rule val folder = TemporaryFolder()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val day = LocalDate.of(2027, 5, 10)
    private val clock = Clock.fixed(day.atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private var installs = 0

    private inner class Install {
        val db = AppDatabase.open(context, "install${++installs}.db")
        val settings = SettingsRepository(
            PreferenceDataStoreFactory.create(scope = scope) { File(folder.root, "s$installs.preferences_pb") }
        )
        val progress = ProgressRepository(db, clock)
        val habits = HabitRepository(db, clock)
        val backup = BackupRepository(db, settings, clock)
    }

    private lateinit var old: Install

    /** Ghi dữ liệu vào mọi bảng tiến độ và mọi cài đặt. */
    @Before
    fun fill() = runBlocking<Unit> {
        old = Install()
        old.progress.recordAnswer("j:a:a", true, AnswerContext.SCHEDULED)
        old.progress.recordAnswer("e:b", false, AnswerContext.SCHEDULED)
        old.progress.markKnown("n:c")
        old.progress.setStarred("e:b", true)
        old.db.progressDao().upsert(com.funnylanguage.app.data.db.MeaningOverrideEntity("j:a:a", "của tôi", null, 5))
        old.db.progressDao().upsert(
            com.funnylanguage.app.data.db.IssueReportEntity("g:q", Area.EN, "ghi chú \"nháy\", phẩy", 6)
        )
        val yesterday = day.minusDays(1)
        old.habits.log(ActivityKind.JA_VOCAB, "a", yesterday, 1, 0)
        old.habits.log(ActivityKind.N2_READING, "timer:1", yesterday, 2, 20)
        old.habits.log(ActivityKind.EN_VOCAB, "b", day, 3, 0)
        old.habits.log(ActivityKind.TOEIC_GRAMMAR, "c", day, 4, 0)
        val habitDao = old.db.habitDao()
        habitDao.upsert(SkillScheduleEntity(0, 2, day.toEpochDay(), N2Skill.LISTENING))
        habitDao.upsert(RunningTimerEntity(0, "timer:9", N2Skill.LISTENING, 600_000, null, 120_000))
        habitDao.upsert(WeeklyGoalEntity(Habit.TOEIC, 3))
        habitDao.upsert(MilestoneShownEntity(Area.JA, 7, 1))
        old.settings.setLevel(Area.JA, StudyLevel.CUSTOM)
        old.settings.setCustom(Area.JA, CustomAmount(9, 0))
        old.settings.setLevel(Area.EN, StudyLevel.FREE)
        old.settings.setShowFurigana(false)
        old.settings.setTimerMinutes(TimerMinutes(15, 25, 45))
        old.settings.setReminder(Habit.TOEIC, Reminder(true, 6 * 60 + 5))
        val custom = CustomRepository(old.db, clock)
        val topic = custom.createTopic("N1")
        custom.importVocab(topic.id, VocabFormat.JAPANESE, SheetImport.vocab(vocabRows, VocabFormat.JAPANESE).items)
        custom.importQuiz(topic.id, SheetImport.quiz(quizRows).items)
        old.progress.recordAnswer(custom.words(topic.id)[0].id, true, AnswerContext.SCHEDULED)
    }

    private val vocabRows = listOf(SheetRow(1, listOf("Từ", "Nghĩa")), SheetRow(2, listOf("概念", "khái niệm")))
    private val quizRows = listOf(
        SheetRow(1, listOf("Câu hỏi", "A", "B", "C", "D", "Đáp án")),
        SheetRow(2, listOf("q", "1", "2", "3", "4", "B")),
    )

    /** Khôi phục file của bản 1.5 trở về trước không được làm mất chủ đề tự import. */
    @Test
    fun oldBackupKeepsCustomTopics() = runBlocking<Unit> {
        val full = Json.parseToJsonElement(old.backup.export()).jsonObject
        val oldFile = JsonObject(
            full.filterKeys { !it.startsWith("custom") && it != "marks" }.mapValues { (key, value) ->
                when (key) {
                    "formatVersion" -> JsonPrimitive(1)
                    "progress", "reviews" -> JsonArray(
                        value.jsonArray.filter { it.jsonObject.getValue("area").jsonPrimitive.content != "CUSTOM" }
                    )
                    else -> value
                }
            }
        ).toString()
        val custom = CustomRepository(old.db, clock)
        val topic = custom.topics().single()
        val wordId = custom.words(topic.id).single().id

        old.backup.restore(old.backup.parse(oldFile))

        assertEquals(listOf("N1"), custom.topics().map { it.name })
        assertEquals(1, custom.questions(topic.id).size)
        assertEquals(1, old.db.progressDao().progress(wordId)?.level)
        assertEquals(1, old.db.progressDao().logsFor(wordId).size)
        assertEquals(1, old.db.progressDao().progress("j:a:a")?.level)
    }

    /** File của bản 2.0 trở về trước không biết đánh dấu sao: khôi phục nó không làm mất sao. */
    @Test
    fun backupWithoutStarsKeepsCurrentStars() = runBlocking<Unit> {
        val full = Json.parseToJsonElement(old.backup.export()).jsonObject
        val older = JsonObject(full.filterKeys { it != "marks" } + ("formatVersion" to JsonPrimitive(2))).toString()
        old.progress.setStarred("j:a:a", true)
        old.backup.restore(old.backup.parse(older))
        assertEquals(listOf("e:b"), old.db.progressDao().marks(Area.EN).map { it.itemId })
        assertEquals(listOf("j:a:a"), old.db.progressDao().marks(Area.JA).map { it.itemId })
    }

    @After
    fun close() {
        old.db.close()
        scope.cancel()
    }

    @Test
    fun reinstallAndImportRestoresEverything() = runBlocking<Unit> {
        val file = old.backup.export()
        val before = old.habits.overview()
        val fresh = Install()
        fresh.backup.restore(fresh.backup.parse(file))

        assertEquals(file, fresh.backup.export())
        assertEquals(old.settings.settings.first(), fresh.settings.settings.first())
        // Lịch thói quen, tỷ lệ hoàn thành và chuỗi ngày khớp sau khi nhập.
        assertEquals(before, fresh.habits.overview())
        assertEquals(1, fresh.db.progressDao().progress("j:a:a")?.level)
        assertEquals(2, fresh.habits.streak(Area.JA).current + fresh.habits.streak(Area.EN).current)
        // Tiếp tục ghi được sau khi nhập (khóa tự tăng không đụng nhau).
        fresh.progress.recordAnswer("j:a:a", true, AnswerContext.SCHEDULED)
        assertTrue(fresh.habits.log(ActivityKind.N2_GRAMMAR, "mới", day, 7, 0))
        fresh.db.close()
    }

    @Test
    fun importReplacesCurrentProgress() = runBlocking<Unit> {
        val file = old.backup.export()
        val other = Install()
        other.progress.recordAnswer("j:z:z", true, AnswerContext.SCHEDULED)
        other.settings.setReminder(Habit.JA_VOCAB, Reminder(true, 1))
        other.backup.restore(other.backup.parse(file))
        assertNull(other.db.progressDao().progress("j:z:z"))
        assertEquals(old.settings.settings.first(), other.settings.settings.first())
        other.db.close()
    }

    @Test
    fun everyProgressTableIsInTheBackup() {
        val schema = File("schemas/com.funnylanguage.app.data.db.AppDatabase/4.json").readText()
        val tables = Regex("\"tableName\": \"([a-z_]+)\"").findAll(schema).map { it.groupValues[1] }.toSet()
        val content = setOf(
            "ja_word", "en_word", "grammar_pattern", "grammar_question", "toeic_topic", "toeic_question",
            "content_meta",
        )
        assertEquals(
            setOf(
                "item_progress", "review_log", "meaning_override", "issue_report", "activity_log",
                "skill_schedule", "running_timer", "weekly_goal", "milestone_shown",
                "custom_topic", "custom_word", "custom_question", "item_mark",
            ),
            tables - content,
        )
        // Mỗi bảng tiến độ ứng với một danh sách trong file.
        val keys = runBlocking { Json.parseToJsonElement(old.backup.export()).jsonObject }
        listOf(
            "progress", "reviews", "meaningOverrides", "reports", "activities", "skillSchedule", "runningTimer",
            "weeklyGoals", "milestones", "customTopics", "customWords", "customQuestions", "marks",
        ).forEach { key -> assertTrue(key, keys.getValue(key).toString().length > 4) }
        assertEquals("com.funnylanguage.app", keys.getValue("app").jsonPrimitive.content)
    }

    @Test
    fun badFilesAreRejectedWithoutTouchingData() = runBlocking<Unit> {
        val file = old.backup.export()
        listOf(
            "",
            "không phải json",
            "[1,2]",
            "{}",
            file.dropLast(20),
            file.replace("\"formatVersion\":3", "\"formatVersion\":4"),
            // File cũ thì không thể chứa chủ đề tự import.
            file.replace("\"formatVersion\":3", "\"formatVersion\":1"),
            file.replace("\"topicId\":\"", "\"topicId\":\"x"),
            file.replace("com.funnylanguage.app", "com.khac"),
            file.replace("\"level\":1", "\"level\":99"),
            file.replace("\"itemId\":\"j:a:a\"", "\"itemId\":\"x\""),
            file.replace("\"sessionKey\":\"b\"", "\"sessionKey\":\"a\""),
            file.replace("\"daysPerWeek\":3", "\"daysPerWeek\":0"),
            file.replace("\"minuteOfDay\":365", "\"minuteOfDay\":5000"),
        ).forEachIndexed { i, bad ->
            val error = runCatching { old.backup.parse(bad) }.exceptionOrNull()
            assertTrue("trường hợp $i: $error", error is BackupException)
        }
        assertEquals(file, old.backup.export())
    }

    @Test
    fun expiredRunningTimerIsNotRestored() = runBlocking<Unit> {
        old.db.habitDao().upsert(RunningTimerEntity(0, "timer:old", N2Skill.READING, 600_000, 1_000, null))
        val fresh = Install()
        fresh.backup.restore(fresh.backup.parse(old.backup.export()))
        assertNull(fresh.db.habitDao().runningTimer())
        fresh.db.close()
    }

    @Test
    fun reportCsvEscapesCells() {
        val csv = ReportExport.csv(
            listOf(ReportedItem("g:q", "Câu \"A\", B", "dòng 1\ndòng 2", 0)),
            ZoneOffset.UTC,
        )
        assertEquals(
            "\uFEFFid,muc,ghi_chu,ngay_bao\r\n" +
                "\"g:q\",\"Câu \"\"A\"\", B\",\"dòng 1\ndòng 2\",\"1970-01-01 00:00\"\r\n",
            csv,
        )
    }
}
