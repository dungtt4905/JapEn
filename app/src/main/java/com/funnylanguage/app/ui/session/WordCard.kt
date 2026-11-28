package com.funnylanguage.app.ui.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.data.study.StudyRepository
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.Word
import com.funnylanguage.app.ui.RubyText
import kotlinx.coroutines.launch

/** Đầy đủ chi tiết một từ. */
@Composable
fun WordDetail(word: Word, showFurigana: Boolean) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (word.area == Area.JA) {
                RubyText(word.ruby, showFurigana, style = MaterialTheme.typography.headlineMedium)
                Field("Kana", word.kana.orEmpty(), japanese = true)
                word.hanViet?.let { Field("Hán Việt", it) }
                Field("Từ loại", word.posLabel)
            } else {
                Text(word.headword, style = MaterialTheme.typography.headlineMedium)
                Field("Từ loại", word.posLabel)
            }
            Field("Nghĩa Việt", word.meaningVi)
            Field("Nghĩa Anh", word.meaningEn)
            if (word.area == Area.EN) {
                Field("Từ đi kèm", word.collocations.joinToString(", "))
                Field("Đồng nghĩa", word.synonyms.joinToString(", "))
                Field("Họ từ", word.family.joinToString(", "))
            }
            Text("Ví dụ", style = MaterialTheme.typography.labelLarge)
            word.examples.forEach { example ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    RubyText(
                        example.text,
                        showFurigana,
                        style = MaterialTheme.typography.bodyLarge,
                        highlight = example.target,
                    )
                    Text(
                        example.translation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun Field(label: String, value: String, japanese: Boolean = false) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Text(
            value,
            style = MaterialTheme.typography.bodyLarge.let {
                if (japanese) it.merge(TextStyle(localeList = LocaleList("ja-JP"))) else it
            },
        )
    }
}

/**
 * "Sửa nghĩa" và "Báo nghi sai". [canEdit] tắt khi câu hỏi chưa trả lời,
 * vì hộp sửa nghĩa sẽ làm lộ đáp án.
 */
@Composable
fun WordActions(
    word: Word,
    study: StudyRepository,
    canEdit: Boolean,
    onEdit: (meaningVi: String, meaningEn: String) -> Unit,
) {
    var editing by rememberSaveable(word.id) { mutableStateOf(false) }
    var reporting by rememberSaveable(word.id) { mutableStateOf(false) }
    var note by remember(word.id) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(word.id) { note = study.reportNote(word.id) }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (canEdit) TextButton({ editing = true }) { Text("Sửa nghĩa") }
        TextButton({ reporting = true }) { Text(if (note == null) "Báo nghi sai" else "✓ Đã báo nghi sai") }
    }

    if (editing) {
        var vi by rememberSaveable(word.id) { mutableStateOf(word.meaningVi) }
        var en by rememberSaveable(word.id) { mutableStateOf(word.meaningEn) }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Sửa nghĩa") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(vi, { vi = it }, label = { Text("Nghĩa Việt") })
                    OutlinedTextField(en, { en = it }, label = { Text("Nghĩa Anh") })
                    Text("Để trống một ô để dùng lại nghĩa gốc.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton({
                    onEdit(vi, en)
                    editing = false
                }) { Text("Lưu") }
            },
            dismissButton = { TextButton({ editing = false }) { Text("Hủy") } },
        )
    }

    if (reporting) {
        var text by rememberSaveable(word.id) { mutableStateOf(note.orEmpty()) }
        AlertDialog(
            onDismissRequest = { reporting = false },
            title = { Text("Báo nghi sai: ${word.headword}") },
            text = {
                OutlinedTextField(text, { text = it }, label = { Text("Ghi chú (không bắt buộc)") })
            },
            confirmButton = {
                TextButton({
                    scope.launch {
                        study.report(word.id, text)
                        note = text.trim()
                    }
                    reporting = false
                }) { Text("Lưu") }
            },
            dismissButton = {
                if (note != null) {
                    TextButton({
                        scope.launch {
                            study.removeReport(word.id)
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
}
