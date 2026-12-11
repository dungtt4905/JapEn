package com.funnylanguage.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.db.GrammarPatternEntity
import com.funnylanguage.app.data.settings.AreaSettings
import com.funnylanguage.app.data.settings.Settings
import com.funnylanguage.app.data.study.AreaOverview
import com.funnylanguage.app.data.study.RunningTimer
import com.funnylanguage.app.data.study.ToeicOverview
import com.funnylanguage.app.domain.AdventureProgress
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.GuideDay
import com.funnylanguage.app.domain.GuidePlan
import com.funnylanguage.app.domain.GuideReview
import com.funnylanguage.app.data.content.GrammarGuide
import java.time.LocalDate
import com.funnylanguage.app.domain.QuestionBank
import com.funnylanguage.app.domain.TownState
import com.funnylanguage.app.domain.CustomAmount
import com.funnylanguage.app.domain.N2Skill
import com.funnylanguage.app.domain.StudyPart
import com.funnylanguage.app.domain.StudyParts
import com.funnylanguage.app.domain.Furigana
import com.funnylanguage.app.domain.QuotaRules
import com.funnylanguage.app.domain.SkillDay
import com.funnylanguage.app.domain.StudyLevel
import com.funnylanguage.app.domain.TreeStage
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

private val fullDate = DateTimeFormatter.ofPattern("dd/MM/yyyy")

private val StudyLevel.label: String
    get() = when (this) {
        StudyLevel.BUSY -> "Bận"
        StudyLevel.NORMAL -> "Thường"
        StudyLevel.FREE -> "Rảnh"
        StudyLevel.CUSTOM -> "Tùy chỉnh"
    }

