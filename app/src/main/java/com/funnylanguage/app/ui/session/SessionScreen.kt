package com.funnylanguage.app.ui.session

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.settings.Settings
import com.funnylanguage.app.domain.AnswerContext
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.CopyText
import com.funnylanguage.app.domain.Question
import com.funnylanguage.app.domain.QuestionKind
import com.funnylanguage.app.ui.FuriganaToggle
import com.funnylanguage.app.ui.RubyText
import kotlinx.coroutines.launch

@Composable
fun SessionRoute(container: AppContainer, area: Area, extra: Boolean, onClose: () -> Unit) {
    val model: SessionViewModel = viewModel(
        factory = viewModelFactory {
            initializer { SessionViewModel(container.study, container.progress, area, extra) }
        }
    )
    val settings by container.settings.settings.collectAsState(Settings())
    val furigana = settings.showFurigana
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var confirmExit by remember { mutableStateOf(false) }
    val state = model.state

    val leave = { if (state is SessionScreenState.Summary) onClose() else confirmExit = true }
    BackHandler(onBack = leave)

    fun copy(question: Question, selected: Int?) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Câu hỏi", CopyText.build(question, selected)))
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar("Đã sao chép", duration = SnackbarDuration.Short)
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        // Mỗi bước có vị trí cuộn riêng, nên câu mới luôn bắt đầu từ đầu trang.
        val step = when (state) {
            is SessionScreenState.Preview -> "p${state.word.id}"
            is SessionScreenState.Recall -> "r${state.position}"
            is SessionScreenState.Quiz -> "q${state.context}${state.position}"
            is SessionScreenState.Summary -> "s${state.challengeResult}"
            SessionScreenState.Loading -> "l"
        }
        key(step) {
            Column(
                Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(leave) { Text("✕ Đóng") }
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                        if (area == Area.JA) {
                            FuriganaToggle(furigana) { scope.launch { container.settings.setShowFurigana(it) } }
                        }
                    }
                }
                when (state) {
                    SessionScreenState.Loading -> CircularProgressIndicator()

                    is SessionScreenState.Preview -> {
                        Header("Từ mới", state.position, state.total)
                        if (state.revealed) {
                            WordDetail(state.word, furigana)
                            WordActions(state.word, container.study, canEdit = true) { vi, en ->
                                model.editMeaning(state.word, vi, en)
                            }
                            Primary("Tiếp theo", model::nextPreview)
                        } else {
                            FlashcardFront(state.word.headword)
                            WordActions(state.word, container.study, canEdit = true) { vi, en ->
                                model.editMeaning(state.word, vi, en)
                            }
                            Primary("Lật thẻ", model::reveal)
                        }
                        OutlinedButton(model::markKnown, Modifier.fillMaxWidth()) { Text("Biết rồi") }
                    }

                    is SessionScreenState.Recall -> {
                        Header("Ôn bằng flashcard", state.position, state.total)
                        if (state.revealed) WordDetail(state.word, furigana) else FlashcardFront(state.word.headword)
                        WordActions(state.word, container.study, canEdit = state.revealed) { vi, en ->
                            model.editMeaning(state.word, vi, en)
                        }
                        if (state.revealed) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedButton(
                                    { model.rate(false) },
                                    Modifier.weight(1f).heightIn(min = 52.dp),
                                ) { Text("Chưa nhớ") }
                                Button({ model.rate(true) }, Modifier.weight(1f).heightIn(min = 52.dp)) {
                                    Text("Nhớ")
                                }
                            }
                        } else {
                            Primary("Lật thẻ", model::reveal)
                        }
                    }

                    is SessionScreenState.Quiz -> {
                        val title = when (state.context) {
                            AnswerContext.RETRY -> "Làm lại"
                            AnswerContext.CHALLENGE -> "Thử thách"
                            else -> "Câu hỏi"
                        }
                        Header("$title · ${state.question.kind.label}", state.position, state.total)
                        state.combo?.let {
                            Text("Combo: ${it.current}", style = MaterialTheme.typography.titleMedium)
                        }
                        QuestionBody(state.question, state.selected, furigana, model::choose)
                        OutlinedButton({ copy(state.question, state.selected) }, Modifier.fillMaxWidth()) {
                            Text("Sao chép hỏi AI")
                        }
                        if (state.selected != null) {
                            val correct = state.selected == state.question.answerIndex
                            Text(
                                if (correct) "✓ Đúng" else "✗ Sai",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (correct) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.error,
                            )
                            Primary("Tiếp theo", model::next)
                            WordDetail(state.word, furigana)
                        }
                        WordActions(state.word, container.study, canEdit = state.selected != null) { vi, en ->
                            model.editMeaning(state.word, vi, en)
                        }
                    }

                    is SessionScreenState.Summary -> {
                        Text(
                            if (state.nothingToStudy) "Không còn mục nào cho phiên này" else "Hoàn thành phiên",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        if (!state.nothingToStudy) {
                            Text("Đúng ${state.correct} · Sai ${state.wrong}")
                        }
                        state.challengeResult?.let {
                            Text("Thử thách xong. Combo dài nhất: ${it.best}")
                        }
                        if (state.challengeSize > 0) {
                            Text("Thử thách: ${state.challengeSize} từ yếu nhất. Kết quả không đổi lịch ôn.")
                            Primary("Bắt đầu Thử thách", model::startChallenge)
                        }
                        OutlinedButton(onClose, Modifier.fillMaxWidth()) { Text("Xong") }
                    }
                }
            }
        }
    }

    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text("Thoát phiên học?") },
            text = { Text("Các câu đã trả lời vẫn được lưu. Phiên chưa xong thì chưa tính là đã học hôm nay.") },
            confirmButton = {
                TextButton({
                    confirmExit = false
                    onClose()
                }) { Text("Thoát") }
            },
            dismissButton = { TextButton({ confirmExit = false }) { Text("Học tiếp") } },
        )
    }
}

