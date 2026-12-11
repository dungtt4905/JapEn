package com.funnylanguage.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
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
        ContentType.JA_WORD, ContentType.EN_WORD, ContentType.CUSTOM_WORD, ContentType.BJT_WORD, ContentType.LOGI_WORD,
        ContentType.ZH_WORD -> "Từ"
        ContentType.N2_PATTERN -> "Ngữ pháp"
        ContentType.KANJI -> "Chữ Hán"
        ContentType.TOEIC_QUESTION, ContentType.CUSTOM_QUESTION, ContentType.BJT_QUESTION, ContentType.LOGI_QUESTION,
        ContentType.BJT_REVIEW, ContentType.LOGI_REVIEW, ContentType.ZH_QUESTION, ContentType.ZH_REVIEW -> "Câu hỏi"
    }

private val dayMonth = DateTimeFormatter.ofPattern("dd/MM")

private fun StarredItem.schedule(today: LocalDate): String = when {
    known -> "Đã biết, không ôn"
    dueDate == null -> "Chưa học"
    !dueDate.isAfter(today) -> "Đến hạn ôn"
    dueDate == today.plusDays(1) -> "Ôn ngày mai"
    else -> "Ôn ngày ${dueDate.format(dayMonth)}"
}

/**
 * Thẻ gọn trên trang khu học: chỉ đếm số mục đánh dấu sao theo loại, bấm vào thì mở màn danh sách riêng.
 * Danh sách dài không còn đổ ra trang chính.
 */
@Composable
fun StarredSummaryCard(items: List<StarredItem>, onOpen: () -> Unit) {
    val today = LocalDate.now()
    val due = items.count { !it.known && it.dueDate != null && !it.dueDate.isAfter(today) }
    val ask = items.count { it.askUnstar }
    AppCard(
        Modifier.clip(MaterialTheme.shapes.large).clickable(role = Role.Button, onClick = onOpen),
        tree = 4,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = CircleShape, color = starColor.copy(alpha = 0.16f)) {
                Icon(AppIcons.Star, null, Modifier.padding(10.dp).size(26.dp), tint = starColor)
            }
            Column(Modifier.weight(1f)) {
                Text("Đánh dấu sao", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (items.isEmpty()) "Chưa có mục nào"
                    else items.groupBy { it.type.group }.entries.joinToString(" · ") { "${it.value.size} ${it.key.lowercase()}" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val notes = listOfNotNull(
                    due.takeIf { it > 0 }?.let { "$it mục đến hạn ôn" },
                    ask.takeIf { it > 0 }?.let { "$it mục chờ hỏi bỏ sao" },
                )
                if (notes.isNotEmpty()) {
                    Text(
                        notes.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Icon(AppIcons.ChevronRight, "Xem danh sách", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Màn danh sách mục đánh dấu sao của một khu học hay một chủ đề: lọc theo loại, tìm theo chữ,
 * bỏ sao hoặc giữ sao ngay trên từng dòng. Danh sách cuộn lười nên nhiều mục vẫn mượt.
 */
@Composable
fun StarredScreen(
    title: String,
    scene: Scene,
    progress: ProgressRepository,
    load: suspend () -> List<StarredItem>,
    onBack: () -> Unit,
) {
    val reload = remember { mutableIntStateOf(0) }
    val starred = rememberOnResume(reload.intValue) { load() }
    val scope = rememberCoroutineScope()
    var group by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    val today = LocalDate.now()

    fun change(block: suspend () -> Unit) {
        scope.launch {
            block()
            reload.intValue++
        }
    }

    LazyAppScreen("Đánh dấu sao · $title", onBack, scene) {
        if (starred == null) {
            item { LoadingBird(Modifier.fillMaxWidth()) }
            return@LazyAppScreen
        }
        if (starred.isEmpty()) {
            item {
                AppCard(tree = 4) {
                    EmptyNote("Chưa có mục nào. Bấm ngôi sao khi học để mục khó được ôn dày hơn.")
                }
            }
            return@LazyAppScreen
        }
        val groups = starred.groupBy { it.type.group }
        item(key = "filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (starred.size > SEARCH_FROM) {
                    OutlinedTextField(
                        query,
                        { query = it },
                        Modifier.fillMaxWidth(),
                        placeholder = { Text("Tìm trong ${starred.size} mục") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        trailingIcon = if (query.isEmpty()) null else {
                            { IconButton({ query = "" }) { Icon(AppIcons.Close, "Xóa chữ tìm") } }
                        },
                    )
                }
                if (groups.size > 1) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(group == null, { group = null }, label = { Text("Tất cả (${starred.size})") })
                        groups.forEach { (name, entries) ->
                            FilterChip(group == name, { group = name }, label = { Text("$name (${entries.size})") })
                        }
                    }
                }
            }
        }
        val shown = starred.filter { item ->
            (group == null || item.type.group == group) &&
                (query.isBlank() || item.title.contains(query.trim(), ignoreCase = true))
        }
        if (shown.isEmpty()) {
            item(key = "none") { EmptyNote("Không có mục nào khớp.") }
        }
        items(shown, key = { it.itemId }) { entry ->
            StarredRow(
                entry,
                today,
                showGroup = group == null && groups.size > 1,
                onUnstar = { change { progress.setStarred(entry.itemId, false) } },
                onKeep = { change { progress.keepStarred(entry.itemId) } },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

/** Từ bao nhiêu mục thì hiện ô tìm. */
private const val SEARCH_FROM = 8

@Composable
private fun StarredRow(
    item: StarredItem,
    today: LocalDate,
    showGroup: Boolean,
    onUnstar: () -> Unit,
    onKeep: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            Modifier.padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SelectionContainer { Text(item.title, style = MaterialTheme.typography.bodyLarge) }
                Text(
                    if (showGroup) "${item.type.group} · ${item.schedule(today)}" else item.schedule(today),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (item.askUnstar) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Còn khó không?", style = MaterialTheme.typography.bodySmall)
                        TextButton(onKeep) { Text("Còn khó") }
                        TextButton(onUnstar) { Text("Bỏ sao") }
                    }
                }
            }
            IconButton(onUnstar) {
                Icon(AppIcons.Star, "Bỏ đánh dấu sao", tint = starColor)
            }
        }
    }
}
