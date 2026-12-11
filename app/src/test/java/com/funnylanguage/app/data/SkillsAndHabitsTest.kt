package com.funnylanguage.app.data

import kotlinx.coroutines.flow.first
import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.funnylanguage.app.data.content.ContentImporter
import com.funnylanguage.app.data.content.GrammarGuideRepository
import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.progress.ProgressRepository
import com.funnylanguage.app.data.settings.SettingsRepository
import com.funnylanguage.app.data.study.GrammarRepository
import com.funnylanguage.app.data.study.HabitRepository
import com.funnylanguage.app.data.study.KanjiHabit
import com.funnylanguage.app.data.study.KanjiRepository
import com.funnylanguage.app.data.study.Milestone
import com.funnylanguage.app.data.study.SkillRepository
import com.funnylanguage.app.data.study.StudyRepository
import com.funnylanguage.app.data.study.TimerAlarm
import com.funnylanguage.app.domain.ActivityKind
import com.funnylanguage.app.domain.AnswerContext
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.ContentType
import com.funnylanguage.app.domain.CustomAmount
import com.funnylanguage.app.domain.DayStatus
import com.funnylanguage.app.domain.GuideQuiz
import com.funnylanguage.app.domain.Habit
import com.funnylanguage.app.domain.JlptLevel
import com.funnylanguage.app.domain.N2Skill
import com.funnylanguage.app.domain.QuestionBank
import com.funnylanguage.app.domain.StudyPart
import com.funnylanguage.app.domain.StudyLevel
import com.funnylanguage.app.ui.session.GrammarScreenState
import com.funnylanguage.app.ui.session.GrammarSessionViewModel
import com.funnylanguage.app.ui.session.KanjiScreenState
import com.funnylanguage.app.ui.session.KanjiViewModel
import java.io.File
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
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

private val ZONE = ZoneId.of("Asia/Ho_Chi_Minh")

private class MutableClock(var now: Instant) : Clock() {
    override fun getZone(): ZoneId = ZONE
    override fun withZone(zone: ZoneId): Clock = this
    override fun instant(): Instant = now
    fun at(day: LocalDate, hour: Int = 12, minute: Int = 0) {
        now = ZonedDateTime.of(day.atTime(hour, minute), ZONE).toInstant()
    }
    fun advance(duration: Duration) {
        now = now.plus(duration)
    }
}

