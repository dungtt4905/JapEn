package com.funnylanguage.app.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.funnylanguage.app.domain.Furigana

/** Mở hộp sao chép cho một đoạn chữ; null ở màn hình không hỗ trợ nhấn giữ. */
val LocalTextPicker = staticCompositionLocalOf<((String) -> Unit)?> { null }

/** Thẻ lật được: chữ Hán tự bắt nhấn giữ nên cũng phải chuyển cú chạm cho thẻ. */
val LocalCardTap = compositionLocalOf<(() -> Unit)?> { null }

/**
 * Ngôn ngữ để chọn phông cho chữ Hán: tiếng Nhật mặc định, cảnh của khu tiếng Trung đặt zh-CN để chữ giản thể
 * hiện đúng nét (cùng mã Unicode nhưng nét viết khác, ví dụ 骨, 直, 角).
 */
val LocalHanLocale = staticCompositionLocalOf { "ja-JP" }

/** Chữ có kana luôn là tiếng Nhật; chữ Hán thuần theo khu đang mở. */
fun hanLocale(text: String, han: String): LocaleList =
    LocaleList(if (text.any { it in '\u3040'..'\u30ff' }) "ja-JP" else han)

/** Dấu câu, kana và kanji bắt đầu từ đây. */
private const val JAPANESE_START = 0x3000

/**
 * Chữ Nhật kèm furigana. Mỗi cụm là một khối không ngắt, các khối tự xuống dòng trong [FlowRow].
 * Tắt [showReading] thì chỉ còn chữ gốc. [highlight] là đoạn (cùng cú pháp furigana) cần làm nổi.
 */
@Composable
fun RubyText(
    text: String,
    showReading: Boolean,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    highlight: String? = null,
    centered: Boolean = false,
) {
    if ('\n' in text) {
        Column(modifier) {
            text.split('\n').forEach {
                RubyText(it, showReading, style = style, highlight = highlight, centered = centered)
            }
        }
        return
    }
    val plain = remember(text) { Furigana.plain(text) }
    val units = remember(text) { Furigana.units(Furigana.parse(text)) }
    val marked = remember(text, highlight) {
        val target = highlight?.let(Furigana::plain)
        val start = if (target.isNullOrEmpty()) -1 else plain.indexOf(target)
        if (start < 0) IntRange.EMPTY else start until start + target!!.length
    }
    val japanese = style.merge(
        TextStyle(
            localeList = hanLocale(plain, LocalHanLocale.current),
            lineHeight = 1.3.em,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        )
    )
    val readingStyle = japanese.copy(
        fontSize = japanese.fontSize * 0.5f,
        letterSpacing = 0.em,
        color = if (japanese.color == Color.Unspecified) MaterialTheme.colorScheme.onSurfaceVariant else japanese.color,
    )
    val accent = SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)

    if (plain.none { it.code >= JAPANESE_START }) {
        Text(
            buildAnnotatedString {
                append(plain)
                if (!marked.isEmpty()) addStyle(accent, marked.first, marked.last + 1)
            },
            modifier = modifier,
            style = style,
            textAlign = if (centered) TextAlign.Center else null,
        )
        return
    }

    // Chữ ghép từ nhiều khối nhỏ nên bôi đen sẽ lẫn furigana; thay vào đó nhấn giữ để mở cả câu mà chép.
    val pick = LocalTextPicker.current
    val tap by rememberUpdatedState(LocalCardTap.current)
    val picking = if (pick == null) Modifier else Modifier.pointerInput(plain) {
        detectTapGestures(onTap = { tap?.invoke() }, onLongPress = { pick(plain) })
    }

    DisableSelection {
        FlowRow(
            modifier = modifier.then(picking).clearAndSetSemantics {
                contentDescription = plain
                if (pick != null) {
                    onLongClick("Sao chép") {
                        pick(plain)
                        true
                    }
                }
            },
            horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            itemVerticalAlignment = Alignment.Bottom,
        ) {
            var offset = 0
            for (unit in units) {
                Row(verticalAlignment = Alignment.Bottom) {
                    for (segment in unit) {
                        val start = offset
                        offset += segment.base.length
                        val base = buildAnnotatedString {
                            segment.base.forEachIndexed { i, char ->
                                if (start + i in marked) withStyle(accent) { append(char) } else append(char)
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (showReading && segment.reading != null) {
                                Text(segment.reading, style = readingStyle, softWrap = false)
                            }
                            Text(base, style = japanese)
                        }
                    }
                }
            }
        }
    }
}
