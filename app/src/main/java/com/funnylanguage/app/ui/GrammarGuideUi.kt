package com.funnylanguage.app.ui

import com.funnylanguage.app.domain.Word
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.content.GrammarGuide
import com.funnylanguage.app.data.content.GuideBlock
import com.funnylanguage.app.data.content.GuideLesson
import com.funnylanguage.app.data.content.PlaceKind
import com.funnylanguage.app.data.content.TimeKind
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.SpeechLanguage
import com.funnylanguage.app.platform.Speaker
import com.funnylanguage.app.ui.session.ExampleBlock
import kotlin.math.PI
import kotlin.math.sin

/** Sổ tay của khu (ngữ pháp TOEIC hoặc kính ngữ BJT), null khi đang đọc. */
@Composable
fun rememberGrammarGuide(container: AppContainer, area: Area = Area.EN): GrammarGuide? {
    val guide by produceState<GrammarGuide?>(null, area) { value = container.guide.guide(area) }
    return guide
}

/** Cách hiện chữ trong sổ tay: sổ tay tiếng Nhật có furigana và đọc bằng giọng Nhật. */
private data class GuideStyle(val ruby: Boolean, val speech: SpeechLanguage, val area: Area)

private val LocalGuideStyle = compositionLocalOf { GuideStyle(false, SpeechLanguage.EN, Area.EN) }

@Composable
private fun GuideText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
) {
    val guide = LocalGuideStyle.current
    if (color == Color.Unspecified) {
        RubyText(text, guide.ruby, modifier, style = style)
    } else {
        CompositionLocalProvider(LocalContentColor provides color) { RubyText(text, guide.ruby, modifier, style = style) }
    }
}

/** Từ vựng để hiện trong bài; chỉ sổ tay BJT gắn từ vào bài. */
@Composable
fun rememberLessonWords(container: AppContainer, area: Area): List<Word> {
    val words by produceState(emptyList<Word>(), area) { if (area == Area.BJT) value = container.study.words(area) }
    return words
}