private class FakeAlarm : TimerAlarm {
    var at: Long? = null
    override fun schedule(atMillis: Long) {
        at = atMillis
    }
    override fun cancel() {
        at = null
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class SkillsAndHabitsTest {
    @get:Rule val folder = TemporaryFolder()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val day1 = LocalDate.of(2027, 3, 1)
    private val clock = MutableClock(Instant.EPOCH)
    private val alarm = FakeAlarm()
    private val notices = mutableListOf<Pair<N2Skill, Int>>()
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private lateinit var db: AppDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var progress: ProgressRepository
    private lateinit var study: StudyRepository
    private lateinit var habits: HabitRepository
    private lateinit var skills: SkillRepository
    private lateinit var grammar: GrammarRepository

    private val guides by lazy {
        GrammarGuideRepository { path -> context.assets.open("content/$path").bufferedReader().use { it.readText() } }
    }

    private fun connect() {
        db = AppDatabase.open(context)
        progress = ProgressRepository(db, clock)
        study = StudyRepository(db, progress, settings, clock, guides)
        habits = HabitRepository(db, clock, { settings.settings.first().parts })
        skills = SkillRepository(db, habits, alarm, { skill, minutes -> notices += skill to minutes }, clock) {
            settings.settings.first().parts.n2Skills
        }
        grammar = GrammarRepository(db, progress, settings, habits, study, clock)
    }

    @Before
    fun open() = runBlocking<Unit> {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        clock.at(day1)
        settings = SettingsRepository(
            PreferenceDataStoreFactory.create(scope = scope) { File(folder.root, "s.preferences_pb") }
        )
        connect()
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

    private suspend fun activities() = db.habitDao().activities()

    @Test
    fun timerCompletesExactlyOnceAndAdvancesTheTurn() = runBlocking<Unit> {
        skills.completeGrammar()
        clock.at(day1.plusDays(1))
        assertEquals(N2Skill.READING, skills.day().skill)
        skills.startTimer(N2Skill.READING, 10)
        assertEquals(clock.millis() + 600_000, alarm.at)
        clock.advance(Duration.ofSeconds(599))
        assertNull(skills.finishIfDue())
        assertTrue(notices.isEmpty())

        clock.advance(Duration.ofSeconds(1))
        // Báo thức, màn hình và lúc mở app có thể gọi cùng lúc.
        val results = (1..8).map { async(Dispatchers.IO) { skills.finishIfDue() } }.awaitAll()
        assertEquals(1, results.count { it != null })
        assertEquals(listOf(N2Skill.READING to 10), notices)
        assertEquals(1, activities().count { it.kind == ActivityKind.N2_READING })
        assertNull(skills.runningTimer())
        assertNull(alarm.at)
        assertTrue(skills.day().done)
        clock.at(day1.plusDays(2))
        assertEquals(N2Skill.GRAMMAR, skills.day().skill)
        assertEquals(listOf(N2Skill.LISTENING), skills.day().upcoming.take(1))
    }

    @Test
    fun timerSurvivesAppRestartAndIsDatedByItsEndTime() = runBlocking<Unit> {
        clock.at(day1, 23, 40)
        skills.changeToday(N2Skill.LISTENING)
        skills.startTimer(N2Skill.LISTENING, 10)
        db.close() // app bị đóng
        clock.at(day1.plusDays(2), 8)
        connect()
        val finished = skills.finishIfDue()!!
        assertEquals(day1, finished.day)
        assertEquals(10, activities().single().minutes)
        assertEquals(1, habits.streak(Area.JA).current)
        val overview = habits.overview()
        assertEquals(DayStatus.PARTIAL, overview.calendar.first { it.date == day1 }.status)
        assertEquals(10, overview.week.listeningMinutes)
    }

    @Test
    fun timerAcrossMidnightCountsForTheDayItEnds() = runBlocking<Unit> {
        clock.at(day1, 23, 55)
        skills.changeToday(N2Skill.READING)
        skills.startTimer(N2Skill.READING, 10)
        clock.advance(Duration.ofMinutes(10))
        assertEquals(day1.plusDays(1), skills.finishIfDue()!!.day)
        assertTrue(skills.day().done)
    }

    @Test
    fun pauseResumeAndCancel() = runBlocking<Unit> {
        skills.changeToday(N2Skill.READING)
        skills.startTimer(N2Skill.READING, 10)
        clock.advance(Duration.ofMinutes(4))
        skills.pauseTimer()
        assertNull(alarm.at)
        clock.advance(Duration.ofHours(1))
        assertNull(skills.finishIfDue())
        assertEquals(360_000, skills.runningTimer()!!.countdown.remaining(clock.millis()))
        skills.resumeTimer()
        assertEquals(clock.millis() + 360_000, alarm.at)

        skills.cancelTimer()
        assertNull(skills.runningTimer())
        assertNull(alarm.at)
        clock.advance(Duration.ofHours(1))
        assertNull(skills.finishIfDue())
        // Hủy giữa chừng thì không tính.
        assertTrue(activities().isEmpty())
        assertTrue(notices.isEmpty())
        assertEquals(0, habits.streak(Area.JA).current)
    }

    @Test
    fun restoreAlarmAfterReboot() = runBlocking<Unit> {
        skills.changeToday(N2Skill.READING)
        skills.startTimer(N2Skill.READING, 20)
        val end = alarm.at
        alarm.cancel()
        skills.restoreAlarm()
        assertEquals(end, alarm.at)
    }

    @Test
    fun changedSkillLeavesPendingTurnAndOnlyOneSkillPerDay() = runBlocking<Unit> {
        skills.changeToday(N2Skill.LISTENING)
        skills.startTimer(N2Skill.LISTENING, 10)
        // Đang đếm giờ thì không đổi kỹ năng.
        skills.changeToday(N2Skill.READING)
        clock.advance(Duration.ofMinutes(10))
        skills.finishIfDue()
        assertEquals(N2Skill.LISTENING, skills.day().skill)
        skills.startTimer(N2Skill.READING, 10)
        assertNull(skills.runningTimer())
        clock.at(day1.plusDays(1))
        assertEquals(N2Skill.GRAMMAR, skills.day().skill)
    }

    @Test
    fun n2SessionTeachesTwoPatternsAndCompletesTheSkill() = runBlocking<Unit> {
        val model = GrammarSessionViewModel(grammar, progress, study, skills, Area.JA, false, Random(3))
        var state = model.await(GrammarScreenState.Loading)
        var lessons = 0
        while (state is GrammarScreenState.Lesson) {
            assertEquals(0, progress.introducedToday(ContentType.N2_PATTERN))
            model.nextLesson()
            state = model.await(state)
            lessons++
        }
        assertEquals(2, lessons)
        var asked = 0
        while (state is GrammarScreenState.Ask) {
            assertTrue(!habits.doneToday(ActivityKind.N2_GRAMMAR))
            model.choose(state.question.answerIndex)
            state = model.await(state)
            model.next()
            state = model.await(state)
            asked++
        }
        assertEquals(4, asked)
        assertEquals(GrammarScreenState.Summary(4, 0, false), state)
        assertTrue(skills.day().done)
        val rows = db.progressDao().allProgress(ContentType.N2_PATTERN)
        assertEquals(listOf(1, 1), rows.map { it.level })

        clock.at(day1.plusDays(1))
        val next = grammar.n2Plan(Random(1))
        assertEquals(2, next.lessons.size)
        assertEquals(6, next.tasks.size) // 2 mẫu đến hạn và 2 mẫu mới × 2 câu
    }

    @Test
    fun n1LevelTeachesN1Patterns() = runBlocking<Unit> {
        settings.setJaLevel(JlptLevel.N1)
        val plan = grammar.n2Plan(Random(1))
        assertEquals(2, plan.lessons.size)
        assertTrue(plan.lessons.all { JlptLevel.ofGrammarId(it) == JlptLevel.N1 })
        assertEquals(4, plan.tasks.size)
        assertTrue(plan.tasks.all { JlptLevel.ofGrammarId(it.questionId) == JlptLevel.N1 })
    }

    @Test
    fun toeicDailyCountPrefersDueAndLogsCompletion() = runBlocking<Unit> {
        assertEquals(3, grammar.toeicPlan(false).tasks.size)
        val first = grammar.toeicPlan(false).tasks.map { it.itemId }
        first.forEach { progress.recordAnswer(it, false, AnswerContext.SCHEDULED) }
        assertTrue(grammar.toeicPlan(false).isEmpty)
        assertEquals(3, grammar.toeicPlan(true).tasks.size)
        grammar.completeToeic()
        assertTrue(grammar.toeicOverview().doneToday)
        assertEquals(setOf(Habit.TOEIC).intersect(habits.overview().doneToday), emptySet<Habit>())

        clock.at(day1.plusDays(1))
        assertEquals(first.toSet(), grammar.toeicPlan(false).tasks.map { it.itemId }.toSet())
        val overview = grammar.toeicOverview()
        assertEquals(3, overview.stats.sumOf { it.wrong })
        assertTrue(overview.weak.isNotEmpty())

        grammar.completeVocab(Area.EN)
        grammar.completeToeic()
        assertTrue(Habit.TOEIC in habits.overview().doneToday)
    }

    @Test
    fun businessFlashcardsAndQuestionsFollowTheLessonsRead() = runBlocking<Unit> {
        val guide = guides.guide(Area.BJT)!!
        val guided = GrammarRepository(db, progress, settings, habits, study, clock, guides)
        val total = study.words(Area.BJT).size
        // Chưa đọc bài nào: không có từ mới, không có câu luyện.
        assertTrue(study.plan(Area.BJT, false).newIds.isEmpty())
        assertEquals(total, study.overview(Area.BJT).locked)
        assertEquals(0, study.overview(Area.BJT).newToday)
        assertTrue(guided.toeicPlan(false, QuestionBank.BJT).isEmpty)

        settings.markGuideRead(Area.BJT, "bjt-denwa", day1.toEpochDay())
        val denwa = guide.lesson("bjt-denwa")!!.words
        val fresh = study.plan(Area.BJT, false).newIds
        assertTrue(fresh.isNotEmpty())
        assertEquals(denwa.take(fresh.size), fresh)
        assertEquals(total - denwa.size, study.overview(Area.BJT).locked)
        val tasks = guided.toeicPlan(false, QuestionBank.BJT).tasks
        assertTrue(tasks.isNotEmpty() && tasks.all { it.itemId.startsWith("bq:denwa-") })

        // Bài đọc sau đứng trước trong hàng từ mới.
        settings.markGuideRead(Area.BJT, "bjt-seki", day1.plusDays(1).toEpochDay())
        clock.at(day1.plusDays(1))
        assertEquals(guide.lesson("bjt-seki")!!.words.first(), study.plan(Area.BJT, false).newIds.first())
    }

    @Test
    fun lessonQuizSchedulesReviewsWithoutTouchingPracticeQuota() = runBlocking<Unit> {
        val ids = listOf("lb:intro-01", "lb:intro-02", "lb:intro-03")
        val practice = grammar.toeicPlan(false, QuestionBank.LOGI).tasks.size
        val first = grammar.guideQuizPlan(GuideQuiz.Lesson("logi-intro"), ids)
        assertEquals(ids, first.tasks.map { it.itemId })
        assertTrue(first.tasks.all { it.context == AnswerContext.SCHEDULED })
        first.tasks.forEachIndexed { i, task -> progress.recordAnswer(task.itemId, i != 0, task.context) }
        // Quiz cuối bài không chiếm chỉ tiêu và không lẫn vào câu luyện thường.
        val after = grammar.toeicPlan(false, QuestionBank.LOGI).tasks
        assertEquals(practice, after.size)
        assertTrue(after.none { it.itemId.startsWith("lb:") })
        // Làm lại quiz chỉ để luyện, không đổi lịch; làm lần đầu không tính là ôn.
        assertTrue(grammar.guideQuizPlan(GuideQuiz.Lesson("logi-intro"), ids).tasks.all { it.context == AnswerContext.PRACTICE })
        assertEquals(0, grammar.guideReview().reviewedToday)

        clock.at(day1.plusDays(1))
        val review = grammar.guideQuizPlan(GuideQuiz.Review, emptyList()).tasks
        assertEquals(ids.toSet(), review.map { it.itemId }.toSet())
        assertEquals(3, grammar.guideReview().due)
        review.forEach { progress.recordAnswer(it.itemId, true, it.context) }
        val done = grammar.guideReview()
        assertEquals(0, done.due)
        assertEquals(3, done.reviewedToday)
        assertTrue(done.show && done.done)
    }

    @Test
    fun logisticsPracticeOpensOnlyQuestionsOfLessonsRead() = runBlocking<Unit> {
        val guides = GrammarGuideRepository { path ->
            context.assets.open("content/$path").bufferedReader().use { it.readText() }
        }
        val gated = GrammarRepository(db, progress, settings, habits, study, clock, guides)
        val all = gated.toeicOverview(QuestionBank.LOGI)
        // Chưa đọc bài nào: không có câu mới, mọi câu đều đang khóa.
        assertTrue(gated.toeicPlan(false, QuestionBank.LOGI).isEmpty)
        assertEquals(all.total, all.locked)

        settings.markGuideRead(Area.LOGI, "logi-vs-scm", day1.toEpochDay())
        val lesson = guides.guide(Area.LOGI).mappedQuestions()
            .filter { (q, l) -> l == "logi-vs-scm" && q.startsWith("lq:") }.keys
        val plan = gated.toeicPlan(false, QuestionBank.LOGI).tasks.map { it.itemId }
        assertTrue(plan.isNotEmpty())
        assertTrue(plan.toString(), lesson.containsAll(plan))
        assertEquals(all.total - lesson.size, gated.toeicOverview(QuestionBank.LOGI).locked)
        // Bộ câu TOEIC không bị khóa theo sổ tay.
        assertEquals(grammar.toeicPlan(false).tasks.size, gated.toeicPlan(false).tasks.size)
    }

    @Test
    fun turnedOffPartsAreSavedAndTheLastCountedPartStays() = runBlocking<Unit> {
        assertEquals(null, settings.settings.first().offParts)
        settings.setPart(Area.EN, StudyPart.PRACTICE, false)
        settings.setPart(Area.EN, StudyPart.VOCAB, false)
        assertEquals(listOf(StudyPart.VOCAB), settings.settings.first().parts.of(Area.EN))
        // Đọc bài và chiết tự không tính ngày nên không đứng một mình được.
        StudyPart.entries.forEach { settings.setPart(Area.BJT, it, false) }
        val bjt = settings.settings.first().parts.of(Area.BJT)
        assertEquals(listOf(StudyPart.PRACTICE), bjt)

        settings.setPart(Area.EN, StudyPart.PRACTICE, true)
        assertEquals(listOf(StudyPart.VOCAB, StudyPart.PRACTICE), settings.settings.first().parts.of(Area.EN))
        // Khôi phục bản sao lưu cũ chưa có mục này thì giữ lựa chọn đang có.
        settings.restore(settings.settings.first().copy(offParts = null))
        assertEquals(listOf(StudyPart.PRACTICE), settings.settings.first().parts.of(Area.BJT))
    }

    @Test
    fun habitOnlyAsksForThePartsThatAreOn() = runBlocking<Unit> {
        settings.setPart(Area.EN, StudyPart.PRACTICE, false)
        habits.logToday(ActivityKind.EN_VOCAB)
        assertTrue(Habit.TOEIC in habits.overview().doneToday)
        settings.setPart(Area.EN, StudyPart.PRACTICE, true)
        assertTrue(Habit.TOEIC !in habits.overview().doneToday)
    }

    @Test
    fun vocabOnlyJapaneseDayIsFullWithoutTheSkillHabit() = runBlocking<Unit> {
        val chosen = HabitRepository(db, clock, { settings.settings.first().parts }) { setOf(Area.JA) }
        listOf(StudyPart.KANJI, StudyPart.GRAMMAR, StudyPart.READING, StudyPart.LISTENING).forEach {
            settings.setPart(Area.JA, it, false)
        }
        habits.logToday(ActivityKind.JA_VOCAB)
        val overview = chosen.overview()
        assertEquals(setOf(Habit.JA_VOCAB), overview.habits)
        assertEquals(DayStatus.FULL, overview.calendar.first { it.date == day1 }.status)
    }

    private fun kanjiRepository() = KanjiRepository(db, progress, settings, clock)

    private fun japaneseHabits(kanji: KanjiRepository) = HabitRepository(
        db, clock, { settings.settings.first().parts },
        KanjiHabit(
            idle = { kanji.plan(extra = false).isEmpty },
            since = { LocalDate.ofEpochDay(settings.kanjiSince(it.toEpochDay())) },
        ),
    ) { setOf(Area.JA) }

    private suspend fun <T> awaitValue(value: () -> T, done: (T) -> Boolean): T = withTimeout(10_000) {
        var current = value()
        while (!done(current)) {
            delay(10)
            current = value()
        }
        current
    }

    @Test
    fun finishingAKanjiSessionCompletesItsOwnHabit() = runBlocking<Unit> {
        settings.setCustom(Area.JA, CustomAmount(newWords = 1))
        settings.setLevel(Area.JA, StudyLevel.CUSTOM)
        val kanji = kanjiRepository()
        val tracked = japaneseHabits(kanji)
        grammar.completeVocab(Area.JA)
        assertTrue(Habit.JA_KANJI in tracked.overview().habits)
        assertTrue(Habit.JA_KANJI !in tracked.overview().doneToday)

        val model = KanjiViewModel(kanji, study, progress, extra = false, random = Random(1))
        var state = awaitValue({ model.state }) { it != KanjiScreenState.Loading }
        var steps = 0
        while (state !is KanjiScreenState.Summary && steps++ < 20) {
            val shown = state
            when (shown) {
                is KanjiScreenState.Card -> if (shown.review) {
                    model.flip()
                    model.rate(true)
                } else {
                    model.nextPreview()
                }
                is KanjiScreenState.Quiz -> if (shown.selected == null) model.choose(shown.question.answerIndex) else model.next()
                else -> Unit
            }
            state = awaitValue({ model.state }) { it != shown }
        }
        assertTrue(state is KanjiScreenState.Summary)
        assertTrue(Habit.JA_KANJI in tracked.overview().doneToday)
    }

    @Test
    fun kanjiOnlyIsAllowedAndPastDaysDoNotAskForIt() = runBlocking<Unit> {
        // Một ngày đủ từ trước khi có thói quen chiết tự.
        grammar.completeVocab(Area.JA)
        skills.completeGrammar()
        clock.at(day1.plusDays(1))
        val tracked = japaneseHabits(kanjiRepository())
        val overview = tracked.overview()
        assertEquals(DayStatus.FULL, overview.calendar.first { it.date == day1 }.status)
        assertEquals(0, overview.week.counts.getValue(Habit.JA_KANJI).done)
        assertEquals(1, overview.week.counts.getValue(Habit.JA_KANJI).days)

        listOf(StudyPart.VOCAB, StudyPart.GRAMMAR, StudyPart.READING, StudyPart.LISTENING).forEach {
            settings.setPart(Area.JA, it, false)
        }
        assertEquals(listOf(StudyPart.KANJI), settings.settings.first().parts.of(Area.JA))
        assertEquals(setOf(Habit.JA_KANJI), tracked.overview().habits)
        // Ngày chỉ đòi chiết tự mà chưa được tính thì không tự thành ngày đủ.
        assertEquals(DayStatus.PARTIAL, tracked.overview().calendar.first { it.date == day1 }.status)
    }

    @Test
    fun kanjiWithNothingLeftIsDoneWithoutStartingAStreak() = runBlocking<Unit> {
        settings.setCustom(Area.JA, CustomAmount(newWords = 0))
        settings.setLevel(Area.JA, StudyLevel.CUSTOM)
        val tracked = japaneseHabits(kanjiRepository())
        // Chưa học gì: không nhắc chiết tự nhưng cũng không ghi hộ.
        assertTrue(Habit.JA_KANJI in tracked.overview().doneToday)
        assertTrue(activities().isEmpty())

        grammar.completeVocab(Area.JA)
        tracked.overview()
        assertEquals(1, activities().count { it.kind == ActivityKind.JA_KANJI })
    }

    @Test
    fun turningKanjiBackOnRestartsItsStartDate() = runBlocking<Unit> {
        assertEquals(100L, settings.kanjiSince(100))
        assertEquals(100L, settings.kanjiSince(120))
        settings.setPart(Area.JA, StudyPart.KANJI, false)
        settings.setPart(Area.JA, StudyPart.KANJI, true)
        assertEquals(130L, settings.kanjiSince(130))
    }

    @Test
    fun turnedOffSkillsAreSkippedInTheCycle() = runBlocking<Unit> {
        settings.setPart(Area.JA, StudyPart.READING, false)
        skills.completeGrammar()
        clock.at(day1.plusDays(1))
        // Lượt đọc bị bỏ qua, đến thẳng lượt ngữ pháp tiếp theo.
        assertEquals(N2Skill.GRAMMAR, skills.day().skill)
        assertEquals(listOf(N2Skill.LISTENING, N2Skill.GRAMMAR, N2Skill.GRAMMAR), skills.day().upcoming)
        skills.completeGrammar()
        clock.at(day1.plusDays(2))
        assertEquals(N2Skill.LISTENING, skills.day().skill)
        // Bật lại thì lượt đang chờ vẫn đúng chỗ.
        settings.setPart(Area.JA, StudyPart.READING, true)
        assertEquals(N2Skill.LISTENING, skills.day().skill)
    }

    @Test
    fun lessonsOffUnlocksPracticeAndBusinessWords() = runBlocking<Unit> {
        val gatedStudy = StudyRepository(db, progress, settings, clock, guides)
        val gated = GrammarRepository(db, progress, settings, habits, gatedStudy, clock, guides)
        // Chưa đọc bài nào: cả từ BJT lẫn câu luyện đều khóa.
        assertTrue(gatedStudy.plan(Area.BJT, false).newIds.isEmpty())
        assertTrue(gated.toeicPlan(false, QuestionBank.BJT).isEmpty)

        settings.setPart(Area.BJT, StudyPart.LESSON, false)
        assertTrue(gatedStudy.plan(Area.BJT, false).newIds.isNotEmpty())
        assertEquals(0, gatedStudy.overview(Area.BJT).locked)
        assertTrue(!gated.toeicPlan(false, QuestionBank.BJT).isEmpty)
        assertEquals(0, gated.toeicOverview(QuestionBank.BJT).locked)
    }

    @Test
    fun chosenAreasDecideHabitsAndAreSaved() = runBlocking<Unit> {
        assertEquals(null, settings.settings.first().areas)
        settings.setAreas(setOf(Area.LOGI, Area.EN))
        assertEquals(setOf(Area.EN, Area.LOGI), settings.settings.first().areas)
        assertEquals(listOf(Area.EN, Area.LOGI), settings.settings.first().chosenAreas)

        val chosen = HabitRepository(db, clock) { settings.settings.first().areas }
        habits.logToday(ActivityKind.JA_VOCAB)
        val overview = chosen.overview()
        // Chỉ thói quen của khu đã chọn được tính, dù hôm nay có học tiếng Nhật.
        assertEquals(setOf(Habit.TOEIC, Habit.LOGI), overview.habits)
        assertEquals(listOf(Area.EN, Area.LOGI), overview.areas)
        assertEquals(setOf(Area.JA), chosen.usedAreas())
    }

    @Test
    fun toeicHabitDoesNotRequireGrammarWhenQuotaIsZero() = runBlocking<Unit> {
        settings.setCustom(Area.EN, CustomAmount(newWords = 2, grammarQuestions = 0))
        settings.setLevel(Area.EN, StudyLevel.CUSTOM)
        grammar.completeVocab(Area.EN)
        assertTrue(Habit.TOEIC in habits.overview().doneToday)
    }

    @Test
    fun finishingEnglishVocabAloneIsNotEnough() = runBlocking<Unit> {
        grammar.completeVocab(Area.EN)
        assertTrue(Habit.TOEIC !in habits.overview().doneToday)
    }

    @Test
    fun streaksCalendarAndMilestonesStayPerArea() = runBlocking<Unit> {
        repeat(7) {
            clock.at(day1.plusDays(it.toLong()), 23, 59)
            grammar.completeVocab(Area.JA)
        }
        assertEquals(7, habits.streak(Area.JA).current)
        assertEquals(0, habits.streak(Area.EN).current)
        assertEquals(listOf(Milestone(Area.JA, 7)), habits.takeMilestones())
        assertTrue(habits.takeMilestones().isEmpty())

        clock.at(day1.plusDays(8), 0, 1) // bỏ lỡ ngày thứ 8
        val overview = habits.overview()
        assertEquals(DayStatus.FREEZE, overview.calendar.first { it.date == day1.plusDays(7) }.status)
        assertNull(overview.calendar.first { it.date == day1.plusDays(8) }.status)
        assertTrue(overview.missedYesterday)
        assertEquals(7, overview.streaks.getValue(Area.JA).current)
        // Ngày 8/3 là thứ Hai: tuần mới.
        assertEquals(0, overview.weekGoals.getValue(Habit.JA_VOCAB).first)
        assertEquals(5, overview.weekGoals.getValue(Habit.JA_VOCAB).second)
        assertEquals(7, overview.monthStats.counts.getValue(Habit.JA_VOCAB).done)
        habits.setWeeklyGoal(Habit.JA_VOCAB, 9)
        assertEquals(7, habits.overview().weekGoals.getValue(Habit.JA_VOCAB).second)
    }

    @Test
    fun reportedGrammarItemsAppearInTheirArea() = runBlocking<Unit> {
        val pattern = grammar.n2Content().patterns.keys.first()
        val question = grammar.toeicContent().questions.keys.first()
        study.report(pattern, "a")
        study.report(question, "b")
        assertEquals(listOf(pattern), study.overview(Area.JA).reported.map { it.itemId })
        assertEquals(listOf(question), study.overview(Area.EN).reported.map { it.itemId })
        study.editMeaning(pattern, "nghĩa mới", "")
        assertEquals("nghĩa mới", study.patternMeanings()[pattern])
        study.editMeaning(pattern, "", "")
        assertTrue(study.patternMeanings().isEmpty())
    }

    private fun GrammarSessionViewModel.await(old: GrammarScreenState): GrammarScreenState {
        val deadline = System.currentTimeMillis() + 10_000
        while (state === old || state == GrammarScreenState.Loading) {
            check(System.currentTimeMillis() < deadline) { "Buổi học không chuyển bước: $state" }
            Thread.sleep(5)
        }
        Thread.sleep(20)
        return state
    }
}
