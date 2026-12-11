package com.funnylanguage.app.ui.session

import com.funnylanguage.app.domain.Listening
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.db.GrammarPatternEntity
import com.funnylanguage.app.data.settings.Settings
import com.funnylanguage.app.domain.AnswerContext
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.GuideQuiz
import com.funnylanguage.app.domain.CopyText
import com.funnylanguage.app.domain.Furigana
import com.funnylanguage.app.domain.SpeechLanguage
import com.funnylanguage.app.domain.readingLabel
import com.funnylanguage.app.platform.Speaker
import com.funnylanguage.app.ui.AppCard
import com.funnylanguage.app.ui.FuriganaToggle
import com.funnylanguage.app.ui.GrammarGuideSheet
import com.funnylanguage.app.ui.GuideLink
import com.funnylanguage.app.ui.rememberGrammarGuide
import com.funnylanguage.app.ui.rememberLessonWords
import com.funnylanguage.app.ui.LoadingBird
import com.funnylanguage.app.ui.RubyText
import com.funnylanguage.app.ui.StarButton
import com.funnylanguage.app.ui.UnstarPrompt
import com.funnylanguage.app.ui.StudyingEffect
import com.funnylanguage.app.ui.accent
import com.funnylanguage.app.ui.scene
import kotlinx.coroutines.launch

@Composable
fun GrammarRoute(
    container: AppContainer,
    area: Area,
    extra: Boolean,
    quiz: GuideQuiz? = null,
    onClose: () -> Unit,
) {
    val model: GrammarSessionViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                GrammarSessionViewModel(
                    container.grammar, container.progress, container.study, container.skills, area, extra,
                    quiz = quiz,
                    lessonQuestions = { container.guide.guide(area).quizFor(it) },
                )
            }
        }
    )
    val settings by container.settings.settings.collectAsState(Settings())
    val furigana = settings.showFurigana
    val scope = rememberCoroutineScope()
    val state = model.state
    val guide = if (area == Area.EN || area == Area.BJT || area.guided) rememberGrammarGuide(container, area) else null
    // Bài giải thích đang mở, null khi đóng.
    var guideLesson by rememberSaveable { mutableStateOf<String?>(null) }

    val step = when (state) {
        is GrammarScreenState.Lesson -> "l${state.position}"
        is GrammarScreenState.Ask -> "a${state.position}"
        is GrammarScreenState.Summary -> "s"
        GrammarScreenState.Loading -> "w"
    }
    StudyingEffect(container, active = state !is GrammarScreenState.Summary)
    SessionScaffold(
        step = step,
        finished = model.finished,
        onClose = onClose,
        onBack = model::back.takeIf { model.canGoBack },
        scene = area.scene,
        topEnd = {
            if (area.ruby) {
                FuriganaToggle(furigana, area.readingLabel) { scope.launch { container.settings.setShowFurigana(it) } }
            }
        },
        bottom = when {
            model.reviewing -> {
                { Primary("Tiếp theo", model::forward) }
            }

            state is GrammarScreenState.Lesson -> {
                { Primary("Tiếp theo", model::nextLesson) }
            }

            state is GrammarScreenState.Ask && state.selected != null -> {
                { Primary("Tiếp theo", model::next) }
            }

            else -> null
        },
        // Ngữ pháp N2 ôn theo mẫu, TOEIC ôn theo từng câu.
        star = when (state) {
            is GrammarScreenState.Lesson -> state.pattern.id
            is GrammarScreenState.Ask -> state.pattern?.id ?: state.question.itemId
            GrammarScreenState.Loading, is GrammarScreenState.Summary -> null
        }?.let { id -> { alone -> StarButton(id, container.progress, alone) } },
    ) { copy ->
        when (state) {
            GrammarScreenState.Loading -> LoadingBird(Modifier.fillMaxWidth())

            is GrammarScreenState.Lesson -> {
                Header("Mẫu mới", state.position, state.total)
                PatternCard(state.pattern, furigana, container.speaker)
                PatternActions(container, state.pattern) { model.editMeaning(state.pattern, it) }
            }

            is GrammarScreenState.Ask -> {
                val title = when (state.context) {
                    AnswerContext.RETRY -> "Làm lại"
                    AnswerContext.PRACTICE -> "Luyện tập"
                    else -> "Câu hỏi"
                }
                Header(title, state.position, state.total)
                val question = state.question
                val listen: ((Boolean) -> Unit)? = if (question.listening && question.context != null) {
                    { slow ->
                        container.speaker.speak(
                            Listening.spoken(question.context, area.speech),
                            area.speech,
                            if (slow) Speaker.SLOW_RATE else Speaker.NORMAL_RATE,
                        )
                    }
                } else {
                    null
                }
                // Câu nghe hiểu: tự đọc hội thoại khi câu hiện ra.
                LaunchedEffect(question.itemId, state.position) { if (!model.reviewing) listen?.invoke(false) }
                QuestionBody(question, state.selected, furigana, onListen = listen, onChoose = model::choose)
                val selected = state.selected
                if (selected != null) {
                    Verdict(selected == state.question.answerIndex, state.guessed, model::guess.takeUnless { model.reviewing })
                }
                UnstarPrompt(state.pattern?.id ?: state.question.itemId, container.progress)
                CopyButton { copy(CopyText.build(state.question, state.selected)) }
                if (selected != null) {
                    AppCard(tree = 4) {
                        Label("Giải thích")
                        RubyText(state.explanation, furigana, style = MaterialTheme.typography.bodyLarge)
                        state.toeic?.let { q ->
                            state.topicName?.let {
                                Label("Chủ điểm")
                                val lesson = guide?.lessonFor(q.topicId, q.id)
                                if (lesson != null) GuideLink(it, lesson, area) { guideLesson = lesson.id } else Text(it)
                            }
                            Label(if (area == Area.EN) "Cấu trúc" else "Ghi nhớ")
                            RubyText(q.structure, furigana, style = MaterialTheme.typography.titleMedium)
                            Label("Lưu ý")
                            RubyText(q.note, furigana)
                        }
                    }
                    state.pattern?.let { pattern ->
                        PatternCard(pattern, furigana, container.speaker)
                        PatternActions(container, pattern) { model.editMeaning(pattern, it) }
                    }
                }
                ReportButton(state.question.itemId, "Báo nghi sai câu hỏi này", container.study)
            }

            is GrammarScreenState.Summary -> {
                SummaryCard(
                    if (state.nothingToStudy) "Không còn câu nào cho buổi này" else "Hoàn thành",
                    if (state.nothingToStudy) null else state.correct,
                    state.wrong,
                )
                OutlinedButton(
                    onClose,
                    Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = MaterialTheme.shapes.medium,
                ) { Text("Xong") }
            }
        }
    }
    val open = guideLesson
    if (open != null && guide != null) {
        GrammarGuideSheet(guide, open, container.speaker, area, furigana, words = rememberLessonWords(container, area)) { guideLesson = null }
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text,
        Modifier.padding(top = 4.dp),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}

