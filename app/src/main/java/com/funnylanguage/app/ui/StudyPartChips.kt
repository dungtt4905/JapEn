package com.funnylanguage.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.StudyPart
import com.funnylanguage.app.domain.StudyParts
import com.funnylanguage.app.domain.parts

fun StudyPart.label(area: Area): String = when (this) {
    StudyPart.LESSON -> if (area == Area.ZH) "Bài học" else "Bài đọc"
    StudyPart.VOCAB -> if (area == Area.LOGI) "Thuật ngữ" else "Từ vựng"
    StudyPart.KANJI -> "Chiết tự"
    StudyPart.GRAMMAR -> "Ngữ pháp"
    StudyPart.READING -> "Đọc hiểu"
    StudyPart.LISTENING -> "Nghe hiểu"
    StudyPart.PRACTICE -> if (area == Area.EN) "Ngữ pháp" else "Câu luyện"
}

/** Công tắc các phần học của một khu. Phần tính ngày cuối cùng còn bật thì không bấm tắt được. */
@Composable
fun ColumnScope.StudyPartChips(area: Area, parts: StudyParts, onToggle: (StudyPart, Boolean) -> Unit) {
    Text("Phần muốn học", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        area.parts.forEach { part ->
            val on = parts.has(area, part)
            FilterChip(
                selected = on,
                onClick = { onToggle(part, !on) },
                label = { Text((if (on) "✓ " else "") + part.label(area)) },
                enabled = !on || parts.canTurnOff(area, part),
            )
        }
    }
    if (StudyPart.LESSON in area.parts) {
        Text(
            "Tắt ${StudyPart.LESSON.label(area).lowercase()} thì từ và câu luyện mở hết, không cần học bài trước.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
