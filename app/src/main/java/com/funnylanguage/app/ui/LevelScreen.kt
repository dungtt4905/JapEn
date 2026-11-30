package com.funnylanguage.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.JlptLevel

/** Cấp độ tiếng Nhật đang học, để các nhãn trong app ghi đúng cấp. */
val LocalJlptLevel = compositionLocalOf { JlptLevel.DEFAULT }

private val JlptLevel.summary: String
    get() = when (this) {
        JlptLevel.N2 -> "Trung cao cấp: từ vựng và ngữ pháp dùng trong công việc, báo chí hằng ngày."
        JlptLevel.N1 -> "Cao cấp: từ vựng và mẫu ngữ pháp khó, hợp khi đã nắm N2."
    }

/** Hỏi cấp độ ở lần mở app đầu tiên (người đang dùng được hỏi một lần sau khi cập nhật). */
@Composable
fun LevelScreen(onChoose: (JlptLevel) -> Unit) = SceneBackground(Scene.JAPAN) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            "Bạn đang học tiếng Nhật cấp nào?",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        JlptLevel.entries.forEach { level ->
            // Mỗi thẻ mang theme của cấp đó: N2 anh đào, N1 lá phong.
            CompositionLocalProvider(LocalJlptLevel provides level) {
                val scene = Area.JA.scene
                SeasonTheme(scene) {
                    CompositionLocalProvider(
                        LocalScene provides scene,
                        LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                    ) {
                        SectionCard("JLPT $level", tree = level.ordinal + 1) {
                            Text(level.summary, style = MaterialTheme.typography.bodyMedium)
                            BigButton("Học $level", { onChoose(level) }, accent = Area.JA.accent)
                        }
                    }
                }
            }
        }
        Text(
            "Đổi được bất cứ lúc nào trong Cài đặt. Tiến độ đã học vẫn được giữ.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}
