package com.funnylanguage.app.ui.game

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.funnylanguage.app.domain.RainGrammar
import com.funnylanguage.app.domain.RainQuestion
import com.funnylanguage.app.ui.LocalExtraColors

/** Giải thích phủ lên khung trời và các phương án, chỉ hiện khi người chơi bấm xem. */
@Composable
internal fun Explanation(question: RainQuestion, chosen: Int?, modifier: Modifier) {
    key(question.itemId) {
        Surface(modifier, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(10.dp)) {
                ExplanationBlocks(question, chosen)
            }
        }
    }
}

/** Mỗi mục một khối: câu đầy đủ, đáp án, phân loại, giải thích, dịch nghĩa, từ vựng. [chosen] là ô đã chọn. */
@Composable
internal fun ExplanationBlocks(question: RainQuestion, chosen: Int?) {
    val explanation = question.explanation ?: return
    val colors = MaterialTheme.colorScheme
    val success = LocalExtraColors.current.success
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (explanation.note.isNotEmpty()) {
            Block("⚠️ Lưu ý", colors.errorContainer, colors.onErrorContainer) { Body(explanation.note) }
        }
        Block("📝 Câu đầy đủ", colors.primaryContainer, colors.onPrimaryContainer) {
            val parts = question.meaning.split(RainGrammar.BLANK, limit = 2)
            Text(
                buildAnnotatedString {
                    append(parts.first())
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, background = success.strong, color = success.onStrong)) {
                        append(question.word)
                    }
                    append(parts.getOrElse(1) { "" })
                },
                style = MaterialTheme.typography.titleMedium.copy(lineHeight = 1.6.em),
            )
        }
        Block("✅ Đáp án", colors.secondaryContainer, colors.onSecondaryContainer) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                question.options.forEachIndexed { i, option ->
                    val right = i == question.answer
                    val wrong = !right && i == chosen
                    val (fill, ink) = when {
                        right -> success.strong to success.onStrong
                        wrong -> colors.error to colors.onError
                        else -> Color.Transparent to colors.onSurface
                    }
                    val mark = when {
                        right -> "  ✓"
                        wrong -> "  ✗ bạn chọn"
                        else -> ""
                    }
                    Text(
                        "(${'A' + i}) $option$mark",
                        Modifier.fillMaxWidth().background(fill, PixelShape).padding(horizontal = 8.dp, vertical = 4.dp),
                        color = ink,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (right) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
        if (explanation.kind.isNotEmpty()) {
            Block("🏷️ Phân loại câu hỏi", colors.tertiaryContainer, colors.onTertiaryContainer) {
                Body("Câu hỏi ${explanation.kind.lowercase()}")
            }
        }
        if (explanation.reason.isNotEmpty()) {
            Block("💡 Giải thích", colors.secondaryContainer, colors.onSecondaryContainer) { Body(explanation.reason) }
        }
        if (explanation.translation.isNotEmpty()) {
            Block("🇻🇳 Dịch nghĩa", colors.primaryContainer, colors.onPrimaryContainer) { Body(explanation.translation) }
        }
        if (explanation.vocabulary.isNotEmpty()) {
            Block("📚 Từ vựng", colors.tertiaryContainer, colors.onTertiaryContainer) {
                explanation.vocabulary.forEachIndexed { i, entry ->
                    if (i > 0) HorizontalDivider(color = colors.outlineVariant)
                    Column(Modifier.padding(vertical = 4.dp)) {
                        Text(entry.term, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                        if (entry.meaning.isNotEmpty()) {
                            Text(entry.meaning, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

/** Một khối có thanh tiêu đề tô màu ở trên và nội dung ở dưới. */
@Composable
private fun Block(title: String, header: Color, onHeader: Color, content: @Composable () -> Unit) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = PixelShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)),
    ) {
        Column(Modifier.padding(2.dp)) {
            Row(Modifier.fillMaxWidth().background(header).padding(horizontal = 12.dp, vertical = 6.dp)) {
                Text(title, color = onHeader, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) { content() }
        }
    }
}

@Composable
private fun Body(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge)
}
