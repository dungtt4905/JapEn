package com.funnylanguage.app.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.imports.SheetImport
import com.funnylanguage.app.data.imports.SheetRow
import com.funnylanguage.app.data.progress.ProgressRepository
import com.funnylanguage.app.data.settings.SettingsRepository
import com.funnylanguage.app.data.study.CustomRepository
import com.funnylanguage.app.data.study.HabitRepository
import com.funnylanguage.app.data.study.ImportCount
import com.funnylanguage.app.data.study.StudyRepository
import com.funnylanguage.app.data.study.TopicException
import com.funnylanguage.app.domain.AnswerContext
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.ContentType
import com.funnylanguage.app.domain.CopyText
import com.funnylanguage.app.domain.QuestionKind
import com.funnylanguage.app.domain.QuizGenerator
import com.funnylanguage.app.domain.VocabFormat
import com.funnylanguage.app.ui.session.CustomQuizState
import com.funnylanguage.app.ui.session.CustomQuizViewModel
import com.funnylanguage.app.ui.session.SessionScreenState
import com.funnylanguage.app.ui.session.SessionViewModel
import com.funnylanguage.app.ui.session.TopicDeck
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class CustomTopicTest {
    @get:Rule val folder = TemporaryFolder()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val clock = Clock.fixed(
        LocalDate.of(2027, 3, 1).atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC,
    )
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private lateinit var db: AppDatabase
    private lateinit var custom: CustomRepository
    private lateinit var progress: ProgressRepository
    private lateinit var study: StudyRepository

    @Before
    fun open() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = AppDatabase.open(context)
        custom = CustomRepository(db, clock)
        progress = ProgressRepository(db, clock)
        val settings = SettingsRepository(
            PreferenceDataStoreFactory.create(scope = scope) { File(folder.root, "s.preferences_pb") }
        )
        study = StudyRepository(db, progress, settings, clock)
    }

    @After
    fun close() {
        db.close()
        scope.cancel()
        Dispatchers.resetMain()
    }

    private fun vocab(vararg words: Pair<String, String>, format: VocabFormat = VocabFormat.OTHER) =
        SheetImport.vocab(
            listOf(SheetRow(1, listOf("Từ", "Nghĩa"))) +
                words.mapIndexed { i, (word, meaning) -> SheetRow(i + 2, listOf(word, meaning)) },
            format,
        ).items

    private fun quiz(count: Int) = SheetImport.quiz(
        listOf(SheetRow(1, listOf("Câu hỏi", "A", "B", "C", "D", "Đáp án"))) +
            (1..count).map { SheetRow(it + 1, listOf("câu $it", "đúng", "x", "y", "z", "A")) }
    ).items

    private val five = arrayOf("a" to "một", "b" to "hai", "c" to "ba", "d" to "bốn", "e" to "năm")

    @Test
    fun topicNamesAreRequiredAndUnique() = runBlocking<Unit> {
        custom.createTopic("  N1 ")
        listOf("", "   ", "n1", "x".repeat(41)).forEach { name ->
            assertTrue(name, runCatching { custom.createTopic(name) }.exceptionOrNull() is TopicException)
        }
        val other = custom.createTopic("IELTS")
        assertTrue(runCatching { custom.rename(other.id, "N1") }.exceptionOrNull() is TopicException)
        custom.rename(other.id, "ielts")
        assertEquals(listOf("N1", "ielts").toSet(), custom.topics().map { it.name }.toSet())
    }

    @Test
    fun reimportUpdatesKeepsProgressAndNeverDeletes() = runBlocking<Unit> {
        val topic = custom.createTopic("N1")
        val first = vocab("a" to "một", "b" to "hai")
        assertEquals(ImportCount(2, 0), custom.previewVocab(topic.id, first))
        assertTrue(custom.words(topic.id).isEmpty())
        assertEquals(ImportCount(2, 0), custom.importVocab(topic.id, VocabFormat.OTHER, first))
        val a = custom.words(topic.id)[0]
        progress.recordAnswer(a.id, true, AnswerContext.SCHEDULED)
        val before = db.progressDao().progress(a.id)

        val next = vocab("c" to "ba", "A" to "một (mới)")
        assertEquals(ImportCount(1, 1), custom.previewVocab(topic.id, next))
        assertEquals(ImportCount(1, 1), custom.importVocab(topic.id, VocabFormat.OTHER, next))
        val words = custom.words(topic.id)
        assertEquals(listOf("A", "b", "c"), words.map { it.headword })
        assertEquals(a.id, words[0].id)
        assertEquals("một (mới)", words[0].meaningVi)
        assertEquals(before, db.progressDao().progress(a.id))

        custom.importQuiz(topic.id, quiz(2))
        val ids = custom.questions(topic.id).map { it.id }
        assertEquals(ImportCount(1, 2), custom.importQuiz(topic.id, quiz(3)))
        assertEquals(ids, custom.questions(topic.id).map { it.id }.take(2))
    }

    @Test
    fun editedMeaningIsAppliedAndReportsAreListed() = runBlocking<Unit> {
        val topic = custom.createTopic("N1")
        custom.importVocab(topic.id, VocabFormat.OTHER, vocab("a" to "một"))
        custom.importQuiz(topic.id, quiz(1))
        val word = custom.words(topic.id).single()
        study.editMeaning(word.id, "của tôi", "")
        assertEquals("của tôi", custom.words(topic.id).single().meaningVi)
        study.report(word.id, "sai")
        study.report(custom.questions(topic.id).single().id, "")
        assertEquals(2, custom.reported(topic.id).size)
        assertEquals(2, custom.reported().size)
    }

    @Test
    fun deletingATopicRemovesOnlyItsData() = runBlocking<Unit> {
        val gone = custom.createTopic("gone")
        val kept = custom.createTopic("kept")
        listOf(gone, kept).forEach {
            custom.importVocab(it.id, VocabFormat.OTHER, vocab("a" to "một"))
            custom.importQuiz(it.id, quiz(1))
            val word = custom.words(it.id).single()
            val question = custom.questions(it.id).single()
            progress.recordAnswer(word.id, true, AnswerContext.SCHEDULED)
            progress.recordAnswer(question.id, false, AnswerContext.SCHEDULED)
            study.editMeaning(word.id, "sửa", "")
            study.report(question.id, "")
        }
        progress.recordAnswer("j:x", true, AnswerContext.SCHEDULED)

        custom.delete(gone.id)

        assertEquals(listOf("kept"), custom.topics().map { it.name })
        val backup = db.backupDao()
        assertEquals(3, backup.progress().size)
        assertEquals(3, backup.reviews().size)
        assertEquals(1, backup.overrides().size)
        assertEquals(1, backup.reports().size)
        assertEquals(1, backup.customWords().size)
        assertEquals(1, backup.customQuestions().size)
    }

    @Test
    fun quotaLimitsNewItemsPerTopic() = runBlocking<Unit> {
        val topic = custom.createTopic("N1")
        val other = custom.createTopic("N2")
        custom.importVocab(topic.id, VocabFormat.OTHER, vocab(*five))
        custom.importVocab(other.id, VocabFormat.OTHER, vocab(*five))
        custom.setPerDay(topic.id, 2, 3)
        val first = custom.vocabPlan(topic.id, false)
        assertEquals(2, first.newIds.size)
        first.newIds.forEach { progress.recordAnswer(it, true, AnswerContext.SCHEDULED) }
        assertTrue(custom.vocabPlan(topic.id, false).newIds.isEmpty())
        assertEquals(2, custom.vocabPlan(topic.id, true).newIds.size)
        // Chủ đề khác có chỉ tiêu riêng.
        assertEquals(5, custom.vocabPlan(other.id, false).newIds.size)
        assertEquals(0, custom.overview(topic.id)!!.words.newToday)
        assertEquals(3, custom.overview(topic.id)!!.words.notStarted)

        // Hôm sau từ đã học đến hạn.
        val later = CustomRepository(db, Clock.offset(clock, java.time.Duration.ofDays(1)))
        assertEquals(first.newIds.toSet(), later.vocabPlan(topic.id, false).reviewIds.toSet())
        assertEquals(2, later.overview(topic.id)!!.words.due)
        assertTrue(later.vocabPlan(other.id, false).reviewIds.isEmpty())
    }

    @Test
    fun generatesQuestionsFromImportedWords() = runBlocking<Unit> {
        val topic = custom.createTopic("mẫu")
        VocabFormat.entries.forEach { format ->
            custom.delete(topic.id)
            val fresh = custom.createTopic(format.name)
            custom.importVocab(fresh.id, format, SheetImport.vocab(
                SheetImport.vocabTemplate(format).mapIndexed { i, cells -> SheetRow(i + 1, cells) }, format,
            ).items)
            val words = custom.words(fresh.id)
            val kinds = QuizGenerator.kinds(words[0], words)
            assertTrue("$format $kinds", kinds.containsAll(
                listOf(QuestionKind.MEANING, QuestionKind.WORD, QuestionKind.CLOZE)
            ))
            assertEquals(format == VocabFormat.JAPANESE, QuestionKind.READING in kinds)
            assertEquals(format == VocabFormat.ENGLISH, QuestionKind.SYNONYM in kinds)
            // Chỗ trống không được để lộ từ hay cách đọc.
            val cloze = QuizGenerator.build(words[0], words, QuestionKind.CLOZE, Random(1))!!
            assertTrue(cloze.prompt, QuizGenerator.BLANK in cloze.prompt)
            assertFalse(cloze.prompt, "がいねん" in cloze.prompt || "allocate" in cloze.prompt)
            assertFalse(CopyText.word(words[0], false).contains(words[0].meaningVi))
            assertNotNull(CopyText.build(cloze))
        }
    }

    @Test
    fun wordsWithOnlyTwoFieldsNeverBreakTheQuiz() = runBlocking<Unit> {
        val topic = custom.createTopic("ít")
        custom.importVocab(topic.id, VocabFormat.JAPANESE, vocab("一" to "một", format = VocabFormat.JAPANESE))
        val words = custom.words(topic.id)
        assertNull(QuizGenerator.generate(words[0], words, Random(1)))
        assertEquals("一", words[0].ruby)
    }

    private suspend fun <T> await(value: () -> T, done: (T) -> Boolean): T = withTimeout(10_000) {
        var current = value()
        while (!done(current)) {
            delay(10)
            current = value()
        }
        current
    }

    @Test
    fun fullVocabSessionRunsWithoutTouchingHabits() = runBlocking<Unit> {
        val topic = custom.createTopic("N1")
        custom.importVocab(topic.id, VocabFormat.OTHER, vocab(*five))
        val model = SessionViewModel(TopicDeck(custom, topic.id), study, progress, false, Random(5))
        var state = await({ model.state }) { it != SessionScreenState.Loading }
        var steps = 0
        while (state !is SessionScreenState.Summary && steps++ < 50) {
            val shown = state
            when (shown) {
                is SessionScreenState.Preview -> model.nextPreview()
                is SessionScreenState.Recall -> {
                    model.reveal()
                    model.rate(true)
                }
                is SessionScreenState.Quiz ->
                    if (shown.selected == null) model.choose(shown.question.answerIndex) else model.next()
                else -> Unit
            }
            state = await({ model.state }) { it != shown }
        }
        assertEquals(5, (state as SessionScreenState.Summary).correct)
        assertEquals(5, db.progressDao().allProgress(ContentType.CUSTOM_WORD).size)
        val habits = HabitRepository(db, clock)
        assertTrue(habits.overview().doneToday.isEmpty())
        assertTrue(Area.builtIn.all { habits.streak(it).current == 0 })
    }

    @Test
    fun quizSessionRetriesWrongAnswersOnce() = runBlocking<Unit> {
        val topic = custom.createTopic("N1")
        custom.importQuiz(topic.id, quiz(3))
        val model = CustomQuizViewModel(custom, progress, topic.id, false, Random(2))
        var state = await({ model.state }) { it != CustomQuizState.Loading }
        var asked = 0
        while (state is CustomQuizState.Ask && asked < 10) {
            // Đáp án bị đảo thứ tự nhưng vẫn chỉ đúng vào "đúng".
            assertEquals("đúng", state.question.options[state.question.answerIndex])
            val wrong = asked == 0
            val answer = state.question.answerIndex
            model.choose(if (wrong) (answer + 1) % 4 else answer)
            val answered = await({ model.state }) { (it as CustomQuizState.Ask).selected != null }
            model.next()
            state = await({ model.state }) { it != answered }
            asked++
        }
        assertEquals(4, asked)
        val summary = state as CustomQuizState.Summary
        assertEquals(2 to 1, summary.correct to summary.wrong)
        assertEquals(1, db.progressDao().allProgress(ContentType.CUSTOM_QUESTION).sumOf { it.wrongCount })
        assertTrue(custom.quizPlan(topic.id, false).isEmpty)
    }
}