@Composable
fun AreaScreen(
    container: AppContainer,
    area: Area,
    onBack: () -> Unit,
    onVocab: (extra: Boolean) -> Unit,
    onGrammar: (extra: Boolean) -> Unit,
    onTimer: () -> Unit,
    onGuide: () -> Unit = {},
    onLessonQuiz: (String) -> Unit = {},
    onGuideReview: () -> Unit = {},
    onStarred: () -> Unit = {},
    onGame: () -> Unit = {},
    onRain: () -> Unit = {},
    onAdventure: () -> Unit = {},
    onTown: () -> Unit = {},
    onKanji: (extra: Boolean) -> Unit = {},
    onKanjiTable: () -> Unit = {},
) {
    val settings by container.settings.settings.collectAsState(Settings())
    val chosen = settings.area(area)
    // Phần đã tắt thì thẻ và thống kê của phần đó không hiện.
    val parts = settings.parts
    val vocabOn = parts.has(area, StudyPart.VOCAB)
    val kanjiOn = parts.has(area, StudyPart.KANJI)
    val practiceOn = parts.has(area, StudyPart.PRACTICE)
    var customizing by rememberSaveable { mutableStateOf(false) }
    val reload = remember { mutableIntStateOf(0) }
    val overview = rememberOnResume(chosen, settings.jaLevel, parts, reload.intValue) { container.study.overview(area) }
    val japanese = rememberOnResume(parts, reload.intValue) {
        if (area != Area.JA) return@rememberOnResume null
        container.skills.finishIfDue()
        JapaneseData(container.skills.day(), container.skills.runningTimer(), container.grammar.weakPatterns())
    }
    val toeic = rememberOnResume(chosen, parts, reload.intValue) {
        QuestionBank.of(area)?.let { container.grammar.toeicOverview(it) }
    }
    val starred = rememberOnResume(reload.intValue) { container.study.starred(area) }
    val kanji = rememberOnResume(chosen, settings.jaLevel) {
        if (area == Area.JA) container.kanji.overview() else null
    }
    val scope = rememberCoroutineScope()
    val guide = if (QuestionBank.of(area) != null) rememberGrammarGuide(container, area) else null
    var guideLesson by rememberSaveable { mutableStateOf<String?>(null) }
    // Lịch đọc sổ tay chỉ có ở khu học theo sổ tay (BJT, Logistics, tiếng Trung).
    val plan = area.guided && parts.has(area, StudyPart.LESSON)
    val guideRead by container.settings.guideRead(area).collectAsState(emptyMap())
    val today = LocalDate.now(container.clock).toEpochDay()
    val review = rememberOnResume(parts, reload.intValue) { if (plan) container.grammar.guideReview(area) else null }
    val markRead = { id: String, done: Boolean ->
        scope.launch { container.settings.markGuideRead(area, id, today, done) }
        Unit
    }
    val openTopic = { topicId: String -> guide?.lessonFor(topicId)?.let { lesson -> { guideLesson = lesson.id } } }

    AppScreen(
        scene = area.scene,
        title = area.title,
        onBack = onBack,
    ) {
        AreaBanner(area)
        if (overview == null) return@AppScreen

        if (plan && guide != null) {
            val order = if (area == Area.ZH) guide.order.filter { settings.studyHskLevel.owns(it) } else guide.order
            val day = GuidePlan.day(order, guideRead, today, GuidePlan.perDay(chosen.level))
            GuidePlanCard(area, guide, day, review, onOpen = { guideLesson = it }, onGuide = onGuide, onReview = onGuideReview)
        }

        if (vocabOn) VocabCard(area, overview, onVocab)
        if (kanji != null && kanjiOn) KanjiCard(kanji, onKanji, onKanjiTable)
        val best by container.settings.bestScramble(area).collectAsState(0)
        val bestRain by container.settings.bestRain(area).collectAsState(0)
        val journey by container.settings.adventure(area).collectAsState(AdventureProgress())
        val town by container.settings.town(area).collectAsState(TownState())
        GameCard(area, best, bestRain, journey, town, onGame, onRain, onAdventure, onTown)

        // Đồng hồ đang chạy thì vẫn hiện thẻ dù mọi kỹ năng đã tắt.
        if (japanese != null && (parts.n2Skills.isNotEmpty() || japanese.running != null)) {
            SkillCard(
                enabled = parts.n2Skills,
                day = japanese.day,
                running = japanese.running,
                minutes = settings.timer,
                level = chosen.level,
                onGrammar = { onGrammar(false) },
                onStartTimer = { skill, minutes ->
                    scope.launch {
                        container.skills.startTimer(skill, minutes)
                        onTimer()
                    }
                },
                onOpenTimer = onTimer,
                onChange = {
                    scope.launch {
                        container.skills.changeToday(it)
                        reload.intValue++
                    }
                },
            )
        }
        if (toeic != null && practiceOn) {
            ToeicCard(area, toeic, onGrammar)
            if (!area.guided) GuideCard(area, onGuide)
        }

        OutlinedButton(
            { customizing = true },
            Modifier.fillMaxWidth().heightIn(min = 52.dp),
            shape = MaterialTheme.shapes.medium,
        ) { Text("Tùy chỉnh khu này") }

        LevelCard(area, chosen, overview, parts) { level, custom ->
            scope.launch {
                if (custom != null) container.settings.setCustom(area, custom)
                container.settings.setLevel(area, level)
            }
        }

        if (vocabOn) ProgressCard(area, overview)

        if (starred != null) StarredSummaryCard(starred, onStarred)

        if (vocabOn) {
            SectionCard("Từ hay sai", tree = 5) {
                if (overview.frequentWrong.isEmpty()) EmptyNote("Chưa có từ nào sai từ 2 lần.")
                SelectionContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        overview.frequentWrong.forEach {
                            LabeledValue("${it.word.headword} — ${it.word.meaningVi}", "${it.wrongCount} lần")
                        }
                    }
                }
            }
        }

        if (japanese != null && parts.has(area, StudyPart.GRAMMAR)) {
            SectionCard("Chủ điểm ngữ pháp yếu", tree = 6) {
                if (japanese.weak.isEmpty()) EmptyNote("Chưa có mẫu nào sai từ 2 lần.")
                japanese.weak.forEach { (pattern, wrong) ->
                    LabeledValue(Furigana.plain(pattern.pattern), "$wrong lần")
                }
            }
        }
        if (toeic != null && practiceOn) {
            SectionCard(if (area == Area.EN) "Chủ điểm ngữ pháp yếu" else "Chủ điểm còn yếu", tree = 6) {
                if (toeic.weak.isEmpty()) EmptyNote("Chưa có chủ điểm nào trả lời sai.")
                toeic.weak.forEach {
                    TopicValue(it.topic.name, "đúng ${it.accuracy}%", openTopic(it.topic.id))
                    RoundedProgress(it.accuracy / 100f, color = area.accent.strong)
                }
            }
            SectionCard("Đúng/sai theo chủ điểm", tree = 7) {
                if (toeic.stats.isEmpty()) EmptyNote("Chưa làm câu nào.")
                toeic.stats.forEach { TopicValue(it.topic.name, "${it.correct} đúng · ${it.wrong} sai", openTopic(it.topic.id)) }
            }
        }

        SectionCard("Mục đã báo nghi sai", tree = 8) {
            if (overview.reported.isEmpty()) EmptyNote("Chưa báo mục nào.")
            overview.reported.forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(item.title)
                        if (item.note.isNotBlank()) Muted(item.note)
                    }
                    TextButton({
                        scope.launch {
                            container.study.removeReport(item.itemId)
                            reload.intValue++
                        }
                    }) { Text("Bỏ báo") }
                }
            }
        }
    }
    val open = guideLesson
    if (open != null && guide != null) {
        GrammarGuideSheet(
            guide, open, container.speaker, area, settings.showFurigana,
            words = rememberLessonWords(container, area),
            read = guideRead.keys,
            onRead = if (plan) markRead else null,
            onQuiz = { guideLesson = null; onLessonQuiz(it) },
        ) { guideLesson = null }
    }
    if (customizing) {
        AlertDialog(
            onDismissRequest = { customizing = false },
            title = { Text("Tùy chỉnh khu này") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudyPartChips(area, parts) { part, on ->
                        scope.launch { container.settings.setPart(area, part, on) }
                    }
                    Muted("Phần đã tắt không hiện, không nhắc và không tính vào ngày hoàn thành. Tiến độ vẫn được giữ.")
                }
            },
            confirmButton = { TextButton({ customizing = false }) { Text("Xong") } },
        )
    }
}