/** Bài học một mẫu ngữ pháp. */
@Composable
fun PatternCard(pattern: GrammarPatternEntity, showFurigana: Boolean, speaker: Speaker) {
    val body = MaterialTheme.typography.bodyLarge
    val accent = Area.JA.accent
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = accent.soft,
        contentColor = accent.onSoft,
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            RubyText(
                pattern.pattern,
                showFurigana,
                style = MaterialTheme.typography.headlineMedium.copy(color = accent.onSoft),
            )
            RubyText(pattern.meaningVi, showFurigana, style = body.copy(color = accent.onSoft))
        }
    }
    AppCard(tree = 1) {
        Label("Cách nối")
        RubyText(pattern.connection, showFurigana, style = body)
        Label("Lưu ý")
        RubyText(pattern.notes, showFurigana, style = body)
    }
    AppCard(tree = 2) {
        Label("Ví dụ")
        pattern.examples.forEach {
            ExampleBlock(it.text, it.target, it.translation, showFurigana, speaker, SpeechLanguage.JA)
        }
    }
    AppCard(tree = 3) {
        Label("Mẫu dễ nhầm")
        pattern.confusables.forEach {
            Column {
                RubyText(it.pattern, showFurigana, style = MaterialTheme.typography.titleMedium)
                RubyText(it.difference, showFurigana, style = body)
            }
        }
    }
}

@Composable
private fun PatternActions(container: AppContainer, pattern: GrammarPatternEntity, onEdit: (String) -> Unit) {
    var editing by rememberSaveable(pattern.id) { mutableStateOf(false) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton({ editing = true }) { Text("Sửa nghĩa") }
        ReportButton(pattern.id, "Báo nghi sai: ${Furigana.plain(pattern.pattern)}", container.study)
    }
    if (editing) {
        var meaning by rememberSaveable(pattern.id) { mutableStateOf(pattern.meaningVi) }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Sửa nghĩa") },
            text = {
                OutlinedTextField(
                    meaning,
                    { meaning = it },
                    label = { Text("Nghĩa Việt (để trống để dùng nghĩa gốc)") },
                )
            },
            confirmButton = {
                TextButton({
                    onEdit(meaning)
                    editing = false
                }) { Text("Lưu") }
            },
            dismissButton = { TextButton({ editing = false }) { Text("Hủy") } },
        )
    }
}
