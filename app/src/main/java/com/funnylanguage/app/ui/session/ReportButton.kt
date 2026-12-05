package com.funnylanguage.app.ui.session

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.funnylanguage.app.data.study.StudyRepository
import kotlinx.coroutines.launch

/** Trạng thái "Báo nghi sai" của một mục: [label] để hiện trên nút hoặc menu, [open] mở hộp ghi chú. */
class ReportHandle(val label: String, val open: () -> Unit)

/**
 * Giữ trạng thái và hộp thoại "Báo nghi sai" cho một mục bất kỳ; nơi gọi tự chọn hiện ở nút hay menu.
 * [title] không được chứa đáp án hay cách đọc.
 */
@Composable
fun rememberReport(itemId: String, title: String, study: StudyRepository): ReportHandle {
    var reporting by rememberSaveable(itemId) { mutableStateOf(false) }
    var note by remember(itemId) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(itemId) { note = study.reportNote(itemId) }

    if (reporting) {
        var text by rememberSaveable(itemId) { mutableStateOf(note.orEmpty()) }
        AlertDialog(
            onDismissRequest = { reporting = false },
            title = { Text(title) },
            text = {
                OutlinedTextField(text, { text = it }, label = { Text("Ghi chú (không bắt buộc)") })
            },
            confirmButton = {
                TextButton({
                    scope.launch {
                        study.report(itemId, text)
                        note = text.trim()
                    }
                    reporting = false
                }) { Text("Lưu") }
            },
            dismissButton = {
                if (note != null) {
                    TextButton({
                        scope.launch {
                            study.removeReport(itemId)
                            note = null
                        }
                        reporting = false
                    }) { Text("Bỏ báo") }
                } else {
                    TextButton({ reporting = false }) { Text("Hủy") }
                }
            },
        )
    }
    return ReportHandle(if (note == null) "Báo nghi sai" else "✓ Đã báo nghi sai") { reporting = true }
}

/** "Báo nghi sai" dạng nút chữ. */
@Composable
fun ReportButton(itemId: String, title: String, study: StudyRepository) {
    val report = rememberReport(itemId, title, study)
    TextButton(report.open) { Text(report.label) }
}