/** Dòng chủ điểm; có bài giải thích thì bấm vào để mở. */
@Composable
private fun TopicValue(name: String, value: String, onOpen: (() -> Unit)?) {
    if (onOpen == null) {
        LabeledValue(name, value)
        return
    }
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable(role = Role.Button, onClick = onOpen)
            .heightIn(min = 40.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(AppIcons.Book, "Xem bài giải thích", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        Text(
            name,
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}

/** Bài sổ tay cần đọc hôm nay, theo thứ tự sổ tay; đọc xong bấm nút cuối bài để đánh dấu. */
@Composable
private fun GuidePlanCard(
    area: Area,
    guide: GrammarGuide,
    day: GuideDay,
    review: GuideReview?,
    onOpen: (String) -> Unit,
    onGuide: () -> Unit,
    onReview: () -> Unit,
) {
    SectionCard(
        if (area == Area.ZH) "Bài học hôm nay" else "Bài đọc hôm nay",
        art = { Icon(AppIcons.Book, null, Modifier.size(32.dp), tint = area.accent.strong) },
        subtitle = "Đã đọc ${day.readCount}/${day.total} bài" +
            if (day.finished) "" else " · còn khoảng ${day.daysLeft} ngày",
    ) {
        when {
            day.finished -> DoneBanner("Đã đọc hết sổ tay! Mở lại bất cứ lúc nào để ôn.")
            day.done -> DoneBanner("Xong bài hôm nay. Mai đọc tiếp nhé.")
            else -> Muted(
                if (area == Area.ZH) {
                    "Học bài trước (bấm vào chữ Hán để nghe), rồi làm từ vựng và câu luyện. Học xong, bấm nút ở cuối bài để làm quiz."
                } else if (area == Area.BJT) {
                    "Đọc bài trước, rồi bấm nút ở cuối bài để làm quiz. Đọc xong bài nào thì từ và câu luyện của bài đó mới mở."
                } else {
                    "Đọc bài trước rồi làm thuật ngữ và câu luyện. Đọc xong, bấm nút ở cuối bài để làm quiz."
                },
            )
        }
        day.lessons.mapNotNull(guide::lesson).forEach { lesson ->
            GuideLessonRow(lesson, done = lesson.id in day.read) { onOpen(lesson.id) }
        }
        // Câu quiz của các bài đã đọc được nhắc lại theo lịch, như từ vựng.
        if (review != null && review.show) {
            TaskRow(
                review.done,
                if (review.done) "Đã ôn xong quiz bài đọc hôm nay" else "Ôn quiz bài đã đọc: ${review.due} câu đến hạn",
            )
            if (!review.done) {
                Button(
                    onReview,
                    Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = MaterialTheme.shapes.medium,
                ) { Text("Ôn quiz (${minOf(review.due, GuidePlan.REVIEW_LIMIT)} câu)") }
            }
        }
        OutlinedButton(
            onGuide,
            Modifier.fillMaxWidth().heightIn(min = 52.dp),
            shape = MaterialTheme.shapes.medium,
        ) { Text("Mở cả sổ tay") }
    }
}

@Composable
private fun GuideCard(area: Area, onGuide: () -> Unit) {
    SectionCard(
        area.guideTitle,
        art = { Icon(AppIcons.Book, null, Modifier.size(32.dp), tint = area.accent.strong) },
    ) {
        Muted(
            if (area == Area.BJT) {
                "Tôn kính ngữ, khiêm nhường ngữ, cách xưng hô trong và ngoài công ty, kèm lỗi hay gặp trong đề BJT."
            } else if (area == Area.ZH) {
                "Lộ trình cho người mới: pinyin và thanh điệu, chữ Hán và bộ thủ, ngữ pháp HSK1, hội thoại thường ngày " +
                    "và cấu trúc đề thi. Mỗi ngày một bài, cuối bài có quiz."
            } else if (area == Area.LOGI) {
                "Từ tổng quan chuỗi cung ứng đến vận tải, xuất nhập khẩu, Incoterms, chứng từ và công nghệ, " +
                    "theo hành trình một chiếc điện thoại từ nhà máy Trung Quốc đến tay khách Việt Nam."
            } else {
                "Giải thích chi tiết từng chủ điểm, có công thức, hình minh họa và bẫy thường gặp trong TOEIC."
            },
        )
        OutlinedButton(
            onGuide,
            Modifier.fillMaxWidth().heightIn(min = 52.dp),
            shape = MaterialTheme.shapes.medium,
        ) { Text("Mở sổ tay") }
    }
}

private data class JapaneseData(
    val day: SkillDay,
    val running: RunningTimer?,
    val weak: List<Pair<GrammarPatternEntity, Int>>,
)

@Composable
private fun Muted(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Trò chơi ôn bài: xếp câu tốc độ và chữ rơi. */
@Composable
private fun GameCard(
    area: Area,
    bestScramble: Int,
    bestRain: Int,
    journey: AdventureProgress,
    town: TownState,
    onScramble: () -> Unit,
    onRain: () -> Unit,
    onAdventure: () -> Unit,
    onTown: () -> Unit,
) {
    SectionCard(
        "Trò chơi",
        subtitle = "Ôn từ đã học mà không chán",
        art = { Bird(area.scene.mascot, Modifier.size(40.dp), pose = Pose.HAPPY) },
        tree = 3,
    ) {
        GameRow("Hành trình", "Đưa chim qua từng chặng, nhặt đồ trang trí cho tổ.", journey.cleared.takeIf { it > 0 }?.let { "Đã qua $it chặng, " + journey.totalStars + " ⭐" }, onAdventure)
        // Phố của chim là tình huống giao tiếp đời thường bằng tiếng Nhật hoặc tiếng Anh: không hợp với khu thuật ngữ
        // Logistics, chưa có nội dung tiếng Trung.
        if (area != Area.LOGI && area != Area.ZH) {
            val townText = if (area == Area.EN) "Nghe khách nói rồi phục vụ, và luyện nghe Part 3–4 có bảng." else "Nghe khách nói rồi phục vụ: gọi món, trả tiền, chỉ đường."
            GameRow("Phố của chim", townText, town.coins.takeIf { it > 0 }?.let { "Đang có " + it + " 🪙" }, onTown)
        }
        GameRow("Xếp câu tốc độ", "Đua với đồng hồ, ghép mảnh thành câu ví dụ.", bestScramble.takeIf { it > 0 }?.let { "Kỷ lục: $it" }, onScramble)
        GameRow("Chữ rơi", "Nghĩa rơi xuống, chạm đúng từ trước khi chạm đất.", bestRain.takeIf { it > 0 }?.let { "Kỷ lục: $it" }, onRain)
    }
}

@Composable
private fun GameRow(title: String, description: String, note: String?, onPlay: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Muted(if (note != null) "$description $note" else description)
        }
        OutlinedButton(onPlay, Modifier.heightIn(min = 48.dp), shape = MaterialTheme.shapes.medium) { Text("Chơi") }
    }
}

/** Thẻ chính của khu học: việc từ vựng hôm nay. */
@Composable
private fun VocabCard(area: Area, overview: AreaOverview, onVocab: (extra: Boolean) -> Unit) {
    val accent = area.accent
    val nothing = overview.dueNow == 0 && overview.newToday == 0
    val more = overview.notStarted > overview.locked || overview.dueNow > 0
    AppCard(color = accent.soft) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Sprig()
            Text(
                overview.levelLabel?.let { "Từ vựng $it hôm nay" } ?: "Từ vựng hôm nay",
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                color = accent.onSoft,
            )
            Bird(LocalScene.current.mascot, Modifier.size(48.dp), if (overview.doneToday) Pose.HAPPY else Pose.PERCH)
        }
        if (overview.doneToday) {
            DoneBanner("Đã học xong phiên từ vựng hôm nay")
            OutlinedButton(
                { onVocab(true) },
                Modifier.fillMaxWidth().heightIn(min = 52.dp),
                enabled = more,
                shape = MaterialTheme.shapes.medium,
            ) { Text("Học thêm", color = accent.onSoft) }
        } else {
            Text(
                if (nothing && overview.locked > 0 && overview.notStarted == overview.locked) {
                    "Chưa có từ mới để học: đọc bài tiếp theo trong sổ tay để mở thêm từ."
                } else if (nothing) "Không còn từ mới hay mục đến hạn cho hôm nay."
                else "${overview.newToday} từ mới · ${minOf(overview.dueNow, overview.quota.reviewLimit)} mục ôn",
                style = MaterialTheme.typography.bodyLarge,
                color = accent.onSoft,
            )
            BigButton("Bắt đầu phiên từ vựng", { onVocab(false) }, icon = AppIcons.Play, accent = accent)
        }
    }
}

