package com.funnylanguage.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.content.ContentException
import com.funnylanguage.app.data.settings.Settings
import com.funnylanguage.app.domain.ActivityKind
import com.funnylanguage.app.domain.StudyPart
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.GuideQuiz
import com.funnylanguage.app.domain.Habit
import com.funnylanguage.app.domain.N2Skill
import com.funnylanguage.app.domain.QuestionBank
import com.funnylanguage.app.ui.game.AdventureRoute
import com.funnylanguage.app.ui.game.TownRoute
import com.funnylanguage.app.ui.game.RainRoute
import com.funnylanguage.app.ui.game.ScrambleRoute
import com.funnylanguage.app.ui.session.CustomQuizRoute
import com.funnylanguage.app.ui.session.GrammarRoute
import com.funnylanguage.app.ui.session.KanjiRoute
import com.funnylanguage.app.ui.session.SessionRoute
import com.funnylanguage.app.ui.session.TopicSessionRoute
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private sealed interface ContentState {
    data object Loading : ContentState
    data object Ready : ContentState
    data class Failed(val message: String) : ContentState
}

@Composable
fun App(container: AppContainer) {
    val content by produceState<ContentState>(ContentState.Loading) {
        value = try {
            container.contentImporter.importIfNewer()
            ContentState.Ready
        } catch (e: ContentException) {
            ContentState.Failed(e.message.orEmpty())
        }
    }
    Surface(Modifier.fillMaxSize()) {
        when (val state = content) {
            ContentState.Loading -> LoadingBird()
            is ContentState.Failed -> Box(Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                Text("Không nạp được nội dung: ${state.message}", color = MaterialTheme.colorScheme.error)
            }
            ContentState.Ready -> LevelGate(container)
        }
    }
}

/**
 * Chưa chọn khu học thì hỏi trước khi vào app; có học tiếng Nhật mà chưa chọn cấp độ thì hỏi cấp độ.
 */
@Composable
private fun LevelGate(container: AppContainer) {
    val loaded by container.settings.settings.collectAsState(null)
    val settings: Settings = loaded ?: return
    val scope = rememberCoroutineScope()
    val level = settings.jaLevel
    if (settings.areas == null) {
        // Người đang dùng app được chọn sẵn các khu đã từng học.
        val used by produceState<Set<Area>?>(null) { value = container.habits.usedAreas() }
        val initial = used ?: return
        AreaPickerScreen(initial) { chosen, off ->
            scope.launch {
                // Ghi phần đã tắt trước: ghi khu xong là màn chọn đóng lại.
                if (off.values.any { it.isNotEmpty() }) container.settings.setOffParts(off)
                container.settings.setAreas(chosen)
            }
        }
    } else if (level == null && Area.JA in settings.chosenAreas) {
        LevelScreen { chosen -> scope.launch { container.settings.setJaLevel(chosen) } }
    } else if (settings.zhLevel == null && Area.ZH in settings.chosenAreas) {
        HskLevelScreen { chosen -> scope.launch { container.settings.setZhLevel(chosen) } }
    } else {
        CompositionLocalProvider(LocalJlptLevel provides (level ?: com.funnylanguage.app.domain.JlptLevel.DEFAULT)) {
            Navigation(container)
        }
    }
}

private object Routes {
    const val HOME = "home"
    const val HABITS = "habits"
    const val TIMER = "timer"
    const val SETTINGS = "settings"
    const val SOURCES = "sources"
    const val TOPICS = "topics"
    const val GUIDE = "guide"
    const val KANJI_TABLE = "kanjitable"
    fun kanji(extra: Boolean) = "kanji/$extra"
    fun guide(area: Area) = "guide/${area.name}"
    fun topic(id: String) = "topic/$id"
    fun topicVocab(id: String, extra: Boolean) = "topic/$id/vocab/$extra"
    fun topicQuiz(id: String, extra: Boolean) = "topic/$id/quiz/$extra"
    fun topicImport(id: String, kind: ImportKind) = "topic/$id/import/${kind.name}"
    fun area(area: Area) = "area/${area.name}"
    fun areaStarred(area: Area) = "area/${area.name}/starred"
    fun topicStarred(id: String) = "topic/$id/starred"
    fun vocab(area: Area, extra: Boolean) = "vocab/${area.name}/$extra"
    fun grammar(area: Area, extra: Boolean) = "grammar/${area.name}/$extra"
    fun game(area: Area) = "game/${area.name}"
    fun rain(area: Area) = "rain/${area.name}"
    fun adventure(area: Area) = "adventure/${area.name}"
    fun town(area: Area) = "town/${area.name}"
    fun lessonQuiz(area: Area, lesson: String) = "guidequiz/${area.name}/$lesson"
    fun guideReview(area: Area) = "guidereview/${area.name}"
}