/** Danh sách từ của bài: chính là các thẻ flashcard mở ra khi đọc xong bài. */
@Composable
private fun LessonWords(lesson: GuideLesson, words: List<Word>) {
    val byId = remember(words) { words.associateBy { it.id } }
    val own = lesson.words.mapNotNull(byId::get)
    if (own.isEmpty()) return
    Text("Từ vựng của bài (${own.size})", style = MaterialTheme.typography.titleMedium)
    Text(
        "Đọc xong bài, các từ này vào flashcard.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        own.forEach { word ->
            Column {
                GuideText(word.ruby, style = MaterialTheme.typography.titleSmall)
                Text(word.meaningVi, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Nút mở bài giải thích của một chủ điểm. */
@Composable
fun GuideLink(topic: String, lesson: GuideLesson, area: Area = Area.EN, onClick: () -> Unit) {
    val accent = area.accent
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = accent.soft,
        contentColor = accent.onSoft,
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(AppIcons.Book, null, Modifier.size(26.dp))
            Column(Modifier.weight(1f)) {
                Text(topic, style = MaterialTheme.typography.titleSmall)
                Text("Xem bài: ${lesson.title}", style = MaterialTheme.typography.bodyMedium)
            }
            Icon(AppIcons.ChevronRight, null)
        }
    }
}

/** Cửa sổ bài giải thích, có hàng chip để chuyển sang các bài khác cùng chủ điểm. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrammarGuideSheet(
    guide: GrammarGuide,
    startLesson: String,
    speaker: Speaker,
    area: Area = Area.EN,
    furigana: Boolean = true,
    /** Các bài đã đọc; chỉ dùng khi có [onRead]. */
    read: Set<String> = emptySet(),
    /** Có lịch đọc thì cuối bài có nút đánh dấu đã đọc (true) hoặc bỏ đánh dấu (false). */
    onRead: ((lessonId: String, read: Boolean) -> Unit)? = null,
    /** Mở quiz cuối bài; chỉ dùng khi có [onRead]. */
    onQuiz: ((lessonId: String) -> Unit)? = null,
    /** Từ vựng của bài (khu BJT), hiện sau nội dung bài. */
    words: List<Word> = emptyList(),
    onDismiss: () -> Unit,
) {
    var lessonId by rememberSaveable(startLesson) { mutableStateOf(startLesson) }
    val lesson = guide.lesson(lessonId) ?: return
    val group = guide.groupOf(lessonId)
    val siblings = group?.lessons.orEmpty().mapNotNull(guide::lesson)
    val index = siblings.indexOfFirst { it.id == lessonId }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        val scroll = rememberScrollState()
        val chips = rememberLazyListState()
        LaunchedEffect(lessonId) {
            scroll.scrollTo(0)
            if (index >= 0) chips.animateScrollToItem(index)
        }
        Column(Modifier.fillMaxWidth()) {
            if (group != null && siblings.size > 1) {
                Text(
                    "${group.title} · bài ${index + 1}/${siblings.size}",
                    Modifier.padding(horizontal = 20.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                LazyRow(
                    state = chips,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(siblings, key = { _, it -> it.id }) { _, item ->
                        FilterChip(
                            selected = item.id == lessonId,
                            onClick = { lessonId = item.id },
                            label = { Text(item.title) },
                        )
                    }
                }
            }
            // Chữ trong bài bôi đen sao chép được, không mở hộp chọn chữ của phiên học.
            CompositionLocalProvider(LocalTextPicker provides null) {
                SelectionContainer {
                    Column(
                        Modifier.fillMaxWidth().verticalScroll(scroll)
                            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        val style = GuideStyle(
                            ruby = area.ruby && furigana,
                            speech = area.speech,
                            area = area,
                        )
                        CompositionLocalProvider(LocalGuideStyle provides style) {
                            LessonContent(lesson, speaker)
                            LessonWords(lesson, words)
                        }
                        if (onRead != null) {
                            LessonActions(
                                done = lessonId in read,
                                quiz = if (onQuiz != null) guide.quizFor(lessonId).size else 0,
                                onRead = { onRead(lessonId, it) },
                                onQuiz = { onQuiz?.invoke(lessonId) },
                            )
                        }
                        if (siblings.size > 1) {
                            Row(Modifier.fillMaxWidth()) {
                                if (index > 0) {
                                    TextButton({ lessonId = siblings[index - 1].id }) {
                                        Icon(AppIcons.ChevronLeft, null)
                                        Text(siblings[index - 1].title)
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                if (index in 0 until siblings.lastIndex) {
                                    TextButton({ lessonId = siblings[index + 1].id }) {
                                        Text(siblings[index + 1].title)
                                        Icon(AppIcons.ChevronRight, null)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonContent(lesson: GuideLesson, speaker: Speaker) {
    val accent = LocalGuideStyle.current.area.accent
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(lesson.title, style = MaterialTheme.typography.headlineSmall)
        GuideText(
            lesson.english,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = accent.soft,
        contentColor = accent.onSoft,
    ) {
        GuideText(lesson.summary, Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge)
    }
    lesson.blocks.forEach { block -> GuideBlockView(block, speaker) }
}

@Composable
private fun GuideBlockView(block: GuideBlock, speaker: Speaker) {
    when (block) {
        is GuideBlock.Text -> BlockCard(block.title) {
            GuideText(block.body, style = MaterialTheme.typography.bodyLarge)
        }

        is GuideBlock.Bullets -> BlockCard(block.title) {
            block.items.forEach { Bullet(it) }
        }

        is GuideBlock.Formula -> BlockCard(block.title) {
            block.rows.forEach { row ->
                Surface(
                    Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        GuideText(row.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        GuideText(row.value, style = MaterialTheme.typography.titleSmall)
                        if (row.example.isNotBlank()) {
                            GuideText(
                                row.example,
                                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        is GuideBlock.Examples -> BlockCard(block.title) {
            block.items.forEach {
                val guide = LocalGuideStyle.current
                ExampleBlock(it.text, it.target, it.translation, guide.ruby, speaker, guide.speech)
            }
        }

        is GuideBlock.Tip -> Surface(
            Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("⚠ ${block.title}", style = MaterialTheme.typography.titleMedium)
                block.items.forEach { Bullet(it) }
            }
        }

        is GuideBlock.Timeline -> DiagramCard(block.caption) { TimelineDiagram(block) }
        is GuideBlock.Bars -> DiagramCard(block.caption) { BarsDiagram(block) }
        is GuideBlock.Transform -> DiagramCard(block.caption) { TransformDiagram(block) }
        is GuideBlock.Parts -> DiagramCard(block.caption) { PartsDiagram(block) }
        is GuideBlock.Places -> DiagramCard(block.caption) { PlacesDiagram(block) }
    }
}

@Composable
private fun BlockCard(title: String, content: @Composable () -> Unit) {
    AppCard {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        content()
    }
}

@Composable
private fun DiagramCard(caption: String, diagram: @Composable () -> Unit) {
    AppCard {
        diagram()
        Text(
            caption,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Bullet(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("•", style = MaterialTheme.typography.bodyLarge)
        GuideText(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
    }
}

// ---------- Hình minh họa ----------

/** Một nhãn chữ đã đo, đặt quanh hoành độ [center]. */
private class Placed(val text: TextLayoutResult, val center: Float) {
    var row = 0
    fun left(width: Float) = (center - text.size.width / 2f).coerceIn(0f, (width - text.size.width).coerceAtLeast(0f))
}

/** Xếp nhãn vào hàng: nhãn chồng lên nhãn trước thì xuống hàng dưới. Trả về chiều cao từng hàng. */
private fun stack(labels: List<Placed>, width: Float, gap: Float): List<Float> {
    val ends = mutableListOf<Float>()
    val heights = mutableListOf<Float>()
    labels.sortedBy { it.left(width) }.forEach { label ->
        val left = label.left(width)
        val row = ends.indexOfFirst { left >= it + gap }.let { if (it < 0) ends.size else it }
        if (row == ends.size) {
            ends += 0f
            heights += 0f
        }
        ends[row] = left + label.text.size.width
        heights[row] = maxOf(heights[row], label.text.size.height.toFloat())
        label.row = row
    }
    return heights
}

/** Trục thời gian quá khứ – bây giờ – tương lai, các việc vẽ phía trên, các mốc ghi phía dưới. */
@Composable
private fun TimelineDiagram(block: GuideBlock.Timeline) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val colors = MaterialTheme.colorScheme
    val laneColors = listOf(Area.EN.accent.strong, colors.tertiary)
    val cardColor = colors.surfaceContainerLow
    val eventStyle = MaterialTheme.typography.labelMedium.copy(color = colors.onSurface, textAlign = TextAlign.Center)
    val markStyle = MaterialTheme.typography.labelMedium.copy(color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
    val nowStyle = markStyle.copy(color = colors.onSurface, fontWeight = FontWeight.Bold)
    val endStyle = MaterialTheme.typography.labelSmall.copy(color = colors.onSurfaceVariant)
    val description = buildString {
        append("Trục thời gian. ")
        block.events.forEach { append(it.label).append(". ") }
        block.marks.forEach { append("Mốc: ").append(it.label).append(". ") }
    }

    BoxWithConstraints(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description }) {
        val width = constraints.maxWidth.toFloat()
        val px = { dp: Float -> with(density) { dp.dp.toPx() } }
        val pad = px(16f)
        val gap = px(8f)
        fun x(t: Float) = pad + (t.coerceIn(-1f, 1f) + 1f) / 2f * (width - 2 * pad)
        val maxLabel = Constraints(maxWidth = (width * 0.46f).toInt().coerceAtLeast(1))

        val lanes = (block.events.maxOfOrNull { it.lane } ?: 0) + 1
        // Nhãn từng hàng việc, xếp chồng nếu đè nhau.
        val laneLabels = (0 until lanes).map { lane ->
            block.events.filter { it.lane == lane && it.label.isNotBlank() }.map {
                Placed(measurer.measure(it.label, eventStyle, constraints = maxLabel), x((it.from + it.to) / 2f))
            }
        }
        val laneRows = laneLabels.map { stack(it, width, gap) }
        val shape = px(18f)
        val laneHeights = laneRows.map { rows -> rows.sum() + px(2f) * rows.size + shape + px(10f) }
        val top = px(4f)
        val axisY = top + laneHeights.sum()

        val below = buildList {
            add(Placed(measurer.measure("Bây giờ", nowStyle, constraints = maxLabel), x(0f)))
            block.marks.forEach { add(Placed(measurer.measure(it.label, markStyle, constraints = maxLabel), x(it.at))) }
        }
        val belowRows = stack(below, width, gap)
        val past = measurer.measure("◀ Quá khứ", endStyle)
        val future = measurer.measure("Tương lai ▶", endStyle)
        val belowTop = axisY + px(8f)
        val endsTop = belowTop + belowRows.sum() + px(2f) * belowRows.size + px(4f)
        val height = endsTop + past.size.height + px(2f)

        Canvas(Modifier.fillMaxWidth().height(with(density) { height.toDp() })) {
            val dash = PathEffect.dashPathEffect(floatArrayOf(px(4f), px(4f)))
            // Đường dọc chỉ vẽ từ ngay trên hình hàng dưới cùng để không cắt qua chữ.
            val lineTop = axisY - px(10f) - shape - px(4f)
            // Mốc: đường đứt từ trên xuống trục.
            block.marks.forEach {
                drawLine(colors.outline, Offset(x(it.at), lineTop), Offset(x(it.at), axisY), px(1.5f), pathEffect = dash)
            }
            // Bây giờ.
            drawLine(colors.onSurface, Offset(x(0f), lineTop), Offset(x(0f), axisY + px(6f)), px(2f))
            // Trục.
            drawLine(colors.onSurfaceVariant, Offset(pad / 2, axisY), Offset(size.width - pad / 2, axisY), px(2f))
            arrowHead(Offset(size.width - pad / 2, axisY), px(7f), colors.onSurfaceVariant)

            val centers = (0 until lanes).map { lane ->
                axisY - laneHeights.take(lane).sum() - px(10f) - shape / 2
            }
            // Vẽ hình trước, nhãn sau cùng trên nền thẻ để đường gạch của hàng trên không cắt qua chữ.
            for (lane in 0 until lanes) {
                val color = laneColors[lane % laneColors.size]
                block.events.filter { it.lane == lane }.forEach { event ->
                    drawEvent(event.kind, x(event.from), x(event.to), centers[lane], color, event.open, axisY, px)
                }
            }
            for (lane in 0 until lanes) {
                // Hàng 0 của nhãn sát hình nhất.
                val rows = laneRows[lane]
                laneLabels[lane].forEach { label ->
                    val above = rows.take(label.row + 1).sum() + px(2f) * (label.row + 1)
                    val topLeft = Offset(label.left(size.width), centers[lane] - shape / 2 - above)
                    drawRect(
                        cardColor,
                        topLeft - Offset(px(2f), 0f),
                        Size(label.text.size.width + px(4f), label.text.size.height.toFloat()),
                    )
                    drawText(label.text, topLeft = topLeft)
                }
            }

            below.forEach { label ->
                val y = belowTop + belowRows.take(label.row).sum() + px(2f) * label.row
                drawText(label.text, topLeft = Offset(label.left(size.width), y))
            }
            drawText(past, topLeft = Offset(0f, endsTop))
            drawText(future, topLeft = Offset(size.width - future.size.width, endsTop))
        }
    }
}

private fun DrawScope.arrowHead(tip: Offset, size: Float, color: Color) {
    val path = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(tip.x - size * 1.4f, tip.y - size)
        lineTo(tip.x - size * 1.4f, tip.y + size)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawEvent(
    kind: TimeKind,
    x1: Float,
    x2: Float,
    cy: Float,
    color: Color,
    open: Boolean,
    axisY: Float,
    px: (Float) -> Float,
) {
    val guide = PathEffect.dashPathEffect(floatArrayOf(px(2f), px(3f)))
    val faint = color.copy(alpha = 0.45f)
    // Đường mảnh nối hình xuống trục để dễ đọc vị trí.
    listOf(x1, x2).distinct().forEach {
        drawLine(faint, Offset(it, cy), Offset(it, axisY), px(1f), pathEffect = guide)
    }
    when (kind) {
        TimeKind.POINT -> {
            drawCircle(color, px(7f), Offset(x1, cy))
            drawCircle(Color.White.copy(alpha = 0.7f), px(2.5f), Offset(x1, cy))
        }

        TimeKind.SPAN -> {
            drawLine(color, Offset(x1, cy), Offset(x2, cy), px(10f), cap = StrokeCap.Round)
        }

        TimeKind.WAVE -> {
            val path = Path()
            val amplitude = px(5f)
            val wave = px(14f)
            var x = x1
            path.moveTo(x, cy)
            while (x < x2) {
                x = minOf(x + px(1.5f), x2)
                path.lineTo(x, cy + amplitude * sin(2 * PI * (x - x1) / wave).toFloat())
            }
            drawPath(path, color, style = Stroke(px(3f), cap = StrokeCap.Round))
        }

        TimeKind.REPEAT -> {
            val step = px(20f)
            val count = ((x2 - x1) / step).toInt().coerceAtLeast(1)
            for (i in 0..count) {
                val x = x1 + (x2 - x1) * i / count
                drawLine(color, Offset(x - px(5f), cy - px(5f)), Offset(x + px(5f), cy + px(5f)), px(2.5f), StrokeCap.Round)
                drawLine(color, Offset(x - px(5f), cy + px(5f)), Offset(x + px(5f), cy - px(5f)), px(2.5f), StrokeCap.Round)
            }
        }
    }
    if (open) arrowHead(Offset(x2 + px(10f), cy), px(6f), color)
}

/** Các thanh ngang so độ lớn; thanh nổi bật là đối tượng đang nói tới. */
@Composable
private fun BarsDiagram(block: GuideBlock.Bars) {
    val strong = Area.EN.accent.strong
    val muted = MaterialTheme.colorScheme.outline
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        block.items.forEach { bar ->
            val description = "${bar.label}: ${(bar.value * 100).toInt()}%${if (bar.note.isBlank()) "" else ", ${bar.note}"}"
            Row(
                Modifier.clearAndSetSemantics { contentDescription = description },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    bar.label,
                    Modifier.width(78.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (bar.highlight) FontWeight.Bold else null,
                )
                Box(
                    Modifier.weight(1f).height(18.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    Box(
                        Modifier.fillMaxWidth(bar.value.coerceIn(0.03f, 1f)).fillMaxHeight().clip(CircleShape)
                            .background(if (bar.highlight) strong else muted)
                    )
                }
                if (bar.note.isNotBlank()) {
                    Text(
                        bar.note,
                        Modifier.widthIn(max = 92.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Hai câu xếp trên dưới; các phần cùng số và cùng màu là một thành phần đã đổi chỗ. */
@Composable
private fun TransformDiagram(block: GuideBlock.Transform) {
    val extra = LocalExtraColors.current
    val colors = MaterialTheme.colorScheme
    val palette = listOf(
        extra.english.soft to extra.english.onSoft,
        extra.japanese.soft to extra.japanese.onSoft,
        colors.tertiaryContainer to colors.onTertiaryContainer,
        extra.success.soft to extra.success.onSoft,
    )
    val fromLink = remember(block) { block.links.withIndex().associate { (i, link) -> link[0] to i } }
    val toLink = remember(block) { block.links.withIndex().associate { (i, link) -> link[1] to i } }

    @Composable
    fun Sentence(label: String, tokens: List<String>, links: Map<Int, Int>, dropped: Boolean) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = colors.primary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            tokens.forEachIndexed { index, token ->
                val link = links[index]
                val (bg, fg) = if (link != null) palette[link % palette.size] else Color.Transparent to colors.onSurfaceVariant
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = bg,
                    contentColor = fg,
                    border = if (link == null) BorderStroke(1.dp, colors.outline) else null,
                ) {
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (link != null) {
                            Text("${link + 1}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            token,
                            style = MaterialTheme.typography.titleSmall,
                            textDecoration = if (link == null && dropped) TextDecoration.LineThrough else null,
                        )
                    }
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Sentence(block.fromLabel, block.from, fromLink, dropped = true)
        Text("↓", Modifier.fillMaxWidth(), textAlign = TextAlign.Center, style = MaterialTheme.typography.headlineSmall, color = colors.primary)
        Sentence(block.toLabel, block.to, toLink, dropped = false)
    }
}

/** Màu nền và màu chữ cho các loại phần trong câu, theo thứ tự xuất hiện. */
@Composable
private fun partPalette(): List<Pair<Color, Color>> {
    val extra = LocalExtraColors.current
    val colors = MaterialTheme.colorScheme
    return listOf(
        extra.english.soft to extra.english.onSoft,
        extra.japanese.soft to extra.japanese.onSoft,
        colors.tertiaryContainer to colors.onTertiaryContainer,
        extra.success.soft to extra.success.onSoft,
        colors.secondaryContainer to colors.onSecondaryContainer,
    )
}

/** Câu chia thành từng phần; phần cùng loại cùng màu, tên loại ghi dưới mỗi phần. */
@Composable
private fun PartsDiagram(block: GuideBlock.Parts) {
    val palette = partPalette()
    val tags = remember(block) { block.items.map { it.tag }.filter { it.isNotBlank() }.distinct() }
    val colors = MaterialTheme.colorScheme
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        block.items.forEach { part ->
            val index = tags.indexOf(part.tag)
            val (bg, fg) = if (index >= 0) palette[index % palette.size] else Color.Transparent to colors.onSurfaceVariant
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = bg,
                    contentColor = fg,
                    border = if (index < 0) BorderStroke(1.dp, colors.outlineVariant) else null,
                ) {
                    Text(part.text, Modifier.padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.titleSmall)
                }
                if (part.tag.isNotBlank()) {
                    Text(
                        part.tag,
                        Modifier.padding(top = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Các ô hình nhỏ: hộp là vật mốc, chấm tròn là người hoặc vật đang nói tới, mũi tên là chuyển động. */
@Composable
private fun PlacesDiagram(block: GuideBlock.Places) {
    val ball = Area.EN.accent.strong
    val box = MaterialTheme.colorScheme.onSurfaceVariant
    val soft = MaterialTheme.colorScheme.surfaceContainerHighest
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        block.items.forEach { item ->
            Column(
                Modifier.width(96.dp).clearAndSetSemantics { contentDescription = item.label },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Canvas(Modifier.size(96.dp, 72.dp)) { drawPlace(item.kind, ball, box, soft) }
                Text(item.label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
            }
        }
    }
}

private fun DrawScope.drawPlace(kind: PlaceKind, ball: Color, box: Color, soft: Color) {
    val w = size.width
    val h = size.height
    val u = w / 24f
    val stroke = Stroke(u * 0.5f, cap = StrokeCap.Round)
    val r = u * 2.2f
    // Hộp mốc ở giữa.
    fun drawBox(left: Float, top: Float, bw: Float, bh: Float, open: Boolean = false) {
        drawRect(soft, Offset(left, top), Size(bw, bh))
        if (open) {
            val path = Path().apply {
                moveTo(left, top); lineTo(left, top + bh); lineTo(left + bw, top + bh); lineTo(left + bw, top)
            }
            drawPath(path, box, style = stroke)
        } else {
            drawRect(box, Offset(left, top), Size(bw, bh), style = stroke)
        }
    }
    fun arrow(from: Offset, to: Offset) {
        drawLine(ball, from, to, u * 0.6f, StrokeCap.Round)
        val dx = to.x - from.x
        val dy = to.y - from.y
        val len = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
        val ux = dx / len
        val uy = dy / len
        val head = u * 1.6f
        val path = Path().apply {
            moveTo(to.x + ux * head * 0.3f, to.y + uy * head * 0.3f)
            lineTo(to.x - ux * head - uy * head * 0.7f, to.y - uy * head + ux * head * 0.7f)
            lineTo(to.x - ux * head + uy * head * 0.7f, to.y - uy * head - ux * head * 0.7f)
            close()
        }
        drawPath(path, ball)
    }
    val cx = w / 2
    val ground = h * 0.85f
    when (kind) {
        PlaceKind.IN -> {
            drawBox(cx - u * 6, h * 0.3f, u * 12, h * 0.55f, open = true)
            drawCircle(ball, r, Offset(cx, ground - r - u * 0.5f))
        }
        PlaceKind.ON -> {
            drawBox(cx - u * 6, h * 0.5f, u * 12, h * 0.35f)
            drawCircle(ball, r, Offset(cx, h * 0.5f - r - u * 0.3f))
        }
        PlaceKind.UNDER -> {
            drawLine(box, Offset(cx - u * 7, h * 0.35f), Offset(cx + u * 7, h * 0.35f), u * 0.9f, StrokeCap.Round)
            drawLine(box, Offset(cx - u * 6, h * 0.35f), Offset(cx - u * 6, ground), u * 0.6f)
            drawLine(box, Offset(cx + u * 6, h * 0.35f), Offset(cx + u * 6, ground), u * 0.6f)
            drawCircle(ball, r, Offset(cx, ground - r))
        }
        PlaceKind.ABOVE -> {
            drawBox(cx - u * 6, h * 0.6f, u * 12, h * 0.25f)
            drawCircle(ball, r, Offset(cx, h * 0.18f + r))
        }
        PlaceKind.NEXT_TO -> {
            drawBox(cx - u * 8, h * 0.45f, u * 9, h * 0.4f)
            drawCircle(ball, r, Offset(cx + u * 4.5f, ground - r))
        }
        PlaceKind.BETWEEN -> {
            drawBox(u * 1.5f, h * 0.45f, u * 7, h * 0.4f)
            drawBox(w - u * 8.5f, h * 0.45f, u * 7, h * 0.4f)
            drawCircle(ball, r, Offset(cx, ground - r))
        }
        PlaceKind.AT -> {
            drawLine(box, Offset(u, ground), Offset(w - u, ground), u * 0.5f)
            drawLine(box, Offset(cx, ground), Offset(cx, h * 0.2f), u * 0.5f)
            drawRect(box, Offset(cx, h * 0.2f), Size(u * 5, u * 3.2f))
            drawCircle(ball, r, Offset(cx - u * 3.5f, ground - r))
        }
        PlaceKind.THROUGH -> {
            drawBox(cx - u * 6, h * 0.25f, u * 12, h * 0.5f)
            arrow(Offset(u, h * 0.5f), Offset(w - u * 1.5f, h * 0.5f))
        }
        PlaceKind.ACROSS -> {
            drawRect(soft, Offset(cx - u * 4, 0f), Size(u * 8, h))
            drawLine(box, Offset(cx - u * 4, 0f), Offset(cx - u * 4, h), u * 0.4f)
            drawLine(box, Offset(cx + u * 4, 0f), Offset(cx + u * 4, h), u * 0.4f)
            drawCircle(ball, r, Offset(u * 3, h * 0.5f))
            arrow(Offset(u * 6, h * 0.5f), Offset(w - u * 2, h * 0.5f))
        }
        PlaceKind.ALONG -> {
            drawLine(box, Offset(u, h * 0.7f), Offset(w - u, h * 0.7f), u * 0.6f)
            drawLine(box, Offset(u, h * 0.35f), Offset(w - u, h * 0.35f), u * 0.6f)
            arrow(Offset(u * 3, h * 0.52f), Offset(w - u * 2.5f, h * 0.52f))
        }
        PlaceKind.INTO -> {
            drawBox(cx, h * 0.25f, u * 10, h * 0.55f)
            arrow(Offset(u, h * 0.52f), Offset(cx + u * 6, h * 0.52f))
        }
        PlaceKind.OUT_OF -> {
            drawBox(u, h * 0.25f, u * 10, h * 0.55f)
            arrow(Offset(u * 5, h * 0.52f), Offset(w - u * 1.5f, h * 0.52f))
        }
        PlaceKind.TOWARD -> {
            drawBox(w - u * 8, h * 0.3f, u * 7, h * 0.5f)
            drawCircle(ball, r, Offset(u * 3, h * 0.55f))
            arrow(Offset(u * 6, h * 0.55f), Offset(w - u * 11, h * 0.55f))
        }
    }
}

/**
 * Nút cuối bài. Bài có quiz: đọc xong thì đánh dấu và làm quiz luôn; đã đọc thì làm lại quiz.
 * Bài không có quiz: nút đánh dấu đã đọc, bấm lại để bỏ.
 */
@Composable
private fun LessonActions(done: Boolean, quiz: Int, onRead: (Boolean) -> Unit, onQuiz: () -> Unit) {
    val modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
    val shape = MaterialTheme.shapes.medium
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        when {
            !done && quiz > 0 -> {
                androidx.compose.material3.Button({ onRead(true); onQuiz() }, modifier, shape = shape) {
                    Text("Đọc xong · làm quiz $quiz câu")
                }
                TextButton({ onRead(true) }, Modifier.fillMaxWidth()) { Text("Chỉ đánh dấu đã đọc") }
            }
            !done -> androidx.compose.material3.Button({ onRead(true) }, modifier, shape = shape) {
                Text("Đã đọc xong bài này")
            }
            quiz > 0 -> {
                androidx.compose.material3.OutlinedButton(onQuiz, modifier, shape = shape) {
                    Icon(AppIcons.Check, null, Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Đã đọc · làm lại quiz")
                }
                TextButton({ onRead(false) }, Modifier.fillMaxWidth()) { Text("Bỏ đánh dấu đã đọc") }
            }
            else -> androidx.compose.material3.OutlinedButton({ onRead(false) }, modifier, shape = shape) {
                Icon(AppIcons.Check, null, Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("Đã đọc · bấm để bỏ đánh dấu")
            }
        }
    }
}

/** Một dòng bài trong sổ tay; có [done] thì đầu dòng có dấu tròn đã đọc / chưa đọc. */
@Composable
fun GuideLessonRow(lesson: GuideLesson, done: Boolean? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (done != null) CheckDot(done)
        Column(Modifier.weight(1f)) {
            Text(lesson.title, style = MaterialTheme.typography.titleSmall)
            Text(
                lesson.english,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(AppIcons.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