@Composable
private fun ToeicCard(area: Area, toeic: ToeicOverview, onGrammar: (extra: Boolean) -> Unit) {
    val business = area != Area.EN
    SectionCard(
        when (area) {
            Area.BJT -> "Câu luyện BJT"
            Area.LOGI -> "Câu luyện Logistics"
            Area.ZH -> "Câu luyện tiếng Trung"
            else -> "Ngữ pháp TOEIC"
        },
        subtitle = if (area.guided) {
            "${toeic.total - toeic.locked}/${toeic.total} câu đã mở theo bài đã học"
        } else {
            "${toeic.total} câu đang có"
        },
        art = { Bird(BirdKind.OWL, Modifier.size(44.dp), if (toeic.doneToday) Pose.HAPPY else Pose.PERCH) },
        tree = 1,
    ) {
        when {
            toeic.doneToday -> {
                DoneBanner("Đã làm xong hôm nay")
                OutlinedButton(
                    { onGrammar(true) },
                    Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    enabled = toeic.hasMore,
                    shape = MaterialTheme.shapes.medium,
                ) { Text("Học thêm") }
            }
            toeic.quota == 0 -> Muted(if (business) "Mức hiện tại đặt 0 câu luyện mỗi ngày." else "Mức hiện tại đặt 0 câu ngữ pháp mỗi ngày.")
            toeic.remaining == 0 && toeic.locked > 0 -> Muted(
                "Chưa có câu nào để làm: đọc bài tiếp theo trong sổ tay để mở thêm câu luyện.",
            )
            else -> {
                Muted("Hôm nay: còn ${toeic.remaining} câu · đã làm ${toeic.answeredToday}/${toeic.quota}")
                RoundedProgress(toeic.answeredToday.toFloat() / toeic.quota, color = area.accent.strong)
                BigButton(if (business) "Làm câu luyện" else "Làm câu ngữ pháp", { onGrammar(false) }, icon = AppIcons.Play, accent = area.accent)
            }
        }
    }
}

