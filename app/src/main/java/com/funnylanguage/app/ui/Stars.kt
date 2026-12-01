package com.funnylanguage.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.data.progress.ProgressRepository
import com.funnylanguage.app.data.study.StarredItem
import com.funnylanguage.app.domain.ContentType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

/** Vàng đậm cho nền sáng, vàng tươi cho nền tối. */
private val starColor: Color
    @Composable get() = if (LocalExtraColors.current.scenery.night) Color(0xFFFFCF4D) else Color(0xFFB57900)

/**
 * Nút ngôi sao bật tắt đánh dấu một mục, đặt ở thanh đáy cho vừa tầm ngón cái. [labelled] thêm chữ khi
 * thanh không có nút nào khác. Không hiện gì của mục nên dùng được khi chưa trả lời.
 */
@Composable
fun StarButton(itemId: String, progress: ProgressRepository, labelled: Boolean, modifier: Modifier = Modifier) {
    val marks = remember(itemId) { progress.watchMark(itemId) }
    val mark by marks.collectAsState(null)
    val starred = mark?.itemId == itemId
    val scope = rememberCoroutineScope()
    OutlinedButton(
        { scope.launch { progress.setStarred(itemId, !starred) } },
        modifier.heightIn(min = 54.dp).widthIn(min = 64.dp),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (starred) starColor.copy(alpha = 0.16f) else Color.Transparent,
        ),
        border = BorderStroke(1.dp, if (starred) starColor else MaterialTheme.colorScheme.outline),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) {
        Icon(
            if (starred) AppIcons.Star else AppIcons.StarOutline,
            // Có chữ bên cạnh thì trình đọc màn hình đọc chữ.
            if (labelled) null else if (starred) "Bỏ đánh dấu sao" else "Đánh dấu sao",
            Modifier.size(28.dp),
            tint = if (starred) starColor else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (labelled) {
            Spacer(Modifier.width(8.dp))
            Text(
                if (starred) "Đã đánh dấu sao" else "Đánh dấu sao",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/** Hỏi bỏ sao khi mục đã nhớ lâu; chỉ hiện khi đến lúc hỏi. */
@Composable
fun UnstarPrompt(itemId: String, progress: ProgressRepository) {
    val marks = remember(itemId) { progress.watchMark(itemId) }
    val mark by marks.collectAsState(null)
    if (mark?.itemId != itemId || mark?.askUnstar != true) return
    val scope = rememberCoroutineScope()
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text("Mục này còn khó không?", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton({ scope.launch { progress.setStarred(itemId, false) } }) { Text("Bỏ sao") }
                TextButton({ scope.launch { progress.keepStarred(itemId) } }) { Text("Còn khó") }
            }
        }
    }
}

private val ContentType.group: String
    get() = when (this) {
        ContentType.JA_WORD, ContentType.EN_WORD, ContentType.CUSTOM_WORD -> "Từ"
        ContentType.N2_PATTERN -> "Ngữ pháp"
        ContentType.TOEIC_QUESTION, ContentType.CUSTOM_QUESTION -> "Câu hỏi"
    }

private const val COLLAPSED = 5
private val dayMonth = DateTimeFormatter.ofPattern("dd/MM")

private fun StarredItem.schedule(today: LocalDate): String = when {
    known -> "Đã biết, không ôn"
    dueDate == null -> "Chưa học"
    !dueDate.isAfter(today) -> "Đến hạn ôn"
    dueDate == today.plusDays(1) -> "Ôn ngày mai"
    else -> "Ôn ngày ${dueDate.format(dayMonth)}"
}

/** Danh sách mục đánh dấu sao, chia theo loại; dài thì thu gọn mỗi loại còn vài dòng. */
@Composable
fun StarredCard(items: List<StarredItem>, onUnstar: (String) -> Unit, onKeep: (String) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val today = LocalDate.now()
    SectionCard("Đánh dấu sao", tree = 4) {
        if (items.isEmpty()) {
            EmptyNote("Chưa có mục nào. Bấm ngôi sao khi học để mục khó được ôn dày hơn.")
        }
        items.groupBy { it.type.group }.forEach { (group, entries) ->
            Text(
                "$group (${entries.size})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            (if (expanded) entries else entries.take(COLLAPSED)).forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        SelectionContainer { Text(item.title) }
                        Text(
                            item.schedule(today),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (item.askUnstar) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Còn khó không?", style = MaterialTheme.typography.bodySmall)
                                TextButton({ onKeep(item.itemId) }) { Text("Còn khó") }
                            }
                        }
                    }
                    IconButton({ onUnstar(item.itemId) }) {
                        Icon(AppIcons.Star, "Bỏ đánh dấu sao", tint = starColor)
                    }
                }
            }
        }
        if (items.groupBy { it.type.group }.any { it.value.size > COLLAPSED }) {
            TextButton({ expanded = !expanded }) {
                Text(if (expanded) "Thu gọn" else "Xem tất cả (${items.size})")
            }
        }
    }
}
