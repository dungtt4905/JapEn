package com.funnylanguage.app.ui.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.data.study.StudyRepository
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.Word
import com.funnylanguage.app.ui.AppCard
import com.funnylanguage.app.ui.RubyText
import com.funnylanguage.app.ui.accent

/** Đầy đủ chi tiết một từ. */
@Composable
fun WordDetail(word: Word, showFurigana: Boolean) {
    val accent = word.area.accent
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = accent.soft,
        contentColor = accent.onSoft,
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val headline = MaterialTheme.typography.headlineLarge.copy(color = accent.onSoft)
            if (word.kana != null || word.area == Area.JA) {
                RubyText(word.ruby, showFurigana, style = headline)
            } else {
                Text(word.headword, style = headline)
            }
            word.phonetic?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
            Text(word.meaningVi, style = MaterialTheme.typography.titleLarge)
            if (word.meaningEn.isNotBlank()) Text(word.meaningEn, style = MaterialTheme.typography.bodyLarge)
        }
    }
    // Từ tự import có thể chỉ có từ và nghĩa; ô nào trống thì ẩn.
    val fields = listOf(
        "Hán Việt" to word.hanViet.orEmpty(),
        "Từ loại" to word.posLabel,
        "Từ đi kèm" to word.collocations.joinToString(", "),
        "Đồng nghĩa" to word.synonyms.joinToString(", "),
        "Họ từ" to word.family.joinToString(", "),
    ).filter { it.second.isNotBlank() }
    if (word.kana != null || fields.isNotEmpty()) {
        AppCard(tree = 1) {
            word.kana?.let { Field("Kana", it, japanese = true) }
            fields.forEach { (label, value) -> Field(label, value) }
        }
    }
    if (word.examples.isNotEmpty()) {
        AppCard(tree = 2) {
            Text("Ví dụ", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            word.examples.forEach { ExampleBlock(it.text, it.target, it.translation, showFurigana) }
        }
    }
}

/** Một câu ví dụ kèm bản dịch, đặt trong khung riêng. */
@Composable
fun ExampleBlock(text: String, target: String, translation: String, showFurigana: Boolean) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            RubyText(text, showFurigana, style = MaterialTheme.typography.bodyLarge, highlight = target)
            if (translation.isNotBlank()) {
                Text(
                    translation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (canEdit) TextButton({ editing = true }) { Text("Sửa nghĩa") }
        ReportButton(word.id, "Báo nghi sai: ${word.headword}", study)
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
                    if (word.format == null || word.meaningEn.isNotBlank()) {
                        OutlinedTextField(en, { en = it }, label = { Text("Nghĩa Anh") })
                    }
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
}