private fun NavBackStackEntry.area() = Area.valueOf(arguments!!.getString("area")!!)

private fun NavBackStackEntry.extra() = arguments!!.getString("extra").toBoolean()

private fun NavBackStackEntry.topicId() = arguments!!.getString("topic")!!

@Composable
private fun Navigation(container: AppContainer) {
    val nav = rememberNavController()
    val scope = rememberCoroutineScope()

    NavHost(nav, startDestination = Routes.HOME) {
        composable(Routes.HOME) { entry ->
            HomeScreen(
                container,
                onOpen = { entry.go(nav, Routes.area(it)) },
                onHabits = { entry.go(nav, Routes.HABITS) },
                onSettings = { entry.go(nav, Routes.SETTINGS) },
                onTopics = { entry.go(nav, Routes.TOPICS) },
            )
        }
        composable(Routes.TOPICS) { entry ->
            TopicListScreen(container, onBack = { entry.back(nav) }) { entry.go(nav, Routes.topic(it)) }
        }
        composable("topic/{topic}") { entry ->
            val id = entry.topicId()
            TopicScreen(
                container = container,
                topicId = id,
                onBack = { entry.back(nav) },
                onVocab = { entry.go(nav, Routes.topicVocab(id, it)) },
                onQuiz = { entry.go(nav, Routes.topicQuiz(id, it)) },
                onImport = { entry.go(nav, Routes.topicImport(id, it)) },
                onStarred = { entry.go(nav, Routes.topicStarred(id)) },
            )
        }
        composable("topic/{topic}/vocab/{extra}") { entry ->
            TopicSessionRoute(container, entry.topicId(), entry.extra()) { entry.back(nav) }
        }
        composable("topic/{topic}/quiz/{extra}") { entry ->
            CustomQuizRoute(container, entry.topicId(), entry.extra()) { entry.back(nav) }
        }
        composable("topic/{topic}/import/{kind}") { entry ->
            val kind = ImportKind.valueOf(entry.arguments!!.getString("kind")!!)
            ImportScreen(container, entry.topicId(), kind) { entry.back(nav) }
        }
        composable(Routes.HABITS) { entry ->
            HabitsScreen(
                container,
                onBack = { entry.back(nav) },
                onStudy = { habit ->
                    scope.launch { entry.go(nav, studyRoute(container, habit)) }
                },
            )
        }
        composable("area/{area}") { entry ->
            val area = entry.area()
            AreaScreen(
                container = container,
                area = area,
                onBack = { entry.back(nav) },
                onVocab = { entry.go(nav, Routes.vocab(area, it)) },
                onGrammar = { entry.go(nav, Routes.grammar(area, it)) },
                onTimer = { entry.go(nav, Routes.TIMER) },
                onGuide = { entry.go(nav, Routes.guide(area)) },
                onLessonQuiz = { entry.go(nav, Routes.lessonQuiz(area, it)) },
                onGuideReview = { entry.go(nav, Routes.guideReview(area)) },
                onStarred = { entry.go(nav, Routes.areaStarred(area)) },
                onGame = { entry.go(nav, Routes.game(area)) },
                onRain = { entry.go(nav, Routes.rain(area)) },
                onAdventure = { entry.go(nav, Routes.adventure(area)) },
                onTown = { entry.go(nav, Routes.town(area)) },
                onKanji = { entry.go(nav, Routes.kanji(it)) },
                onKanjiTable = { entry.go(nav, Routes.KANJI_TABLE) },
            )
        }
        composable("area/{area}/starred") { entry ->
            val area = entry.area()
            StarredScreen(area.title, area.scene, container.progress, { container.study.starred(area) }) {
                entry.back(nav)
            }
        }
        composable("topic/{topic}/starred") { entry ->
            val id = entry.topicId()
            StarredScreen("Chủ đề", Area.CUSTOM.scene, container.progress, { container.custom.starred(id) }) {
                entry.back(nav)
            }
        }
        composable("vocab/{area}/{extra}") { entry ->
            SessionRoute(container, entry.area(), entry.extra()) { entry.back(nav) }
        }
        composable("kanji/{extra}") { entry ->
            KanjiRoute(container, entry.extra()) { entry.back(nav) }
        }
        composable(Routes.KANJI_TABLE) { entry -> KanjiTableScreen(container) { entry.back(nav) } }
        composable("grammar/{area}/{extra}") { entry ->
            GrammarRoute(container, entry.area(), entry.extra()) { entry.back(nav) }
        }
        composable("guidequiz/{area}/{lesson}") { entry ->
            val lesson = entry.arguments!!.getString("lesson")!!
            GrammarRoute(container, entry.area(), extra = false, quiz = GuideQuiz.Lesson(lesson)) { entry.back(nav) }
        }
        composable("guidereview/{area}") { entry ->
            GrammarRoute(container, entry.area(), extra = false, quiz = GuideQuiz.Review) { entry.back(nav) }
        }
        composable("game/{area}") { entry ->
            ScrambleRoute(container, entry.area()) { entry.back(nav) }
        }
        composable("rain/{area}") { entry ->
            RainRoute(container, entry.area()) { entry.back(nav) }
        }
        composable("adventure/{area}") { entry ->
            AdventureRoute(container, entry.area()) { entry.back(nav) }
        }
        composable("town/{area}") { entry ->
            TownRoute(container, entry.area()) { entry.back(nav) }
        }
        composable(Routes.TIMER) { entry -> TimerScreen(container) { entry.back(nav) } }
        composable(Routes.GUIDE) { entry -> GrammarGuideScreen(container) { entry.back(nav) } }
        composable("guide/{area}") { entry ->
            val area = entry.area()
            GrammarGuideScreen(container, area, onQuiz = { entry.go(nav, Routes.lessonQuiz(area, it)) }) { entry.back(nav) }
        }
        composable(Routes.SETTINGS) { entry ->
            SettingsScreen(container, onBack = { entry.back(nav) }, onSources = { entry.go(nav, Routes.SOURCES) })
        }
        composable(Routes.SOURCES) { entry -> SourcesScreen { entry.back(nav) } }
    }
}

