package com.funnylanguage.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.imports.RowError
import com.funnylanguage.app.data.imports.SheetException
import com.funnylanguage.app.data.imports.SheetImport
import com.funnylanguage.app.data.imports.SheetResult
import com.funnylanguage.app.data.imports.SheetRow
import com.funnylanguage.app.data.imports.XlsxReader
import com.funnylanguage.app.data.imports.XlsxWriter
import com.funnylanguage.app.data.study.ImportCount
import com.funnylanguage.app.data.study.TopicException
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.QUIZ_SCHEMA
import com.funnylanguage.app.domain.SheetColumn
import com.funnylanguage.app.domain.SheetSchema
import com.funnylanguage.app.domain.VocabFormat
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
private const val SHOWN_ERRORS = 30

/** File đã đọc xong, chờ người dùng bấm Nhập. */
private class Preview(
    val count: ImportCount,
    val errors: List<RowError>,
    val ignoredColumns: List<String>,
    val apply: suspend () -> ImportCount,
)

/** Chọn loại file (từ vựng), xem các cột, tải file mẫu, chọn file, xem trước rồi nhập. */
@Composable
fun ImportScreen(container: AppContainer, topicId: String, kind: ImportKind, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var format by rememberSaveable { mutableStateOf<VocabFormat?>(null) }
    var preview by remember { mutableStateOf<Preview?>(null) }
    var done by remember { mutableStateOf<ImportCount?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    // Nhớ loại đã chọn lần trước của chủ đề.
    LaunchedEffect(topicId) {
        val remembered = container.custom.topic(topicId)?.vocabFormat
        if (format == null) format = remembered
    }

    val schema = if (kind == ImportKind.QUIZ) QUIZ_SCHEMA else format?.schema

    fun work(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            message = null
            error = null
            try {
                block()
            } catch (e: SheetException) {
                error = e.message
            } catch (e: TopicException) {
                error = e.message
            } catch (e: IOException) {
                error = "Không đọc hoặc ghi được file: ${e.message}"
            } catch (e: SecurityException) {
                error = "Không có quyền truy cập file này."
            } finally {
                busy = false
            }
        }
    }

    val saveTemplate = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(XLSX_MIME)) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        // Đọc loại file lúc nhận kết quả: màn hình có thể vừa được dựng lại khi quay về.
        val chosen = format
        work {
            val rows = if (kind == ImportKind.QUIZ) {
                SheetImport.quizTemplate()
            } else {
                SheetImport.vocabTemplate(chosen ?: VocabFormat.OTHER)
            }
            withContext(Dispatchers.IO) {
                val stream = context.contentResolver.openOutputStream(uri, "wt")
                    ?: throw IOException("không mở được file")
                XlsxWriter.write(stream, rows)
            }
            message = "Đã lưu file mẫu. Xóa các dòng ví dụ, điền dữ liệu của bạn rồi chọn file để nhập."
        }
    }

    suspend fun readRows(uri: Uri): List<SheetRow> = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openInputStream(uri) ?: throw IOException("không mở được file")
        stream.use(XlsxReader::read)
    }

    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val chosen = format
        preview = null
        done = null
        work {
            val rows = readRows(uri)
            preview = if (kind == ImportKind.QUIZ) {
                val result = withContext(Dispatchers.Default) { SheetImport.quiz(rows) }
                result.preview(container.custom.previewQuiz(topicId, result.items)) {
                    container.custom.importQuiz(topicId, result.items)
                }
            } else {
                val type = chosen ?: throw SheetException("Hãy chọn loại file trước.")
                val result = withContext(Dispatchers.Default) { SheetImport.vocab(rows, type) }
                result.preview(container.custom.previewVocab(topicId, result.items)) {
                    container.custom.importVocab(topicId, type, result.items)
                }
            }
        }
    }

    AppScreen(title = "Import ${kind.label}", onBack = onBack, scene = Area.CUSTOM.scene) {
        if (kind == ImportKind.VOCAB) {
            SectionCard("1. Chọn loại file", tree = 1) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VocabFormat.entries.forEach { option ->
                        FilterChip(
                            selected = format == option,
                            onClick = {
                                format = option
                                preview = null
                                done = null
                                message = null
                                error = null
                            },
                            label = { Text(option.label) },
                        )
                    }
                }
            }
        }

        if (schema == null) return@AppScreen
        val step = if (kind == ImportKind.VOCAB) 2 else 1

        ColumnsCard("$step. Chuẩn bị file", schema, kind) {
            saveTemplate.launch(
                if (kind == ImportKind.QUIZ) "mau-quiz.xlsx" else "mau-tu-vung-${format?.name?.lowercase()}.xlsx"
            )
        }

        SectionCard("${step + 1}. Chọn file và nhập", tree = 3) {
            BigButton(
                if (busy) "Đang xử lý..." else "Chọn file Excel",
                // Một số trình quản lý file không nhận đúng loại .xlsx nên cho chọn mọi file.
                { pickFile.launch(arrayOf("*/*")) },
                enabled = !busy,
                accent = Area.CUSTOM.accent,
            )
            message?.let { Reveal(it) { Text(it, style = MaterialTheme.typography.bodyLarge) } }
            error?.let {
                Reveal(it) {
                    Text(it, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }

        preview?.let { found ->
            Reveal(found) {
                PreviewCard(found, busy) {
                    work {
                        done = found.apply()
                        preview = null
                    }
                }
            }
        }

        done?.let {
            Reveal(it) {
                AppCard(tree = 4) {
                    DoneBanner("Đã nhập: ${it.added} mục mới, ${it.updated} mục cập nhật")
                    OutlinedButton(onBack, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Về chủ đề để học") }
                }
            }
        }
    }
}

/** Cuộn màn hình tới [content] khi nó vừa hiện ra hoặc khi [key] đổi, để kết quả không bị khuất bên dưới. */
@Composable
private fun Reveal(key: Any, content: @Composable () -> Unit) {
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(key) {
        // Đợi một khung hình để nội dung có kích thước rồi mới cuộn.
        withFrameNanos {}
        requester.bringIntoView()
    }
    Box(Modifier.bringIntoViewRequester(requester)) { content() }
}

private fun <T> SheetResult<T>.preview(count: ImportCount, apply: suspend () -> ImportCount) =
    Preview(count, errors, ignoredColumns, apply)

@Composable
private fun ColumnsCard(title: String, schema: SheetSchema, kind: ImportKind, onTemplate: () -> Unit) {
    SectionCard(title, tree = 2) {
        Text("File .xlsx, chỉ đọc sheet đầu tiên. Dòng 1 là tên cột, thứ tự cột tùy ý.")
        Text("Bắt buộc", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        schema.required.forEach { ColumnLine(it) }
        HorizontalDivider()
        Text(
            "Tùy chọn (để trống hoặc xóa cột đều được)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        schema.optional.forEach { ColumnLine(it) }
        HorizontalDivider()
        val tips = if (kind == ImportKind.QUIZ) {
            listOf(
                "Mỗi câu cần đúng 4 đáp án khác nhau.",
                "Furigana ghi dạng 漢字{かんじ}.",
            )
        } else {
            listOf(
                "Trắc nghiệm tự sinh cần ít nhất 4 từ cùng từ loại, nghĩa khác nhau. Chưa đủ thì ôn bằng flashcard.",
                "Furigana trong ví dụ ghi dạng 漢字{かんじ}.",
                "Import lại: từ trùng (Từ + Cách đọc) được cập nhật và giữ tiến độ.",
            )
        }
        tips.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
        OutlinedButton(onTemplate, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Tải file mẫu") }
    }
}

@Composable
private fun ColumnLine(column: SheetColumn) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(column.header, fontWeight = FontWeight.Bold)
        Text(
            column.hint,
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PreviewCard(preview: Preview, busy: Boolean, onImport: () -> Unit) {
    val total = preview.count.added + preview.count.updated
    SectionCard("Xem trước", tree = 4) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Thêm mới", "${preview.count.added}", Modifier.weight(1f))
            StatTile("Cập nhật", "${preview.count.updated}", Modifier.weight(1f))
            StatTile("Dòng lỗi", "${preview.errors.size}", Modifier.weight(1f))
        }
        if (preview.ignoredColumns.isNotEmpty()) {
            Text(
                "Cột bị bỏ qua: ${preview.ignoredColumns.joinToString(", ")}. " +
                    "Nếu đây là cột bạn cần, hãy kiểm tra lại tên cột hoặc loại file đã chọn.",
                color = MaterialTheme.colorScheme.error,
            )
        }
        preview.errors.take(SHOWN_ERRORS).forEach {
            Text("Dòng ${it.row}: ${it.message}", style = MaterialTheme.typography.bodyMedium)
        }
        if (preview.errors.size > SHOWN_ERRORS) {
            Text("... và ${preview.errors.size - SHOWN_ERRORS} dòng lỗi khác.")
        }
        if (total == 0) {
            Text("Không có dòng nào nhập được.")
        } else {
            BigButton(
                if (preview.errors.isEmpty()) "Nhập $total mục" else "Nhập $total mục, bỏ dòng lỗi",
                onImport,
                enabled = !busy,
                accent = Area.CUSTOM.accent,
            )
        }
    }
}
