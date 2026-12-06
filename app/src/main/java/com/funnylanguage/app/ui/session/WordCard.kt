package com.funnylanguage.app.ui.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import android.content.Context
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.data.study.StudyRepository
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.Furigana
import com.funnylanguage.app.domain.SpeechLanguage
import com.funnylanguage.app.domain.Word
import com.funnylanguage.app.platform.Speaker
import com.funnylanguage.app.ui.AppCard
import com.funnylanguage.app.ui.AppIcons
import com.funnylanguage.app.ui.LocalHanLocale
import com.funnylanguage.app.ui.RubyText
import com.funnylanguage.app.ui.accent

/** Đầy đủ chi tiết một từ; có [speaker] thì từ đọc được có nút nghe phát âm. */
@Composable
fun WordDetail(word: Word, showFurigana: Boolean, speaker: Speaker? = null) {
    val accent = word.area.accent
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = accent.soft,
        contentColor = accent.onSoft,
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val headline = MaterialTheme.typography.headlineLarge.copy(color = accent.onSoft)
            if (word.kana != null || word.area.japanese) {
                RubyText(word.ruby, showFurigana, style = headline)
            } else {
                Text(word.headword, style = headline)
            }
            val speech = word.speech?.takeIf { speaker != null }
            if (word.phonetic != null || speech != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    word.phonetic?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
                    if (speaker != null && speech != null) SpeakButton(word.spoken, speech, speaker)
                }
            }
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
            word.kana?.let { Field(if (word.area == Area.ZH) "Pinyin" else "Kana", it, japanese = word.area != Area.ZH) }
            fields.forEach { (label, value) -> Field(label, value) }
        }
    }
    if (word.examples.isNotEmpty()) {
        AppCard(tree = 2) {
            Text("Ví dụ", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            val speech = word.speech
            word.examples.forEach {
                ExampleBlock(
                    it.text, it.target, it.translation, showFurigana,
                    speaker = speaker?.takeIf { speech != null }, speech = speech,
                )
            }
        }
    }
}

/** Nút loa đọc [text]; máy không có giọng đọc của [language] thì báo cách cài. */
@Composable
fun SpeakButton(text: String, language: SpeechLanguage, speaker: Speaker, description: String = "Nghe phát âm") {
    val context = LocalContext.current
    // Nền tròn nhạt theo màu chữ của khối chứa nên hợp với mọi thẻ và cả nền tối.
    val tint = LocalContentColor.current
    IconButton(
        { speakAloud(context, speaker, text, language) },
        Modifier.padding(horizontal = 4.dp),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = tint.copy(alpha = 0.10f),
            contentColor = tint,
        ),
    ) {
        Icon(AppIcons.VolumeUp, description, Modifier.size(22.dp))
    }
}

/** Đọc [text]; máy không có giọng đọc của [language] thì báo cách cài. */
fun speakAloud(context: Context, speaker: Speaker, text: String, language: SpeechLanguage) {
    speaker.speak(Furigana.spokenFor(text, language), language) { ok ->
        if (!ok) {
            val hint = "Máy chưa có giọng đọc ${language.label}. " +
                "Cài trong Cài đặt › Chuyển văn bản thành giọng nói."
            Toast.makeText(context, hint, Toast.LENGTH_LONG).show()
        }
    }
}

/** Một câu ví dụ kèm bản dịch, đặt trong khung riêng. */
@Composable
fun ExampleBlock(
    text: String,
    target: String,
    translation: String,
    showFurigana: Boolean,
    speaker: Speaker? = null,
    speech: SpeechLanguage? = null,
) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp)) {
            Column(
                Modifier.weight(1f).padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                RubyText(text, showFurigana, style = MaterialTheme.typography.bodyLarge, highlight = target)
                if (translation.isNotBlank()) {
                    Text(
                        translation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (speaker != null && speech != null) {
                SpeakButton(text, speech, speaker, description = "Nghe câu ví dụ")
            } else {
                Spacer(Modifier.width(12.dp))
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
                if (japanese) it.merge(TextStyle(localeList = LocaleList(LocalHanLocale.current))) else it
            },
        )
    }
}

/**
 * Một hàng công cụ dưới thẻ: "Sao chép hỏi AI" và menu ⋯ chứa "Sửa nghĩa", "Báo nghi sai".
 * [canEdit] tắt khi câu hỏi chưa trả lời, vì hộp sửa nghĩa sẽ làm lộ đáp án.
 */
@Composable
fun WordActions(
    word: Word,
    study: StudyRepository,
    canEdit: Boolean,
    onCopy: () -> Unit,
    onEdit: (meaningVi: String, meaningEn: String) -> Unit,
) {
    var editing by rememberSaveable(word.id) { mutableStateOf(false) }
    var menu by remember(word.id) { mutableStateOf(false) }
    val report = rememberReport(word.id, "Báo nghi sai: ${word.headword}", study)

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.weight(1f)) { CopyButton(onCopy) }
        Box {
            // Viền cùng màu với nút "Sao chép hỏi AI" bên cạnh.
            OutlinedIconButton(
                { menu = true },
                Modifier.size(48.dp),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Icon(AppIcons.More, "Thêm thao tác")
            }
            DropdownMenu(menu, { menu = false }) {
                if (canEdit) {
                    DropdownMenuItem(
                        text = { Text("Sửa nghĩa") },
                        leadingIcon = { Icon(AppIcons.Edit, null, Modifier.size(20.dp)) },
                        onClick = {
                            menu = false
                            editing = true
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text(report.label) },
                    leadingIcon = { Icon(AppIcons.Flag, null, Modifier.size(20.dp)) },
                    onClick = {
                        menu = false
                        report.open()
                    },
                )
            }
        }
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
