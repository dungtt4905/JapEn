package com.funnylanguage.app.ui.session

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.settings.Settings
import com.funnylanguage.app.domain.AnswerContext
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.CopyText
import com.funnylanguage.app.domain.SpeechLanguage
import com.funnylanguage.app.domain.readingLabel
import com.funnylanguage.app.domain.Word
import com.funnylanguage.app.platform.Speaker
import com.funnylanguage.app.ui.AutoSpeakToggle
import com.funnylanguage.app.ui.BigButton
import com.funnylanguage.app.ui.Bird
import com.funnylanguage.app.ui.FuriganaToggle
import com.funnylanguage.app.ui.LoadingBird
import com.funnylanguage.app.ui.LocalCardTap
import com.funnylanguage.app.ui.LocalExtraColors
import com.funnylanguage.app.ui.LocalScene
import com.funnylanguage.app.ui.RubyText
import com.funnylanguage.app.ui.StarButton
import com.funnylanguage.app.ui.UnstarPrompt
import com.funnylanguage.app.ui.StudyingEffect
import com.funnylanguage.app.ui.TranslationToggle
import com.funnylanguage.app.ui.accent
import com.funnylanguage.app.ui.flora
import com.funnylanguage.app.ui.leaf
import com.funnylanguage.app.ui.scene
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
    VocabSessionScreen(container, model, area, onClose)
}

/** Phiên từ vựng của một chủ đề tự import. */
@Composable
fun TopicSessionRoute(container: AppContainer, topicId: String, extra: Boolean, onClose: () -> Unit) {
    val model: SessionViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                SessionViewModel(
                    TopicDeck(container.custom, topicId), container.study, container.progress, extra,
                )
            }
        }
    )
    VocabSessionScreen(container, model, Area.CUSTOM, onClose)
}

