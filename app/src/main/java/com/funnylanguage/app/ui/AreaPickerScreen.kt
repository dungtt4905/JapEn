package com.funnylanguage.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.PartPreset
import com.funnylanguage.app.domain.StudyPart
import com.funnylanguage.app.domain.StudyParts

/** Mô tả ngắn của khu học, để người dùng chọn học gì. */
val Area.summary: String
    get() = when (this) {
        Area.JA -> "Từ vựng và ngữ pháp JLPT N2 hoặc N1, kèm kỹ năng đọc và nghe mỗi ngày."
        Area.EN -> "Từ vựng và câu ngữ pháp TOEIC."
        Area.BJT -> "Tiếng Nhật dùng trong công việc: từ vựng và câu luyện BJT."
        Area.LOGI -> "Thuật ngữ tiếng Anh, sổ tay 27 bài và câu luyện về logistics, xuất nhập khẩu."
        Area.ZH -> "Cho người mới bắt đầu: pinyin, thanh điệu, chữ Hán, 150 từ và ngữ pháp HSK1, hội thoại, đề thi thử."
        Area.CUSTOM -> "Từ vựng và quiz bạn tự import."
    }

private val PartPreset.label: String
    get() = when (this) {
        PartPreset.VOCAB_ONLY -> "Chỉ từ vựng"
        PartPreset.NO_READING_LISTENING -> "Không đọc, nghe"
        PartPreset.ALL -> "Đầy đủ"
    }

/** Một khu học có công tắc bật/tắt, mang theme của khu. Cả thẻ bấm được. */
@Composable
fun AreaToggleCard(
    area: Area,
    checked: Boolean,
    enabled: Boolean = true,
    /** Phần thêm dưới dòng công tắc (ví dụ chọn cấp độ), chỉ hiện khi khu đang bật. */
    extra: (@Composable ColumnScope.() -> Unit)? = null,
    onToggle: (Boolean) -> Unit,
) {
    val scene = area.scene
    SeasonTheme(scene) {
        CompositionLocalProvider(LocalScene provides scene, LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            SectionCard(
                area.title,
                Modifier.toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onToggle),
                tree = area.ordinal % 3 + 1,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(area.summary, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    // Cả thẻ đã nhận chạm nên công tắc chỉ để hiển thị.
                    Switch(checked, onCheckedChange = null, enabled = enabled)
                }
                if (checked && extra != null) extra()
            }
        }
    }
}

/**
 * Chọn khu muốn học ở lần mở app đầu tiên (người đang dùng được hỏi một lần sau khi cập nhật, khu đã từng học được
 * chọn sẵn). Phải chọn ít nhất một khu.
 */
@Composable
fun AreaPickerScreen(
    initial: Set<Area>,
    onDone: (Set<Area>, Map<Area, Set<StudyPart>>) -> Unit,
) = SceneBackground(Scene.FOREST) {
    var chosen by remember { mutableStateOf(initial) }
    var parts by remember { mutableStateOf(StudyParts()) }
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            "Bạn muốn học gì?",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            "Chọn một hoặc nhiều chủ đề. Màn chính, thói quen và lời nhắc chỉ gồm các chủ đề bạn chọn.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PartPreset.entries.forEach { preset ->
                FilterChip(
                    selected = Area.builtIn.all { parts.of(it) == preset.parts.of(it) },
                    onClick = { parts = preset.parts },
                    label = { Text(preset.label) },
                )
            }
        }
        Area.builtIn.forEach { area ->
            AreaToggleCard(
                area, area in chosen,
                extra = { StudyPartChips(area, parts) { part, on -> parts = parts.with(area, part, on) } },
            ) { on -> chosen = if (on) chosen + area else chosen - area }
        }
        BigButton(
            if (chosen.isEmpty()) "Chọn ít nhất một chủ đề" else "Bắt đầu học",
            { if (chosen.isNotEmpty()) onDone(chosen, parts.off) },
            enabled = chosen.isNotEmpty(),
        )
        Text(
            "Thêm hoặc bớt chủ đề bất cứ lúc nào trong Cài đặt. Tiến độ của chủ đề đã bớt vẫn được giữ.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}
