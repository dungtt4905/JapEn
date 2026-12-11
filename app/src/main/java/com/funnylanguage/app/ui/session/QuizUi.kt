package com.funnylanguage.app.ui.session

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.intl.LocaleList
import com.funnylanguage.app.domain.Furigana
import com.funnylanguage.app.ui.LocalTextPicker
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.domain.Question
import com.funnylanguage.app.domain.QuestionKind
import com.funnylanguage.app.ui.AppCard
import com.funnylanguage.app.ui.AppIcons
import com.funnylanguage.app.ui.BigButton
import com.funnylanguage.app.ui.Bird
import com.funnylanguage.app.ui.BirdProgress
import com.funnylanguage.app.ui.LocalExtraColors
import com.funnylanguage.app.ui.Pose
import com.funnylanguage.app.ui.LocalHanLocale
import com.funnylanguage.app.ui.RubyText
import com.funnylanguage.app.ui.hanLocale
import com.funnylanguage.app.ui.Scene
import com.funnylanguage.app.ui.SceneBackground
import com.funnylanguage.app.ui.StatTile
import com.funnylanguage.app.ui.sceneAccent
import kotlinx.coroutines.launch

/**
 * Khung chung của các phiên học: nút đóng (hỏi lại nếu chưa [finished]) và chỗ báo "Đã sao chép".
 * [step] đổi thì trang cuộn về đầu. [bottom] là các nút thao tác luôn hiện ở đáy màn hình.
 * [content] nhận hàm sao chép câu hỏi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionScaffold(
    step: Any,
    finished: Boolean,
    onClose: () -> Unit,
    scene: Scene,
    /** Lùi lại thẻ hoặc câu trước để xem; null khi chưa có gì phía trước. */
    onBack: (() -> Unit)? = null,
    topEnd: @Composable () -> Unit,
    bottom: (@Composable () -> Unit)? = null,
    /** Nút của mục đang học, đứng bên trái thanh đáy; tham số đúng khi thanh không còn nút nào khác. */
    star: (@Composable (alone: Boolean) -> Unit)? = null,
    content:@Composable (copy: (String) -> Unit) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var confirmExit by remember { mutableStateOf(false) }
    val leave = { if (finished) onClose() else confirmExit = true }
    androidx.activity.compose.BackHandler(onBack = leave)

    val copy: (String) -> Unit = { text ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Hỏi AI", text))
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar("Đã sao chép", duration = SnackbarDuration.Short)
        }
    }

    // Đoạn chữ đang mở trong hộp sao chép; null khi hộp đóng.
    var picked by remember { mutableStateOf<String?>(null) }

    SceneBackground(scene, quiet = true) {
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (bottom != null || star != null || onBack != null) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                    Row(
                        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        onBack?.let { back ->
                            OutlinedButton(
                                back,
                                // Hẹp để hàng nút đáy còn chỗ cho chữ nằm một dòng.
                                Modifier.width(52.dp).heightIn(min = 54.dp),
                                shape = MaterialTheme.shapes.medium,
                                contentPadding = PaddingValues(0.dp),
                            ) { Icon(AppIcons.Back, "Lùi lại thẻ trước", Modifier.size(24.dp)) }
                        }
                        // Đổi bước thì nút sao theo mục mới.
                        star?.let { it(bottom == null) }
                        if (bottom != null) Box(Modifier.weight(1f)) { bottom() }
                    }
                }
            }
        },
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = { IconButton(leave) { Icon(AppIcons.Close, "Đóng") } },
                actions = {
                    topEnd()
                    Spacer(Modifier.width(12.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { padding ->
        key(step) {
            // Chữ trong thẻ và câu hỏi bôi đen sao chép được; chữ Nhật có furigana thì nhấn giữ.
            CompositionLocalProvider(LocalTextPicker provides { picked = it }) {
                SelectionContainer(Modifier.padding(padding)) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        content(copy)
                    }
                }
            }
        }
    }
    }

    picked?.let { text ->
        AlertDialog(
            onDismissRequest = { picked = null },
            title = { Text("Sao chép") },
            text = {
                SelectionContainer {
                    Text(text, style = MaterialTheme.typography.titleLarge.copy(localeList = japaneseLocale(text, LocalHanLocale.current)))
                }
            },
            confirmButton = {
                TextButton({
                    copy(text)
                    picked = null
                }) { Text("Sao chép tất cả") }
            },
            dismissButton = { TextButton({ picked = null }) { Text("Đóng") } },
        )
    }

    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            icon = { Bird(scene.mascot, Modifier.size(56.dp), pose = Pose.TILT) },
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

