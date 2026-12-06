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
import com.funnylanguage.app.domain.HskLevel
import com.funnylanguage.app.domain.JlptLevel

/** Cấp độ tiếng Nhật đang học, để các nhãn trong app ghi đúng cấp. */
val LocalJlptLevel = compositionLocalOf { JlptLevel.DEFAULT }

private val JlptLevel.summary: String
    get() = when (this) {
        JlptLevel.N2 -> "Trung cao cấp: từ vựng và ngữ pháp dùng trong công việc, báo chí hằng ngày."
        JlptLevel.N1 -> "Cao cấp: từ vựng và mẫu ngữ pháp khó, hợp khi đã nắm N2."
        JlptLevel.Z3, JlptLevel.Z4, JlptLevel.Z5, JlptLevel.Z6 -> ""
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
        JlptLevel.japanese.forEach { level ->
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

private val HskLevel.summary: String
    get() = when (this) {
        HskLevel.HSK1 -> "Mới bắt đầu: phát âm, chữ Hán căn bản, khoảng 500 từ và câu đơn giản."
        HskLevel.HSK2 -> "Sơ cấp: hội thoại hằng ngày, thêm khoảng 700 từ và các mẫu câu phức tạp hơn. Hợp khi đã nắm HSK 1."
        HskLevel.HSK3 -> "Sơ trung cấp: bài đọc và hội thoại dài hơn, thêm khoảng 1000 từ. Hợp khi đã nắm HSK 2."
        HskLevel.HSK4 -> "Trung cấp: văn viết và hội thoại phức tạp, thêm khoảng 450 từ và 11 bài ngữ pháp liên từ, giới từ, bổ ngữ. Hợp khi đã nắm HSK 3."
        HskLevel.HSK5 -> "Trung cao cấp: bài đọc văn viết, thêm khoảng 950 từ và 10 bài ngữ pháp nâng cao (phó từ thái độ, liên từ, giới từ, văn viết). Hợp khi đã nắm HSK 4."
        HskLevel.HSK6 -> "Cao cấp: bài đọc trang trọng và văn viết, thêm khoảng 1.350 từ và 9 bài ngữ pháp nâng cao (khẩu ngữ nhấn mạnh, liên từ, giới từ văn viết). Hợp khi đã nắm HSK 5."
    }

/** Hỏi cấp HSK ở lần đầu mở khu tiếng Trung (cũng hỏi người đang dùng một lần sau khi cập nhật). */
@Composable
fun HskLevelScreen(onChoose: (HskLevel) -> Unit) = SceneBackground(Area.ZH.scene) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            "Bạn đang học tiếng Trung cấp nào?",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        HskLevel.entries.forEach { level ->
            SectionCard(level.label, tree = level.ordinal + 1) {
                Text(level.summary, style = MaterialTheme.typography.bodyMedium)
                BigButton("Học ${level.label}", { onChoose(level) }, accent = Area.ZH.accent)
            }
        }
        Text(
            "Đổi được bất cứ lúc nào trong Cài đặt. Tiến độ đã học vẫn được giữ.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}