private fun NavBackStackEntry.go(nav: NavHostController, route: String) {
    if (isResumed()) nav.navigate(route)
}

private fun NavBackStackEntry.back(nav: NavHostController) {
    if (isResumed()) nav.popBackStack()
}

/** Bấm một thói quen là vào học ngay phần còn thiếu; đã xong thì mở trang khu học. */
private suspend fun studyRoute(container: AppContainer, habit: Habit): String = when (habit) {
    Habit.JA_VOCAB ->
        if (container.study.vocabDoneToday(Area.JA)) Routes.area(Area.JA) else Routes.vocab(Area.JA, false)
    Habit.JA_KANJI ->
        if (container.habits.doneToday(ActivityKind.JA_KANJI) || container.kanji.plan(extra = false).isEmpty) {
            Routes.area(Area.JA)
        } else {
            Routes.kanji(false)
        }
    Habit.N2_SKILL -> {
        val day = container.skills.day()
        when {
            container.skills.runningTimer() != null -> Routes.TIMER
            !day.done && day.skill == N2Skill.GRAMMAR -> Routes.grammar(Area.JA, false)
            else -> Routes.area(Area.JA)
        }
    }
    Habit.TOEIC -> bankRoute(container, QuestionBank.TOEIC)
    Habit.BJT -> bankRoute(container, QuestionBank.BJT)
    Habit.LOGI -> bankRoute(container, QuestionBank.LOGI)
    Habit.ZH -> bankRoute(container, QuestionBank.ZH)
}

private suspend fun bankRoute(container: AppContainer, bank: QuestionBank): String {
    val parts = container.settings.settings.first().parts
    return when {
        parts.has(bank.area, StudyPart.VOCAB) && !container.study.vocabDoneToday(bank.area) ->
            Routes.vocab(bank.area, false)
        parts.has(bank.area, StudyPart.PRACTICE) && !container.grammar.toeicOverview(bank).doneToday ->
            Routes.grammar(bank.area, false)
        else -> Routes.area(bank.area)
    }
}
