package com.funnylanguage.app.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.funnylanguage.app.data.content.ContentImporter
import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.progress.ProgressRepository
import com.funnylanguage.app.data.settings.SettingsRepository
import com.funnylanguage.app.data.study.StudyRepository
import com.funnylanguage.app.domain.AnswerContext
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.JlptLevel
import com.funnylanguage.app.domain.StudyLevel
import com.funnylanguage.app.ui.session.SessionScreenState
import com.funnylanguage.app.ui.session.SessionViewModel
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
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Chạy trên đúng nội dung thật được đóng gói trong app. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class StudyTest {
    @get:Rule val folder = TemporaryFolder()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val day1 = LocalDate.of(2027, 1, 10)
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private lateinit var db: AppDatabase
    private lateinit var settings: SettingsRepository

    private class Fixture(val progress: ProgressRepository, val study: StudyRepository)

    private fun on(day: LocalDate): Fixture {
        val clock = Clock.fixed(day.atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
        val progress = ProgressRepository(db, clock)
        return Fixture(progress, StudyRepository(db, progress, settings, clock))
    }

    @Before
    fun open() = runBlocking<Unit> {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = AppDatabase.open(context)
        settings = SettingsRepository(
            PreferenceDataStoreFactory.create(scope = scope) { File(folder.root, "s.preferences_pb") }
        )
        ContentImporter(db) { path ->
            context.assets.open("content/$path").bufferedReader().use { it.readText() }
        }.importIfNewer()
    }

    @After
    fun close() {
        db.close()
        scope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun planFollowsDailyQuotaAndExtraSession() = runBlocking<Unit> {
        val (progress, study) = on(day1).let { it.progress to it.study }
        val first = study.plan(Area.JA, extra = false)
        assertEquals(study.words(Area.JA).take(3).map { it.id }, first.newIds)
        progress.recordAnswer(first.newIds[0], true, AnswerContext.SCHEDULED)
        assertEquals(2, study.plan(Area.JA, false).newIds.size)

        settings.setLevel(Area.JA, StudyLevel.NORMAL)
        assertEquals(6, study.plan(Area.JA, false).newIds.size)
        assertEquals(7, study.plan(Area.JA, true).newIds.size)
        // Khu Anh không bị ảnh hưởng.
        assertEquals(2, study.plan(Area.EN, false).newIds.size)
    }

    @Test
    fun levelChoosesNewWordsAndKeepsReviewsOfTheOtherLevel() = runBlocking<Unit> {
        val first = on(day1)
        val n2 = first.study.plan(Area.JA, false).newIds
        first.progress.recordAnswer(n2[0], true, AnswerContext.SCHEDULED)

        settings.setJaLevel(JlptLevel.N1)
        val byId = first.study.words(Area.JA).associateBy { it.id }
        // Đổi cấp giữa ngày không được thêm lượt từ mới.
        val today = first.study.plan(Area.JA, false).newIds
        assertEquals(2, today.size)
        assertTrue(today.all { byId.getValue(it).level == JlptLevel.N1 })
        val replacement = first.study.replacement(Area.JA, today)!!
        assertEquals(JlptLevel.N1, byId.getValue(replacement).level)

        val next = on(day1.plusDays(1)).study
        assertEquals(listOf(n2[0]), next.plan(Area.JA, false).reviewIds)
        val overview = next.overview(Area.JA)
        assertEquals(JlptLevel.N1, overview.level)
        assertEquals(byId.values.count { it.level == JlptLevel.N1 }, overview.total)
        assertEquals(overview.total, overview.notStarted)
        assertEquals(1, overview.dueNow)

        settings.setJaLevel(JlptLevel.N2)
        assertEquals(1, next.overview(Area.JA).learning + next.overview(Area.JA).mastered)
    }

    @Test
    fun knownWordIsReplacedByTheNextUnstartedWord() = runBlocking<Unit> {
        val fixture = on(day1)
        val words = fixture.study.words(Area.JA).map { it.id }
        val plan = fixture.study.plan(Area.JA, false)
        fixture.progress.markKnown(plan.newIds[0])
        assertEquals(words[3], fixture.study.replacement(Area.JA, plan.newIds))
        val overview = fixture.study.overview(Area.JA)
        assertEquals(1, overview.known)
        assertEquals(3, overview.newToday)
    }

    @Test
    fun completionIsLoggedOncePerDayAndPerArea() = runBlocking<Unit> {
        val study = on(day1).study
        study.completeVocabSession(Area.JA)
        study.completeVocabSession(Area.JA)
        assertTrue(study.vocabDoneToday(Area.JA))
        assertFalse(study.vocabDoneToday(Area.EN))
        assertFalse(on(day1.plusDays(1)).study.vocabDoneToday(Area.JA))
    }

    @Test
    fun editedMeaningOverridesContentAndCanBeRestored() = runBlocking<Unit> {
        val study = on(day1).study
        val word = study.words(Area.EN).first()
        study.editMeaning(word.id, "nghĩa của tôi", word.meaningEn)
        assertEquals("nghĩa của tôi", study.words(Area.EN).first().meaningVi)
        study.editMeaning(word.id, "", word.meaningEn)
        assertEquals(word, study.words(Area.EN).first())
    }

    @Test
    fun overviewCountsReportsAndSchedule() = runBlocking<Unit> {
        val fixture = on(day1)
        val ids = fixture.study.words(Area.JA).take(4).map { it.id }
        ids.forEach { fixture.progress.recordAnswer(it, true, AnswerContext.SCHEDULED) }
        fixture.progress.recordAnswer(ids[0], false, AnswerContext.SCHEDULED)
        fixture.progress.recordAnswer(ids[0], false, AnswerContext.SCHEDULED)
        fixture.study.report(ids[1], "sai nghĩa")

        val overview = fixture.study.overview(Area.JA)
        assertEquals(4, overview.learning)
        assertEquals(overview.total - 4, overview.notStarted)
        assertEquals(4, overview.upcoming.first().second)
        assertEquals(listOf(ids[0]), overview.frequentWrong.map { it.word.id })
        assertEquals(listOf("sai nghĩa"), overview.reported.map { it.note })
        assertTrue(fixture.study.overview(Area.EN).reported.isEmpty())
        fixture.study.removeReport(ids[1])
        assertTrue(fixture.study.overview(Area.JA).reported.isEmpty())
    }

    private fun SessionViewModel.await(old: SessionScreenState): SessionScreenState {
        val deadline = System.currentTimeMillis() + 10_000
        while (state === old || state == SessionScreenState.Loading) {
            check(System.currentTimeMillis() < deadline) { "Phiên không chuyển bước: $state" }
            Thread.sleep(5)
        }
        Thread.sleep(20)
        return state
    }

    @Test
    fun goingBackOnlyShowsEarlierStepsWithoutAnsweringAgain() = runBlocking<Unit> {
        val fixture = on(day1)
        val model = SessionViewModel(fixture.study, fixture.progress, Area.JA, false, Random(5))
        var state = model.await(SessionScreenState.Loading)
        assertFalse(model.canGoBack)
        val first = (state as SessionScreenState.Preview).word.id
        while (state is SessionScreenState.Preview) {
            model.nextPreview()
            state = model.await(state)
        }
        val asked = state as SessionScreenState.Quiz
        model.choose(asked.question.answerIndex)
        state = model.await(state)
        model.next()
        val second = model.await(state)
        val rows = db.progressDao().allProgress(com.funnylanguage.app.domain.ContentType.JA_WORD)

        // Lùi một bước: thấy lại câu vừa trả lời, bấm gì cũng không chấm lại.
        model.back()
        assertTrue(model.reviewing)
        assertEquals(state, model.state)
        model.choose((asked.question.answerIndex + 1) % 4)
        model.next()
        model.markKnown()
        Thread.sleep(50)
        assertEquals(state, model.state)
        assertEquals(rows, db.progressDao().allProgress(com.funnylanguage.app.domain.ContentType.JA_WORD))

        // Lùi tiếp tới thẻ đầu, lật được, rồi tiến về đúng bước đang học.
        while (model.canGoBack) model.back()
        val card = model.state as SessionScreenState.Preview
        assertEquals(first, card.word.id)
        model.flip()
        assertEquals(!card.revealed, (model.state as SessionScreenState.Preview).revealed)
        while (model.reviewing) model.forward()
        assertEquals(second, model.state)
    }

    @Test
    fun admittingAGuessCountsTheAnswerAsWrong() = runBlocking<Unit> {
        val fixture = on(day1)
        val model = SessionViewModel(fixture.study, fixture.progress, Area.JA, false, Random(5))
        var state = model.await(SessionScreenState.Loading)
        while (state is SessionScreenState.Preview) {
            model.nextPreview()
            state = model.await(state)
        }
        var guessed: String? = null
        var retried = false
        var questions = 0
        while (state is SessionScreenState.Quiz) {
            val quiz = state
            if (quiz.context == com.funnylanguage.app.domain.AnswerContext.RETRY) retried = quiz.word.id == guessed
            model.choose(quiz.question.answerIndex)
            state = model.await(state)
            if (guessed == null) {
                guessed = quiz.word.id
                model.guess()
                state = model.await(state)
                assertTrue((state as SessionScreenState.Quiz).guessed)
                // Bấm lần nữa không tính thêm.
                model.guess()
                Thread.sleep(50)
            }
            model.next()
            state = model.await(state)
            questions++
        }
        assertEquals(4, questions) // 3 câu và câu đoán được hỏi lại
        assertTrue(retried)
        val summary = state as SessionScreenState.Summary
        assertEquals(2, summary.correct)
        assertEquals(1, summary.wrong)
        val row = db.progressDao().progress(guessed!!)!!
        assertEquals(0, row.level)
        assertEquals(1, row.wrongCount)
        assertEquals(listOf(false, true), db.progressDao().logsFor(guessed!!).map { it.correct })
    }

    @Test
    fun distractorsPreferWordsAlreadyMet() = runBlocking<Unit> {
        val words = on(day1).study.words(Area.JA)
        val word = words.first { it.pos == words[0].pos }
        val peers = words.filter { it.id != word.id && it.posGroup == word.posGroup }
            .filter { !com.funnylanguage.app.domain.QuizGenerator.sameMeaning(word, it) }
        val familiar = peers.takeLast(3).associate { it.id to 0 }
        repeat(5) { seed ->
            val question = com.funnylanguage.app.domain.QuizGenerator.build(
                word, words, com.funnylanguage.app.domain.QuestionKind.WORD, Random(seed), familiar,
            )!!
            assertEquals(
                (peers.takeLast(3) + word).map { it.ruby }.toSet(),
                question.options.toSet(),
            )
        }
    }

    @Test
    fun fullSessionRecordsAnswersThenRunsChallenge() = runBlocking<Unit> {
        val fixture = on(day1)
        val model = SessionViewModel(fixture.study, fixture.progress, Area.JA, false, Random(5))
        var state = model.await(SessionScreenState.Loading)
        var previews = 0
        while (state is SessionScreenState.Preview) {
            // Xem flashcard không ghi gì.
            assertEquals(0, fixture.study.overview(Area.JA).learning)
            model.nextPreview()
            previews++
            state = model.await(state)
        }
        assertEquals(3, previews)

        var questions = 0
        while (state is SessionScreenState.Quiz) {
            assertFalse(fixture.study.vocabDoneToday(Area.JA))
            val wrong = (state.question.answerIndex + 1) % 4
            model.choose(wrong)
            model.await(state).also { state = it }
            model.next()
            state = model.await(state)
            questions++
        }
        assertEquals(6, questions) // 3 câu và 3 lượt làm lại
        val summary = state as SessionScreenState.Summary
        assertEquals(0, summary.correct)
        assertEquals(3, summary.wrong)
        assertEquals(3, summary.challengeSize)
        assertTrue(fixture.study.vocabDoneToday(Area.JA))
        val before = db.progressDao().allProgress(com.funnylanguage.app.domain.ContentType.JA_WORD)
        assertTrue(before.all { it.level == 0 && it.wrongCount == 1 })

        model.startChallenge()
        state = model.await(summary)
        while (state is SessionScreenState.Quiz) {
            model.choose(state.question.answerIndex)
            state = model.await(state)
            model.next()
            state = model.await(state)
        }
        assertEquals(3, (state as SessionScreenState.Summary).challengeResult?.best)
        // Làm lại và Thử thách không đổi lịch ôn.
        assertEquals(before, db.progressDao().allProgress(com.funnylanguage.app.domain.ContentType.JA_WORD))
    }
}
