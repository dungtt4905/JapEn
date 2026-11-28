package com.funnylanguage.app.ui.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.funnylanguage.app.domain.Furigana
import com.funnylanguage.app.ui.FuriganaToggle
import com.funnylanguage.app.ui.RubyText
import kotlinx.coroutines.launch

@Composable
fun GrammarRoute(container: AppContainer, area: Area, extra: Boolean, onClose: () -> Unit) {
    val model: GrammarSessionViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                GrammarSessionViewModel(
                    container.grammar, container.progress, container.study, container.skills, area, extra,
                )
            }
        }
    )
    val settings by container.settings.settings.collectAsState(Settings())
    val furigana = settings.showFurigana
    val scope = rememberCoroutineScope()
    val state = model.state

    val step = when (state) {
        is GrammarScreenState.Lesson -> "l${state.position}"
        is GrammarScreenState.Ask -> "a${state.position}"
        is GrammarScreenState.Summary -> "s"
        GrammarScreenState.Loading -> "w"
    }
    SessionScaffold(
        step = step,
        finished = state is GrammarScreenState.Summary,
        onClose = onClose,
        topEnd = {
            if (area == Area.JA) {
                FuriganaToggle(furigana) { scope.launch { container.settings.setShowFurigana(it) } }
            }
        },
    ) { copy ->
        when (state) {
            GrammarScreenState.Loading -> CircularProgressIndicator()

            is GrammarScreenState.Lesson -> {
                Header("Mẫu mới", state.position, state.total)
                PatternCard(state.pattern, furigana)
                PatternActions(container, state.pattern) { model.editMeaning(state.pattern, it) }
                Primary("Tiếp theo", model::nextLesson)
            }

            is GrammarScreenState.Ask -> {
                val title = when (state.context) {
                    AnswerContext.RETRY -> "Làm lại"
                    AnswerContext.PRACTICE -> "Luyện tập"
                    else -> "Câu hỏi"
                }
                Header(title, state.position, state.total)
                QuestionBody(state.question, state.selected, furigana, model::choose)
                CopyButton { copy(state.question, state.selected) }
                val selected = state.selected
                if (selected != null) {
                    Verdict(selected == state.question.answerIndex)
                    Primary("Tiếp theo", model::next)
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Label("Giải thích")
                            RubyText(state.explanation, furigana, style = MaterialTheme.typography.bodyLarge)
                            state.toeic?.let { q ->
                                state.topicName?.let {
                                    Label("Chủ điểm")
                                    Text(it)
                                }
                                Label("Cấu trúc")
                                Text(q.structure)
                                Label("Lưu ý")
                                Text(q.note)
                            }
                        }
                    }
                    state.pattern?.let { pattern ->
                        PatternCard(pattern, furigana)
                        PatternActions(container, pattern) { model.editMeaning(pattern, it) }
                    }
                }
                ReportButton(state.question.itemId, "Báo nghi sai câu hỏi này", container.study)
            }

            is GrammarScreenState.Summary -> {
                Text(
                    if (state.nothingToStudy) "Không còn câu nào cho buổi này" else "Hoàn thành",
                    style = MaterialTheme.typography.headlineSmall,
                )
                if (!state.nothingToStudy) Text("Đúng ${state.correct} · Sai ${state.wrong}")
                OutlinedButton(onClose, Modifier.fillMaxWidth()) { Text("Xong") }
            }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
}

/** Bài học một mẫu ngữ pháp. */
@Composable
fun PatternCard(pattern: GrammarPatternEntity, showFurigana: Boolean) {
    val body = MaterialTheme.typography.bodyLarge
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            RubyText(pattern.pattern, showFurigana, style = MaterialTheme.typography.headlineMedium)
            Label("Nghĩa")
            RubyText(pattern.meaningVi, showFurigana, style = body)
            Label("Cách nối")
            RubyText(pattern.connection, showFurigana, style = body)
            Label("Lưu ý")
            RubyText(pattern.notes, showFurigana, style = body)
            Label("Mẫu dễ nhầm")
            pattern.confusables.forEach {
                Column {
                    RubyText(it.pattern, showFurigana, style = MaterialTheme.typography.titleMedium)
                    RubyText(it.difference, showFurigana, style = body)
                }
            }
            Label("Ví dụ")
            pattern.examples.forEach {
                Column {
                    RubyText(it.text, showFurigana, style = body, highlight = it.target)
                    Text(
                        it.translation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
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