/** Chữ Hán và kana cần phông tiếng Nhật (khu tiếng Trung: phông giản thể); chữ khác theo ngôn ngữ của máy. */
private fun japaneseLocale(text: String, han: String): LocaleList? =
    if (text.any { it in '぀'..'ヿ' || it in '㐀'..'鿿' }) hanLocale(text, han) else null

@Composable
fun Header(title: String, position: Int, total: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                color = sceneAccent()?.strong ?: MaterialTheme.colorScheme.primary,
            )
            Text("$position/$total", style = MaterialTheme.typography.labelLarge)
        }
        BirdProgress(position.toFloat() / total)
    }
}

@Composable
fun Primary(label: String, onClick: () -> Unit) {
    BigButton(label, onClick)
}

/** Nút chính trong cặp nút đáy. */
@Composable
internal fun Primary(label: String, onClick: () -> Unit, modifier: Modifier) {
    BigButton(label, onClick, modifier, contentPadding = pairPadding)
}

@Composable
fun CopyButton(onClick: () -> Unit) {
    OutlinedButton(onClick, Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = MaterialTheme.shapes.medium) {
        Icon(AppIcons.Copy, null, Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Sao chép hỏi AI")
    }
}

/** Đúng hay sai. Trả lời đúng mà [onGuess] khác null thì có nút nhận là mình đoán. */
@Composable
fun Verdict(correct: Boolean, guessed: Boolean = false, onGuess: (() -> Unit)? = null) {
    val success = LocalExtraColors.current.success
    val colors = MaterialTheme.colorScheme
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (correct) success.soft else colors.errorContainer,
        contentColor = if (correct) success.onSoft else colors.onErrorContainer,
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (correct) "✓ Đúng" else "✗ Sai",
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                )
                AnswerBird(correct)
            }
            if (correct && guessed) {
                Text(
                    "Tính là chưa thuộc, câu này sẽ quay lại sớm.",
                    Modifier.padding(bottom = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else if (correct && onGuess != null) {
                OutlinedButton(
                    onGuess,
                    Modifier.fillMaxWidth().padding(bottom = 6.dp).heightIn(min = 44.dp),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = success.onSoft),
                    border = BorderStroke(1.dp, success.strong),
                ) { Text("Mình đoán thôi") }
            }
        }
    }
}

