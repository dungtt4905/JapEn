package com.funnylanguage.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.db.ItemProgressEntity
import com.funnylanguage.app.data.db.ItemStatus
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.Kanji
import com.funnylanguage.app.domain.Word

private const val GROUP = 20
private const val PER_ROW = 5

private class KanjiTable(
    val level: String,
    val kanji: List<Kanji>,
    val states: Map<String, ItemProgressEntity>,
    val words: List<Word>,
)

/** Bảng mọi chữ của cấp đang học, theo thứ tự trong tài liệu; chạm một chữ để xem mẹo ghi nhớ. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KanjiTableScreen(container: AppContainer, onBack: () -> Unit) {
    val table = rememberOnResume {
        val level = container.kanji.level()
        KanjiTable(
            level.name,
            container.kanji.all().filter { it.level == level },
            container.kanji.states(),
            container.study.words(Area.JA),
        )
    }
    var query by rememberSaveable { mutableStateOf("") }
    var open by rememberSaveable { mutableStateOf<String?>(null) }

    LazyAppScreen("Bảng chữ${table?.let { " ${it.level}" }.orEmpty()}", onBack, Area.JA.scene) {
        if (table == null) {
            item { LoadingBird(Modifier.fillMaxWidth()) }
            return@LazyAppScreen
        }
        item(key = "search") {
            OutlinedTextField(
                query,
                { query = it },
                Modifier.fillMaxWidth(),
                placeholder = { Text("Tìm theo chữ, âm Hán Việt hoặc nghĩa") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                trailingIcon = if (query.isEmpty()) null else {
                    { IconButton({ query = "" }) { Icon(AppIcons.Close, "Xóa chữ tìm") } }
                },
            )
        }
        val shown = table.kanji.filter { it.matches(query) }
        if (shown.isEmpty()) item(key = "none") { EmptyNote("Không có chữ nào khớp.") }
        shown.chunked(GROUP).forEachIndexed { index, group ->
            if (query.isBlank()) {
                item(key = "group$index") {
                    Text(
                        "Nhóm ${index + 1} · chữ ${index * GROUP + 1}–${index * GROUP + group.size}",
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
            group.chunked(PER_ROW).forEach { row ->
                item(key = row.first().id) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { kanji ->
                            KanjiTile(kanji, table.states[kanji.id]?.status, Modifier.weight(1f)) { open = kanji.id }
                        }
                        repeat(PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }

    val picked = table?.kanji?.firstOrNull { it.id == open }
    if (picked != null) {
        ModalBottomSheet(
            onDismissRequest = { open = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                KanjiDetail(picked, wordsWith(picked, table.words), container.speaker)
                StarButton(picked.id, container.progress, labelled = true, Modifier.fillMaxWidth())
            }
        }
    }
}

/** Một ô chữ; nền cho biết chữ đang học, đã biết hay chưa học. */
@Composable
private fun KanjiTile(kanji: Kanji, status: ItemStatus?, modifier: Modifier, onClick: () -> Unit) {
    val accent = Area.JA.accent
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier.clickable(role = Role.Button, onClickLabel = "Xem mẹo", onClick = onClick),
        shape = MaterialTheme.shapes.small,
        color = when (status) {
            ItemStatus.LEARNING -> accent.soft
            ItemStatus.KNOWN -> colors.tertiaryContainer
            null -> colors.surfaceContainerLow
        },
        contentColor = when (status) {
            ItemStatus.LEARNING -> accent.onSoft
            ItemStatus.KNOWN -> colors.onTertiaryContainer
            null -> colors.onSurface
        },
    ) {
        Column(Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(kanji.char, style = japaneseStyle(MaterialTheme.typography.headlineMedium))
            Text(
                kanji.hanViet,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
