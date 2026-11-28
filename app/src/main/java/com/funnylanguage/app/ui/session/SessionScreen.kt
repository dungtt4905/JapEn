package com.funnylanguage.app.ui.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.settings.Settings
import com.funnylanguage.app.domain.AnswerContext
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.ui.FuriganaToggle
import com.funnylanguage.app.ui.RubyText
import kotlinx.coroutines.launch

@Composable
fun SessionRoute(container: AppContainer, area: Area, extra: Boolean, onClose: () -> Unit) {
    val model: SessionViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                SessionViewModel(
                    container.study, container.progress, area, extra,
                    onComplete = { container.grammar.completeVocab(area) },
                )
            }
        }
    )
    val settings by container.settings.settings.collectAsState(Settings())
    val furigana = settings.showFurigana
    val scope = rememberCoroutineScope()
    val state = model.state

    // Mỗi bước có vị trí cuộn riêng, nên câu mới luôn bắt đầu từ đầu trang.
    val step = when (state) {
        is SessionScreenState.Preview -> "p${state.word.id}"
        is SessionScreenState.Recall -> "r${state.position}"
        is SessionScreenState.Quiz -> "q${state.context}${state.position}"
        is SessionScreenState.Summary -> "s${state.challengeResult}"
        SessionScreenState.Loading -> "l"
    }
    SessionScaffold(
        step = step,
        finished = state is SessionScreenState.Summary,
        onClose = onClose,
        topEnd = {
            if (area == Area.JA) {
                FuriganaToggle(furigana) { scope.launch { container.settings.setShowFurigana(it) } }
            }
        },
    ) { copy ->
        when (state) {
            SessionScreenState.Loading -> CircularProgressIndicator()

            is SessionScreenState.Preview -> {
                Header("Từ mới", state.position, state.total)
                if (state.revealed) {
                    WordDetail(state.word, furigana)
                } else {
                    FlashcardFront(state.word.headword)
                }
                WordActions(state.word, container.study, canEdit = true) { vi, en ->
                    model.editMeaning(state.word, vi, en)
                }
                if (state.revealed) Primary("Tiếp theo", model::nextPreview) else Primary("Lật thẻ", model::reveal)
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
                        OutlinedButton({ model.rate(false) }, Modifier.weight(1f).heightIn(min = 52.dp)) {
                            Text("Chưa nhớ")
                        }
                        Button({ model.rate(true) }, Modifier.weight(1f).heightIn(min = 52.dp)) { Text("Nhớ") }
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
                state.combo?.let { Text("Combo: ${it.current}", style = MaterialTheme.typography.titleMedium) }
                QuestionBody(state.question, state.selected, furigana, model::choose)
                CopyButton { copy(state.question, state.selected) }
                if (state.selected != null) {
                    Verdict(state.selected == state.question.answerIndex)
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
                if (!state.nothingToStudy) Text("Đúng ${state.correct} · Sai ${state.wrong}")
                state.challengeResult?.let { Text("Thử thách xong. Combo dài nhất: ${it.best}") }
                if (state.challengeSize > 0) {
                    Text("Thử thách: ${state.challengeSize} từ yếu nhất. Kết quả không đổi lịch ôn.")
                    Primary("Bắt đầu Thử thách", model::startChallenge)
                }
                OutlinedButton(onClose, Modifier.fillMaxWidth()) { Text("Xong") }
            }
        }
    }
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
