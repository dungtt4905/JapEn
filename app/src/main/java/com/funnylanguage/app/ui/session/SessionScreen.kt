package com.funnylanguage.app.ui.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.settings.Settings
import com.funnylanguage.app.domain.AnswerContext
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.ui.BigButton
import com.funnylanguage.app.ui.FuriganaToggle
import com.funnylanguage.app.ui.accent
import com.funnylanguage.app.ui.RubyText
import com.funnylanguage.app.ui.StudyingEffect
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
    StudyingEffect(container, active = state !is SessionScreenState.Summary)
    SessionScaffold(
        step = step,
        finished = state is SessionScreenState.Summary,
        onClose = onClose,
        topEnd = {
            if (area == Area.JA) {
                FuriganaToggle(furigana) { scope.launch { container.settings.setShowFurigana(it) } }
            }
        },
        bottom = bottomActions(state, model),
    ) { copy ->
        when (state) {
            SessionScreenState.Loading -> CircularProgressIndicator()

            is SessionScreenState.Preview -> {
                Header("Từ mới", state.position, state.total)
                if (state.revealed) {
                    WordDetail(state.word, furigana)
                } else {
                    FlashcardFront(area, state.word.headword)
                }
                WordActions(state.word, container.study, canEdit = true) { vi, en ->
                    model.editMeaning(state.word, vi, en)
                }
            }

            is SessionScreenState.Recall -> {
                Header("Ôn bằng flashcard", state.position, state.total)
                if (state.revealed) WordDetail(state.word, furigana) else FlashcardFront(area, state.word.headword)
                WordActions(state.word, container.study, canEdit = state.revealed) { vi, en ->
                    model.editMeaning(state.word, vi, en)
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
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    ) {
                        Text(
                            "Combo: ${it.current}",
                            Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                }
                QuestionBody(state.question, state.selected, furigana, model::choose)
                if (state.selected != null) Verdict(state.selected == state.question.answerIndex)
                CopyButton { copy(state.question, state.selected) }
                if (state.selected != null) WordDetail(state.word, furigana)
                WordActions(state.word, container.study, canEdit = state.selected != null) { vi, en ->
                    model.editMeaning(state.word, vi, en)
                }
            }

            is SessionScreenState.Summary -> {
                SummaryCard(
                    if (state.nothingToStudy) "Không còn mục nào cho phiên này" else "Hoàn thành phiên",
                    if (state.nothingToStudy) null else state.correct,
                    state.wrong,
                )
                state.challengeResult?.let { Text("Thử thách xong. Combo dài nhất: ${it.best}") }
                if (state.challengeSize > 0) {
                    Text("Thử thách: ${state.challengeSize} từ yếu nhất. Kết quả không đổi lịch ôn.")
                    Primary("Bắt đầu Thử thách", model::startChallenge)
                }
                OutlinedButton(
                    onClose,
                    Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = MaterialTheme.shapes.medium,
                ) { Text("Xong") }
            }
        }
    }
}

/** Nút thao tác ở đáy màn hình theo từng bước; null khi bước đó không có nút. */
private fun bottomActions(state: SessionScreenState, model: SessionViewModel): (@Composable () -> Unit)? =
    when (state) {
        is SessionScreenState.Preview -> {
            {
                TwoButtons("Biết rồi", model::markKnown) {
                    if (state.revealed) BigButton("Tiếp theo", model::nextPreview, it)
                    else BigButton("Lật thẻ", model::reveal, it)
                }
            }
        }

        is SessionScreenState.Recall -> {
            {
                if (state.revealed) {
                    TwoButtons("Chưa nhớ", { model.rate(false) }) { BigButton("Nhớ", { model.rate(true) }, it) }
                } else {
                    Primary("Lật thẻ", model::reveal)
                }
            }
        }

        is SessionScreenState.Quiz -> if (state.selected == null) null else {
            { Primary("Tiếp theo", model::next) }
        }

        SessionScreenState.Loading, is SessionScreenState.Summary -> null
    }

/** Một nút phụ bên trái và nút chính bên phải. */
@Composable
private fun TwoButtons(secondary: String, onSecondary: () -> Unit, primary: @Composable (Modifier) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(
            onSecondary,
            Modifier.weight(1f).heightIn(min = 54.dp),
            shape = MaterialTheme.shapes.medium,
        ) { Text(secondary) }
        primary(Modifier.weight(1f))
    }
}

/** Mặt trước chỉ có từ, không furigana, để người học tự nhớ. */
@Composable
private fun FlashcardFront(area: Area, headword: String) {
    val accent = area.accent
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = accent.soft, contentColor = accent.onSoft),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().heightIn(min = 260.dp).padding(horizontal = 16.dp, vertical = 40.dp),
            contentAlignment = Alignment.Center,
        ) {
            RubyText(
                headword,
                showReading = false,
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.displayMedium.copy(color = accent.onSoft),
                centered = true,
            )
        }
    }
}
