package com.funnylanguage.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.study.DeckProgress
import com.funnylanguage.app.data.study.ReportedItem
import com.funnylanguage.app.data.study.TopicException
import com.funnylanguage.app.data.study.TopicOverview
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.Cue
import kotlinx.coroutines.launch

/** Loại dữ liệu đang nhập vào chủ đề. */
enum class ImportKind(val label: String) { VOCAB("từ vựng"), QUIZ("quiz") }

/** Danh sách chủ đề tự import và nút tạo chủ đề mới. */
@Composable
fun TopicListScreen(container: AppContainer, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val reload = remember { mutableIntStateOf(0) }
    val topics = rememberOnResume(reload.intValue) { container.custom.overviews() }
    val scope = rememberCoroutineScope()
    var creating by rememberSaveable { mutableStateOf(false) }

    AppScreen(title = Area.CUSTOM.title, onBack = onBack, scene = Area.CUSTOM.scene) {
        AreaBanner(Area.CUSTOM)
        if (topics == null) return@AppScreen
        if (topics.isEmpty()) {
            // Chưa có gì: một khối giữa trang có minh họa, lời dẫn và nút tạo ngay bên dưới.
            AppCard(tree = 1) {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Bird(LocalScene.current.mascot, Modifier.size(72.dp), pose = Pose.TILT)
                    Text("Chưa có chủ đề nào", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Tạo một chủ đề (ví dụ N1), rồi import file Excel từ vựng hoặc quiz để học thêm.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                BigButton("Tạo chủ đề đầu tiên", { creating = true }, accent = Area.CUSTOM.accent)
            }
        } else {
            BigButton("Tạo chủ đề mới", { creating = true }, accent = Area.CUSTOM.accent)
        }
        topics.forEachIndexed { index, item -> TopicRow(item, index) { onOpen(item.topic.id) } }
    }

    if (creating) {
        NameDialog("Chủ đề mới", "", "Tạo", { creating = false }) { name, report ->
            scope.launch {
                try {
                    val topic = container.custom.createTopic(name)
                    creating = false
                    reload.intValue++
                    onOpen(topic.id)
                } catch (e: TopicException) {
                    report(e.message)
                }
            }
        }
    }
}

@Composable
private fun TopicRow(item: TopicOverview, index: Int, onClick: () -> Unit) {
    val chirp = LocalChirp.current
    val voice = LocalScene.current.mascot.voice
    val open = Modifier.clip(MaterialTheme.shapes.large).clickable {
        chirp(Cue.TAP, voice)
        onClick()
    }
    AppCard(open, tree = index) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(item.topic.name, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            Icon(AppIcons.ChevronRight, "Mở chủ đề ${item.topic.name}")
        }
        Text("${item.words.total} từ · ${item.questions.total} câu quiz")
        val due = item.words.due + item.questions.due
        val new = item.words.newToday + item.questions.newToday
        if (item.words.total + item.questions.total > 0) {
            Text("Cần ôn $due · mới hôm nay $new", style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Hộp nhập tên chủ đề. [onConfirm] nhận tên và một hàm để hiện câu báo lỗi ngay dưới ô nhập. */
@Composable
private fun NameDialog(
    title: String,
    initial: String,
    confirm: String,
    onDismiss: () -> Unit,
    onConfirm: (String, (String?) -> Unit) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initial) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                name,
                {
                    name = it
                    error = null
                },
                label = { Text("Tên chủ đề, ví dụ N1") },
                singleLine = true,
                isError = error != null,
                supportingText = error?.let { { Text(it) } },
            )
        },
        confirmButton = { TextButton({ onConfirm(name) { error = it } }) { Text(confirm) } },
        dismissButton = { TextButton(onDismiss) { Text("Hủy") } },
    )
}