@Composable
private fun VocabSessionScreen(container: AppContainer, model: SessionViewModel, area: Area, onClose: () -> Unit) {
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

    // Vừa lật thẻ thì đọc từ một lần; mỗi thẻ chỉ đọc khi chuyển sang mặt sau.
    val flipped = when (state) {
        is SessionScreenState.Preview -> state.word.takeIf { state.revealed }
        is SessionScreenState.Recall -> state.word.takeIf { state.revealed }
        else -> null
    }
    val context = LocalContext.current
    LaunchedEffect(step, flipped?.id) {
        val word = flipped ?: return@LaunchedEffect
        val speech = word.speech ?: return@LaunchedEffect
        if (settings.autoSpeak) speakAloud(context, container.speaker, word.spoken, speech)
    }
    SessionScaffold(
        step = step,
        finished = model.finished,
        onClose = onClose,
        scene = area.scene,
        onBack = model::back.takeIf { model.canGoBack },
        topEnd = {
            if (area.ruby || (area == Area.CUSTOM && model.hasFurigana)) {
                FuriganaToggle(furigana, area.readingLabel) { scope.launch { container.settings.setShowFurigana(it) } }
                Spacer(Modifier.width(8.dp))
            }
            TranslationToggle(settings.showTranslation) {
                scope.launch { container.settings.setShowTranslation(it) }
            }
            if (model.canSpeak) {
                Spacer(Modifier.width(8.dp))
                AutoSpeakToggle(settings.autoSpeak) { scope.launch { container.settings.setAutoSpeak(it) } }
            }
        },
        bottom = bottomActions(state, model),
        star = when (state) {
            is SessionScreenState.Preview -> state.word.id
            is SessionScreenState.Recall -> state.word.id
            is SessionScreenState.Quiz -> state.word.id
            SessionScreenState.Loading, is SessionScreenState.Summary -> null
        }?.let { id -> { alone -> StarButton(id, container.progress, alone) } },
    ) { copy ->
        when (state) {
            SessionScreenState.Loading -> LoadingBird(Modifier.fillMaxWidth())

            is SessionScreenState.Preview -> {
                Header("Từ mới", state.position, state.total)
                Flashcard(area, state.word, state.revealed, furigana, container.speaker, model::flip)
                WordActions(
                    state.word,
                    container.study,
                    canEdit = true,
                    onCopy = { copy(CopyText.word(state.word, state.revealed)) },
                ) { vi, en ->
                    model.editMeaning(state.word, vi, en)
                }
            }

            is SessionScreenState.Recall -> {
                Header("Ôn bằng flashcard", state.position, state.total)
                UnstarPrompt(state.word.id, container.progress)
                Flashcard(area, state.word, state.revealed, furigana, container.speaker, model::flip)
                WordActions(
                    state.word,
                    container.study,
                    canEdit = state.revealed,
                    onCopy = { copy(CopyText.word(state.word, state.revealed)) },
                ) { vi, en ->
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
                QuestionBody(state.question, state.selected, furigana, settings.showTranslation, onChoose = model::choose)
                if (state.selected != null) {
                    Verdict(
                        state.selected == state.question.answerIndex,
                        state.guessed,
                        model::guess.takeUnless { model.reviewing },
                    )
                }
                UnstarPrompt(state.word.id, container.progress)
                if (state.selected != null) WordDetail(state.word, furigana, container.speaker)
                WordActions(
                    state.word,
                    container.study,
                    canEdit = state.selected != null,
                    onCopy = { copy(CopyText.build(state.question, state.selected)) },
                ) { vi, en ->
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
    if (model.reviewing) {
        { Primary("Tiếp theo", model::forward) }
    } else when (state) {
        is SessionScreenState.Preview -> {
            {
                TwoButtons("Biết rồi", model::markKnown) {
                    if (state.revealed) BigButton("Tiếp theo", model::nextPreview, it, contentPadding = pairPadding)
                    else BigButton("Lật thẻ", model::reveal, it, contentPadding = pairPadding)
                }
            }
        }

        is SessionScreenState.Recall -> {
            {
                if (state.revealed) {
                    TwoButtons("Chưa nhớ", { model.rate(false) }) {
                        BigButton("Nhớ", { model.rate(true) }, it, contentPadding = pairPadding)
                    }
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

/** Lề trong hẹp cho cặp nút đáy: mỗi nút chỉ được một phần hàng. */
internal val pairPadding = PaddingValues(horizontal = 8.dp)

/** Một nút phụ bên trái và nút chính bên phải. */
@Composable
internal fun TwoButtons(secondary: String, onSecondary: () -> Unit, primary: @Composable (Modifier) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onSecondary,
            Modifier.weight(1f).heightIn(min = 54.dp),
            shape = MaterialTheme.shapes.medium,
            contentPadding = pairPadding,
        ) { Text(secondary, maxLines = 1) }
        primary(Modifier.weight(1f))
    }
}

/** Một flashcard: chạm vào thẻ để lật qua lại. Nút loa trên thẻ vẫn bấm riêng được. */
@Composable
internal fun Flashcard(
    area: Area,
    word: Word,
    revealed: Boolean,
    furigana: Boolean,
    speaker: Speaker,
    onFlip: () -> Unit,
) {
    Box(
        // Không dùng hiệu ứng gợn: đổi cả mặt thẻ đã đủ thấy là vừa lật.
        Modifier.fillMaxWidth().clickable(
            interactionSource = null,
            indication = null,
            onClickLabel = "Lật thẻ",
            onClick = onFlip,
        )
    ) {
        CompositionLocalProvider(LocalCardTap provides onFlip) {
            if (revealed) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { WordDetail(word, furigana, speaker) }
            } else {
                FlashcardFront(area, word, speaker)
            }
        }
    }
}

/**
 * Mặt trước chỉ có từ, không furigana, để người học tự nhớ; từ tiếng Anh kèm phiên âm, kèm nút loa.
 * Thẻ là tấm bảng khung gỗ có chim đậu.
 */
@Composable
private fun FlashcardFront(area: Area, word: Word, speaker: Speaker) {
    val accent = area.accent
    val scenery = LocalExtraColors.current.scenery
    val scene = area.scene
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Card(
            Modifier.fillMaxWidth().padding(top = 44.dp),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = accent.soft, contentColor = accent.onSoft),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            border = BorderStroke(5.dp, scenery.wood),
        ) {
            Box(
                Modifier.fillMaxWidth().heightIn(min = 260.dp).drawBehind {
                    // Trang trí chỉ nằm ở hai góc, không chạm vào chữ.
                    val edge = 28.dp.toPx()
                    val corners = listOf(Offset(edge, edge), Offset(size.width - edge, size.height - edge))
                    corners.forEachIndexed { index, at ->
                        val side = if (index == 0) 1f else -1f
                        if (area.japanese) {
                            flora(scene, scenery, at, 13.dp.toPx(), index = index)
                            val small = at + Offset(side * 24.dp.toPx(), -side * 4.dp.toPx())
                            flora(scene, scenery, small, 7.dp.toPx(), index = index + 1)
                        } else {
                            leaf(scenery.leaf, at, side * 30.dp.toPx(), -side * 6.dp.toPx())
                            leaf(scenery.leaf, at, -side * 4.dp.toPx(), side * 26.dp.toPx())
                        }
                    }
                }.padding(horizontal = 16.dp, vertical = 40.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RubyText(
                        word.headword,
                        showReading = false,
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.displayMedium.copy(color = accent.onSoft),
                        centered = true,
                    )
                    word.speech?.let { speech ->
                        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            // Phiên âm của từ tiếng Nhật tự import là kana, phải ẩn ở mặt trước.
                            word.phonetic?.takeIf { speech == SpeechLanguage.EN }?.let {
                                Text(it, style = MaterialTheme.typography.titleLarge)
                            }
                            SpeakButton(word.spoken, speech, speaker)
                        }
                    }
                }
            }
        }
        Bird(LocalScene.current.mascot, Modifier.size(52.dp), sings = true)
    }
}