@Composable
private fun LevelCard(
    area: Area,
    chosen: AreaSettings,
    overview: AreaOverview,
    parts: StudyParts,
    onChange: (StudyLevel, CustomAmount?) -> Unit,
) {
    val vocabOn = parts.has(area, StudyPart.VOCAB)
    // Chiết tự dùng chung chỉ tiêu mục mới với từ vựng.
    val kanjiOnly = !vocabOn && parts.has(area, StudyPart.KANJI)
    val practiceOn = QuestionBank.of(area) != null && parts.has(area, StudyPart.PRACTICE)
    SectionCard("Lượng học mỗi ngày", tree = 2) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StudyLevel.entries.forEach { level ->
                FilterChip(
                    selected = chosen.level == level,
                    onClick = { onChange(level, null) },
                    label = { Text(level.label) },
                )
            }
        }
        if (chosen.level == StudyLevel.CUSTOM) {
            if (vocabOn || kanjiOnly) {
                Stepper(if (kanjiOnly) "Chữ mới" else "Từ mới", chosen.custom.newWords) {
                    onChange(StudyLevel.CUSTOM, chosen.custom.copy(newWords = it))
                }
            }
            if (practiceOn) {
                Stepper(if (area == Area.EN) "Câu ngữ pháp" else "Câu luyện", chosen.custom.grammarQuestions) {
                    onChange(StudyLevel.CUSTOM, chosen.custom.copy(grammarQuestions = it))
                }
            }
        }
        val amounts = listOfNotNull(
            "${overview.quota.newWords} từ mới mỗi ngày".takeIf { vocabOn },
            "${overview.quota.newWords} chữ mới mỗi ngày".takeIf { kanjiOnly },
            "${overview.quota.grammarQuestions} ${if (area == Area.EN) "câu ngữ pháp" else "câu luyện"}".takeIf { practiceOn },
            "ôn tối đa ${overview.quota.reviewLimit} mục mỗi phiên",
        )
        Text(amounts.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
        if (!vocabOn) return@SectionCard
        val finish = overview.finishDate
        Muted(
            when {
                overview.notStarted == 0 -> "Đã học hết số từ hiện có."
                finish == null -> "Với 0 từ mới mỗi ngày thì không học hết được."
                else -> "Dự kiến học hết ${overview.total} từ hiện có vào ${finish.format(fullDate)}."
            }
        )
    }
}

