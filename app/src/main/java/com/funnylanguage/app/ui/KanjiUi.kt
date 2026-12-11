package com.funnylanguage.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.funnylanguage.app.data.study.KanjiOverview
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.Kanji
import com.funnylanguage.app.domain.SpeechLanguage
import com.funnylanguage.app.domain.Word
import com.funnylanguage.app.platform.Speaker
import com.funnylanguage.app.ui.session.SpeakButton
import java.time.format.DateTimeFormatter

/** Chữ Hán vẽ theo nét tiếng Nhật; chữ Việt trong cùng đoạn vẫn dùng phông thường. */
fun japaneseStyle(style: TextStyle): TextStyle = style.copy(localeList = LocaleList("ja-JP"))

private const val EXAMPLE_WORDS = 6

/** Các từ trong app có chữ [kanji], từ cùng cấp độ đứng trước. */
fun wordsWith(kanji: Kanji, words: List<Word>): List<Word> =
    words.filter { kanji.char in it.headword }
        .sortedBy { if (it.level == kanji.level) 0 else 1 }
        .take(EXAMPLE_WORDS)

/** Mặt sau của thẻ chữ: âm Hán Việt, nghĩa, âm On, mẹo ghi nhớ nguyên văn và vài từ có chữ này. */
@Composable
fun KanjiDetail(kanji: Kanji, words: List<Word>, speaker: Speaker) {
    val accent = Area.JA.accent
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = accent.soft,
            contentColor = accent.onSoft,
        ) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    kanji.char,
                    style = japaneseStyle(MaterialTheme.typography.displayLarge).copy(fontSize = 72.sp, lineHeight = 84.sp),
                )
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(kanji.hanViet, style = MaterialTheme.typography.headlineSmall)
                    Text(kanji.meaning, style = MaterialTheme.typography.titleMedium)
                    if (kanji.on.isEmpty()) {
                        Text("Âm On: không có", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Âm On: ${kanji.on}", style = japaneseStyle(MaterialTheme.typography.bodyLarge))
                            SpeakButton(kanji.on, SpeechLanguage.JA, speaker)
                        }
                    }
                }
            }
        }
        // Mẹo ghi nhớ là phần quan trọng nhất của thẻ nên có khung riêng và chữ lớn.
        Surface(
            Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary),
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Mẹo ghi nhớ", style = MaterialTheme.typography.labelLarge)
                kanji.mnemonics.forEach { Text(it, style = japaneseStyle(MaterialTheme.typography.titleLarge)) }
            }
        }
        if (words.isNotEmpty()) {
            AppCard(tree = 2) {
                Text("Từ có chữ này", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                words.forEach { word ->
                    Column {
                        val reading = word.kana?.takeIf { it != word.headword }?.let { "（$it）" }.orEmpty()
                        Text(word.headword + reading, style = japaneseStyle(MaterialTheme.typography.titleMedium))
                        Text(
                            word.meaningVi,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private val finishFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/** Thẻ Chiết tự trên trang khu tiếng Nhật. */
@Composable
fun KanjiCard(overview: KanjiOverview, onStudy: (extra: Boolean) -> Unit, onTable: () -> Unit) {
    if (overview.total == 0) return
    SectionCard(
        "Chiết tự ${overview.level.name}",
        tree = 4,
        subtitle = "Đã học ${overview.started}/${overview.total} chữ",
        art = { Text("字", style = japaneseStyle(MaterialTheme.typography.headlineMedium), color = Area.JA.accent.strong) },
    ) {
        RoundedProgress(overview.started.toFloat() / overview.total, color = Area.JA.accent.strong)
        val nothing = overview.newToday == 0 && overview.dueNow == 0
        if (overview.doneToday) {
            DoneBanner("Đã học xong chiết tự hôm nay")
            OutlinedButton(
                { onStudy(true) },
                Modifier.fillMaxWidth().heightIn(min = 52.dp),
                enabled = overview.started < overview.total,
                shape = MaterialTheme.shapes.medium,
            ) { Text("Học thêm") }
        } else if (nothing) {
            Text("Không còn chữ mới hay chữ đến hạn cho hôm nay.", style = MaterialTheme.typography.bodyMedium)
        } else {
            Text(
                "${overview.newToday} chữ mới · ${minOf(overview.dueNow, overview.quota.reviewLimit)} chữ ôn",
                style = MaterialTheme.typography.bodyLarge,
            )
            BigButton("Học chiết tự", { onStudy(false) }, icon = AppIcons.Play, accent = Area.JA.accent)
        }
        val finish = overview.finishDate
        Text(
            when {
                overview.started >= overview.total -> "Đã học hết số chữ của cấp này."
                finish == null -> "Với 0 chữ mới mỗi ngày thì không học hết được."
                else -> "${overview.quota.newWords} chữ mới mỗi ngày · dự kiến học hết vào ${finish.format(finishFormat)}."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
            onTable,
            Modifier.fillMaxWidth().heightIn(min = 52.dp),
            shape = MaterialTheme.shapes.medium,
        ) { Text("Bảng chữ") }
    }
}
