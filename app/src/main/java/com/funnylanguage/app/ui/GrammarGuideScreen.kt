package com.funnylanguage.app.ui

import com.funnylanguage.app.data.settings.Settings
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.domain.Area

/** Sổ tay ngữ pháp tiếng Anh: mọi bài theo chủ điểm, bấm vào để đọc. */
@Composable
fun GrammarGuideScreen(container: AppContainer, area: Area = Area.EN, onBack: () -> Unit) {
    val guide = rememberGrammarGuide(container, area)
    val furigana by container.settings.settings.collectAsState(Settings())
    var open by rememberSaveable { mutableStateOf<String?>(null) }

    AppScreen(title = area.guideTitle, onBack = onBack, scene = area.scene) {
        if (guide == null) {
            LoadingBird(Modifier)
            return@AppScreen
        }
        Text(
            if (area == Area.BJT) {
                "Kính ngữ và phép tắc nơi công sở cho kỳ thi BJT. Khi làm câu luyện, bấm vào tên chủ điểm " +
                    "trong phần giải thích để mở đúng bài của câu đó."
            } else if (area == Area.LOGI) {
                "Đi theo hành trình một chiếc điện thoại làm ở Trung Quốc, bán ở Việt Nam. Khi làm câu luyện, " +
                    "bấm vào tên chủ điểm trong phần giải thích để mở đúng bài của câu đó."
            } else {
                "Mỗi chủ điểm lớn được tách thành từng bài nhỏ. Khi làm câu ngữ pháp, bấm vào tên chủ điểm " +
                    "trong phần giải thích để mở đúng bài của câu đó."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        guide.groups.forEachIndexed { index, group ->
            val lessons = group.lessons.mapNotNull(guide::lesson)
            SectionCard("${group.title} (${lessons.size} bài)", tree = index % 8 + 1) {
                lessons.forEachIndexed { i, lesson ->
                    if (i > 0) HorizontalDivider(thickness = 0.5.dp)
                    GuideLessonRow(lesson) { open = lesson.id }
                }
            }
        }
        Text(
            "Các chủ điểm khác sẽ được bổ sung dần.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    val lesson = open
    if (lesson != null && guide != null) {
        GrammarGuideSheet(guide, lesson, container.speaker, area, furigana.showFurigana) { open = null }
    }
}