@Composable
private fun ProgressCard(area: Area, overview: AreaOverview) {
    val accent = area.accent
    val success = LocalExtraColors.current.success
    val parts = listOf(
        Triple("Đang học", overview.learning, accent.strong),
        Triple("Nhớ chắc", overview.mastered, success.strong),
        Triple("Đã biết", overview.known, MaterialTheme.colorScheme.tertiary),
        Triple("Chưa học", overview.notStarted, MaterialTheme.colorScheme.surfaceContainerHighest),
    )
    val level = overview.levelLabel?.let { " $it" }.orEmpty()
    SectionCard("Tiến độ$level", tree = 3, subtitle = "${overview.total} từ đang có") {
        Row(Modifier.fillMaxWidth().height(14.dp).clip(CircleShape)) {
            parts.filter { it.second > 0 }.forEach { (_, count, color) ->
                // Phần rất nhỏ vẫn được giữ một vạch đủ nhìn thấy.
                Box(
                    Modifier.weight(maxOf(count.toFloat(), overview.total * 0.015f)).height(14.dp).background(color)
                )
            }
        }
        // Mỗi nhóm từ là một giai đoạn của cây: hạt, mầm, cây non, cây lớn.
        val stages = listOf(TreeStage.SPROUT, TreeStage.TREE, TreeStage.SAPLING, TreeStage.SEED)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            // Hiển thị theo thứ tự lớn dần.
            listOf(3, 0, 2, 1).forEach { index ->
                val (label, count, color) = parts[index]
                Column(
                    Modifier.weight(1f).clearAndSetSemantics { contentDescription = "$label: $count" },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    TreeIcon(area, stages[index], Modifier.size(44.dp))
                    Text("$count", style = MaterialTheme.typography.titleMedium)
                    Text(label, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                    Box(Modifier.width(28.dp).height(5.dp).clip(CircleShape).background(color))
                }
            }
        }
    }
}

@Composable
internal fun Stepper(label: String, value: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f))
        FilledTonalIconButton({ onChange(value - 1) }, enabled = value > 0) {
            Text("−", style = MaterialTheme.typography.titleLarge)
        }
        Text("$value", Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.titleMedium)
        FilledTonalIconButton({ onChange(value + 1) }, enabled = value < QuotaRules.MAX_CUSTOM) {
            Text("+", style = MaterialTheme.typography.titleLarge)
        }
    }
}