/** Trang một chủ đề: học, import, lượng mỗi ngày, mục báo lỗi, đổi tên và xóa. */
@Composable
fun TopicScreen(
    container: AppContainer,
    topicId: String,
    onBack: () -> Unit,
    onVocab: (extra: Boolean) -> Unit,
    onQuiz: (extra: Boolean) -> Unit,
    onImport: (ImportKind) -> Unit,
) {
    val reload = remember { mutableIntStateOf(0) }
    val data = rememberOnResume(reload.intValue) {
        container.custom.overview(topicId)?.let { it to container.custom.reported(topicId) }
    }
    val starred = rememberOnResume(reload.intValue) { container.custom.starred(topicId) }
    val scope = rememberCoroutineScope()
    var renaming by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    val overview = data?.first

    AppScreen(title = overview?.topic?.name ?: "Chủ đề", onBack = onBack, scene = Area.CUSTOM.scene) {
        if (data == null || overview == null) return@AppScreen
        val words = overview.words
        val questions = overview.questions
        val empty = words.total == 0 && questions.total == 0

        if (empty) ImportCard(empty = true, onImport)
        if (words.total > 0) {
            StudyCard("Từ vựng", "từ", words, "Bắt đầu phiên từ vựng", BirdKind.ROBIN, onVocab)
        }
        if (questions.total > 0) {
            StudyCard("Quiz", "câu", questions, "Làm quiz", BirdKind.OWL, onQuiz)
        }
        if (!empty) ImportCard(empty = false, onImport)

        if (!empty) {
            SectionCard("Lượng học mỗi ngày", tree = 2) {
                fun save(newWords: Int, newQuestions: Int) {
                    scope.launch {
                        container.custom.setPerDay(topicId, newWords, newQuestions)
                        reload.intValue++
                    }
                }
                val topic = overview.topic
                if (words.total > 0) {
                    Stepper("Từ mới", topic.newWordsPerDay) { save(it, topic.newQuestionsPerDay) }
                }
                if (questions.total > 0) {
                    Stepper("Câu quiz mới", topic.newQuestionsPerDay) { save(topic.newWordsPerDay, it) }
                }
                Text(
                    "Học chủ đề riêng không tính vào chuỗi ngày và thói quen.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        if (!empty && starred != null) {
            StarredCard(
                starred,
                onUnstar = {
                    scope.launch {
                        container.progress.setStarred(it, false)
                        reload.intValue++
                    }
                },
                onKeep = {
                    scope.launch {
                        container.progress.keepStarred(it)
                        reload.intValue++
                    }
                },
            )
        }

        if (data.second.isNotEmpty()) {
            ReportedCard(data.second) {
                scope.launch {
                    container.study.removeReport(it)
                    reload.intValue++
                }
            }
        }

        SectionCard("Quản lý chủ đề", tree = 8) {
            OutlinedButton({ renaming = true }, Modifier.fillMaxWidth()) { Text("Đổi tên") }
            OutlinedButton({ deleting = true }, Modifier.fillMaxWidth()) {
                Text("Xóa chủ đề", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (renaming && overview != null) {
        NameDialog("Đổi tên chủ đề", overview.topic.name, "Lưu", { renaming = false }) { name, report ->
            scope.launch {
                try {
                    container.custom.rename(topicId, name)
                    renaming = false
                    reload.intValue++
                } catch (e: TopicException) {
                    report(e.message)
                }
            }
        }
    }

    if (deleting && overview != null) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            icon = { Bird(BirdKind.OWL, Modifier.size(56.dp), pose = Pose.TILT) },
            title = { Text("Xóa chủ đề ${overview.topic.name}?") },
            text = {
                Text(
                    "${overview.words.total} từ, ${overview.questions.total} câu quiz và toàn bộ tiến độ " +
                        "của chủ đề này sẽ bị xóa. Không hoàn tác được."
                )
            },
            confirmButton = {
                TextButton({
                    deleting = false
                    scope.launch {
                        container.custom.delete(topicId)
                        onBack()
                    }
                }) { Text("Xóa", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ deleting = false }) { Text("Giữ lại") } },
        )
    }
}

@Composable
private fun ImportCard(empty: Boolean, onImport: (ImportKind) -> Unit) {
    SectionCard("Import từ Excel", tree = 1) {
        if (empty) {
            Text("Chủ đề chưa có gì. Import từ vựng, quiz hoặc cả hai; chỉ cần một trong hai là học được.")
        }
        ImportKind.entries.forEach { kind ->
            OutlinedButton({ onImport(kind) }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text("Import ${kind.label}")
            }
        }
    }
}

@Composable
private fun StudyCard(
    title: String,
    unit: String,
    deck: DeckProgress,
    start: String,
    bird: BirdKind,
    onStudy: (extra: Boolean) -> Unit,
) {
    val accent = Area.CUSTOM.accent
    SectionCard("$title (${deck.total} $unit)", art = { Bird(bird, Modifier.size(44.dp)) }, tree = bird.ordinal) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("Cần ôn", "${deck.due}", Modifier.weight(1f))
            StatTile("Mới hôm nay", "${deck.newToday}", Modifier.weight(1f))
        }
        RoundedProgress((deck.total - deck.notStarted).toFloat() / deck.total, color = accent.strong)
        Text(
            "Đang học ${deck.learning} · nhớ chắc ${deck.mastered} · đã biết ${deck.known} · " +
                "chưa học ${deck.notStarted}",
            style = MaterialTheme.typography.bodyMedium,
        )
        if (deck.due > 0 || deck.newToday > 0) {
            BigButton(start, { onStudy(false) }, icon = AppIcons.Play, accent = accent)
        } else {
            DoneBanner("Hết việc cho hôm nay")
            OutlinedButton(
                { onStudy(true) },
                Modifier.fillMaxWidth().heightIn(min = 52.dp),
                enabled = deck.hasMore,
                shape = MaterialTheme.shapes.medium,
            ) { Text("Học thêm") }
        }
    }
}

@Composable
private fun ReportedCard(items: List<ReportedItem>, onRemove: (String) -> Unit) {
    SectionCard("Mục đã báo nghi sai", tree = 6) {
        items.forEach { item ->
            Text(item.title)
            if (item.note.isNotBlank()) {
                Text(
                    item.note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton({ onRemove(item.itemId) }) { Text("Bỏ báo") }
        }
        Text("Sửa trong file Excel rồi import lại để cập nhật.", style = MaterialTheme.typography.bodySmall)
    }
}
