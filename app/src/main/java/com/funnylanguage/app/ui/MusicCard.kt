package com.funnylanguage.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.FunnyLanguageApp
import com.funnylanguage.app.data.settings.Music
import com.funnylanguage.app.data.settings.MusicRepository
import com.funnylanguage.app.data.settings.Track
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Mục "Nhạc nền" trong Cài đặt: chọn file trên máy, chọn bài để phát, bật tắt và chỉnh âm lượng. */
@Composable
fun MusicCard(repository: MusicRepository) {
    val music by repository.music.collectAsState(Music())
    val context = LocalContext.current
    val playback = (context.applicationContext as FunnyLanguageApp).musicPlayback
    val current by playback.currentTrack.collectAsState()
    val scope = rememberCoroutineScope()
    // Giá trị đang kéo; chỉ lưu khi thả tay.
    var dragged by remember { mutableStateOf<Float?>(null) }

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val tracks = withContext(Dispatchers.IO) { uris.mapNotNull { keep(context, it) } }
                repository.add(tracks)
            }
        }
    }

    SectionCard("Nhạc nền") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Phát nhạc nền", Modifier.weight(1f))
            Switch(
                music.enabled && music.tracks.isNotEmpty(),
                { enabled -> scope.launch { repository.setEnabled(enabled) } },
                Modifier.semantics { contentDescription = "Phát nhạc nền" },
                enabled = music.tracks.isNotEmpty(),
            )
        }
        val volume = dragged ?: music.volume.toFloat()
        Text("Âm lượng nhạc: ${volume.roundToInt()}%")
        Slider(
            value = volume,
            onValueChange = { dragged = it },
            onValueChangeFinished = {
                val chosen = dragged?.roundToInt() ?: return@Slider
                scope.launch {
                    repository.setVolume(chosen)
                    dragged = null
                }
            },
            valueRange = 0f..100f,
            modifier = Modifier.semantics { contentDescription = "Âm lượng nhạc nền" },
        )
        if (music.tracks.isEmpty()) EmptyNote("Chưa chọn bài nào.")
        music.tracks.forEach { track ->
            val playing = track.uri == current
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f)
                        .heightIn(min = 48.dp)
                        .selectable(selected = playing, onClick = { playback.play(track.uri) }),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (playing) "♪" else "▶",
                        Modifier.padding(end = 12.dp),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        track.name,
                        color = if (playing) MaterialTheme.colorScheme.primary else Color.Unspecified,
                        fontWeight = if (playing) FontWeight.Bold else null,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TextButton({
                    scope.launch {
                        repository.remove(track.uri)
                        release(context, Uri.parse(track.uri))
                    }
                }) { Text("Bỏ") }
            }
        }
        OutlinedButton({ pick.launch(arrayOf("audio/*")) }, Modifier.fillMaxWidth()) { Text("Chọn file nhạc") }
        Text(
            "Chạm vào tên bài để phát; hết bài sẽ chuyển sang bài tiếp theo trong danh sách. " +
                "Nhạc vẫn chạy khi đồng hồ đọc/nghe đang đếm, kể cả lúc tắt màn hình. Ngoài ra, rời app thì nhạc dừng. " +
                "Đang có app khác phát âm thanh thì nhạc không tự bật.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

/** Giữ quyền đọc file qua các lần mở app; trả null nếu không giữ được. */
private fun keep(context: Context, uri: Uri): Track? {
    try {
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    } catch (e: SecurityException) {
        return null
    }
    val name = context.contentResolver
        .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { if (it.moveToFirst()) it.getString(0) else null }
    return Track(uri.toString(), name ?: uri.lastPathSegment ?: "Bài nhạc")
}

private fun release(context: Context, uri: Uri) {
    try {
        context.contentResolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    } catch (e: SecurityException) {
        // Quyền đã mất từ trước thì không còn gì để trả.
    }
}