@Composable
private fun Header(title: String, position: Int, total: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("$title · $position/$total", style = MaterialTheme.typography.labelLarge)
        LinearProgressIndicator({ position.toFloat() / total }, Modifier.fillMaxWidth())
    }
}

@Composable
private fun Primary(label: String, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(label) }
}

/** Mặt trước chỉ có từ, không furigana, để người học tự nhớ. */
@Composable
private fun FlashcardFront(headword: String) {
    Card(Modifier.fillMaxWidth()) {
        RubyText(
            headword,
            showReading = false,
            modifier = Modifier.fillMaxWidth().padding(vertical = 56.dp, horizontal = 16.dp),
            style = MaterialTheme.typography.displaySmall,
            centered = true,
        )
    }
}

@Composable
private fun QuestionBody(question: Question, selected: Int?, showFurigana: Boolean, onChoose: (Int) -> Unit) {
    // Câu cách đọc không bao giờ hiện furigana.
    val ruby = showFurigana && question.kind != QuestionKind.READING
    val request = when (question.kind) {
        QuestionKind.MEANING -> "Chọn nghĩa đúng của từ"
        QuestionKind.WORD -> "Chọn từ đúng với nghĩa"
        QuestionKind.CLOZE -> "Chọn từ điền vào chỗ trống"
        QuestionKind.READING -> "Chọn cách đọc đúng"
        QuestionKind.SYNONYM -> "Chọn từ đồng nghĩa"
        QuestionKind.N2_GRAMMAR, QuestionKind.TOEIC_GRAMMAR -> "Chọn đáp án đúng"
    }
    Text(request, style = MaterialTheme.typography.titleMedium)
    RubyText(question.prompt, ruby, style = MaterialTheme.typography.headlineSmall)
    question.hint?.let { Text("Gợi ý: $it", style = MaterialTheme.typography.bodyMedium) }
    question.note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

    val colors = MaterialTheme.colorScheme
    question.options.forEachIndexed { index, option ->
        val answered = selected != null
        val isAnswer = answered && index == question.answerIndex
        val isWrongPick = answered && index == selected && !isAnswer
        Surface(
            onClick = { onChoose(index) },
            enabled = !answered,
            shape = RoundedCornerShape(12.dp),
            color = when {
                isAnswer -> colors.primaryContainer
                isWrongPick -> colors.errorContainer
                else -> colors.surface
            },
            border = BorderStroke(1.dp, colors.outline),
            modifier = Modifier.fillMaxWidth().semantics { role = Role.Button },
        ) {
            Row(
                Modifier.heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(if (isAnswer) "✓" else if (isWrongPick) "✗" else "${index + 1}")
                RubyText(option, ruby, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