/** Màn tổng kết cuối phiên; [correct] null khi phiên không có mục nào. */
@Composable
fun SummaryCard(title: String, correct: Int?, wrong: Int) {
    val success = LocalExtraColors.current.success
    AppCard(tree = 3) {
        if (correct != null) Flock(correct, wrong)
        Text(title, style = MaterialTheme.typography.headlineSmall)
        if (correct != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Đúng", "$correct", Modifier.weight(1f), success.soft, success.onSoft)
                StatTile(
                    "Sai",
                    "$wrong",
                    Modifier.weight(1f),
                    MaterialTheme.colorScheme.errorContainer,
                    MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }
}

@Composable
fun QuestionBody(
    question: Question,
    selected: Int?,
    showFurigana: Boolean,
    showTranslation: Boolean = true,
    /** Đọc to hội thoại của câu nghe hiểu; tham số là đọc chậm. */
    onListen: ((Boolean) -> Unit)? = null,
    onChoose: (Int) -> Unit,
) {
    // Câu cách đọc không bao giờ hiện furigana (hay pinyin).
    val ruby = showFurigana && question.kind != QuestionKind.READING
    val request = when (question.kind) {
        QuestionKind.MEANING -> "Chọn nghĩa đúng của từ"
        QuestionKind.WORD -> "Chọn từ đúng với nghĩa"
        QuestionKind.CLOZE -> "Chọn từ điền vào chỗ trống"
        QuestionKind.READING -> "Chọn cách đọc đúng"
        QuestionKind.SYNONYM -> "Chọn từ đồng nghĩa"
        QuestionKind.JA_GRAMMAR, QuestionKind.TOEIC_GRAMMAR, QuestionKind.BJT, QuestionKind.LOGI, QuestionKind.ZH,
        QuestionKind.CUSTOM -> "Chọn đáp án đúng"
        QuestionKind.KANJI_MEANING -> "Chọn âm Hán Việt và nghĩa của chữ"
        QuestionKind.KANJI_CHAR -> "Chọn chữ Hán đúng"
    }
    val sentence = question.kind == QuestionKind.TOEIC_GRAMMAR || question.kind == QuestionKind.BJT ||
        question.kind == QuestionKind.LOGI || question.kind == QuestionKind.ZH || question.kind == QuestionKind.CUSTOM
    val promptStyle = when {
        sentence -> MaterialTheme.typography.titleLarge
        // Hỏi bằng một chữ Hán thì để thật to, đủ nhìn rõ từng nét.
        question.kind == QuestionKind.KANJI_MEANING -> MaterialTheme.typography.displayLarge
        else -> MaterialTheme.typography.headlineSmall
    }
    val optionStyle = if (question.kind == QuestionKind.KANJI_CHAR) {
        MaterialTheme.typography.headlineMedium
    } else {
        MaterialTheme.typography.bodyLarge
    }
    AppCard(tree = question.itemId.hashCode()) {
        Text(
            request,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (question.listening && onListen != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({ onListen(false) }, Modifier.heightIn(min = 44.dp)) { Text("🔊 Nghe hội thoại") }
                OutlinedButton({ onListen(true) }, Modifier.heightIn(min = 44.dp)) { Text("🐢 Chậm") }
            }
        }
        // Câu nghe hiểu chỉ hiện chữ của hội thoại sau khi trả lời.
        if (!question.listening || selected != null) {
            question.context?.let { RubyText(it, ruby, style = MaterialTheme.typography.bodyLarge) }
        }
        RubyText(question.prompt, ruby, style = promptStyle)
        // Tắt dịch chỉ giấu trước khi trả lời; trả lời xong thì hiện lại để đối chiếu.
        if (showTranslation || selected != null) {
            question.hint?.let { Text("Gợi ý: $it", style = MaterialTheme.typography.bodyMedium) }
        }
        question.note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    }

    val colors = MaterialTheme.colorScheme
    val success = LocalExtraColors.current.success
    val pick = LocalTextPicker.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        question.options.forEachIndexed { index, option ->
            val answered = selected != null
            val isAnswer = answered && index == question.answerIndex
            val isWrongPick = answered && index == selected && !isAnswer
            val edge = when {
                isAnswer -> success.strong
                isWrongPick -> colors.error
                else -> colors.outlineVariant
            }
            val shape = MaterialTheme.shapes.medium
            Surface(
                shape = shape,
                color = when {
                    isAnswer -> success.soft
                    isWrongPick -> colors.errorContainer
                    else -> colors.surfaceContainerLow
                },
                contentColor = when {
                    isAnswer -> success.onSoft
                    isWrongPick -> colors.onErrorContainer
                    else -> colors.onSurface
                },
                border = BorderStroke(if (isAnswer || isWrongPick) 2.dp else 1.dp, edge),
                // Chạm để chọn, nhấn giữ để sao chép; trả lời rồi thì chỉ còn sao chép.
                modifier = Modifier.fillMaxWidth().clip(shape).combinedClickable(
                    role = Role.Button,
                    onLongClickLabel = "Sao chép",
                    onLongClick = pick?.let { { it(Furigana.plain(option)) } },
                    onClick = { if (!answered) onChoose(index) },
                ),
            ) {
                // Nút đáp án tự xử lý nhấn giữ, chữ bên trong không bôi đen riêng.
                CompositionLocalProvider(LocalTextPicker provides null) {
                DisableSelection {
                Row(
                    Modifier.heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        Modifier.size(30.dp),
                        shape = CircleShape,
                        color = when {
                            isAnswer -> success.strong
                            isWrongPick -> colors.error
                            else -> colors.secondaryContainer
                        },
                        contentColor = when {
                            isAnswer -> success.onStrong
                            isWrongPick -> colors.onError
                            else -> colors.onSecondaryContainer
                        },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                if (isAnswer) "✓" else if (isWrongPick) "✗" else "${index + 1}",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                    RubyText(option, ruby, Modifier.weight(1f), style = optionStyle)
                }
                }
                }
            }
        }
    }
}
