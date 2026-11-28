package com.funnylanguage.app.ui.session

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import com.funnylanguage.app.domain.CopyText
import com.funnylanguage.app.domain.Question
import com.funnylanguage.app.domain.QuestionKind
import com.funnylanguage.app.ui.RubyText
import kotlinx.coroutines.launch

/**
 * Khung chung của các phiên học: nút đóng (hỏi lại nếu chưa [finished]) và chỗ báo "Đã sao chép".
 * [step] đổi thì trang cuộn về đầu. [content] nhận hàm sao chép câu hỏi.
 */
@Composable
fun SessionScaffold(
    step: Any,
    finished: Boolean,
    onClose: () -> Unit,
    topEnd: @Composable () -> Unit,
    content: @Composable (copy: (Question, Int?) -> Unit) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var confirmExit by remember { mutableStateOf(false) }
    val leave = { if (finished) onClose() else confirmExit = true }
    androidx.activity.compose.BackHandler(onBack = leave)

    val copy: (Question, Int?) -> Unit = { question, selected ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Câu hỏi", CopyText.build(question, selected)))
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar("Đã sao chép", duration = SnackbarDuration.Short)
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        key(step) {
            Column(
                Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(leave) { Text("✕ Đóng") }
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End) { topEnd() }
                }
                content(copy)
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
fun Header(title: String, position: Int, total: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("$title · $position/$total", style = MaterialTheme.typography.labelLarge)
        LinearProgressIndicator({ position.toFloat() / total }, Modifier.fillMaxWidth())
    }
}

@Composable
fun Primary(label: String, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(label) }
}

@Composable
fun CopyButton(onClick: () -> Unit) {
    OutlinedButton(onClick, Modifier.fillMaxWidth()) { Text("Sao chép hỏi AI") }
}

@Composable
fun Verdict(correct: Boolean) {
    Text(
        if (correct) "✓ Đúng" else "✗ Sai",
        style = MaterialTheme.typography.titleLarge,
        color = if (correct) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
    )
}

@Composable
fun QuestionBody(question: Question, selected: Int?, showFurigana: Boolean, onChoose: (Int) -> Unit) {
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
    question.context?.let { RubyText(it, ruby, style = MaterialTheme.typography.bodyLarge) }
    val promptStyle = if (question.kind == QuestionKind.TOEIC_GRAMMAR) {
        MaterialTheme.typography.titleLarge
    } else {
        MaterialTheme.typography.headlineSmall
    }
    RubyText(question.prompt, ruby, style = promptStyle)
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
