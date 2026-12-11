package com.funnylanguage.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavBackStackEntry
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.Cue

/** Chặn bấm đúp khi màn hình đang chuyển. */
fun NavBackStackEntry.isResumed() = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)

val Area.title: String
    get() = when (this) {
        Area.JA -> "Tiếng Nhật"
        Area.EN -> "Tiếng Anh"
        Area.BJT -> "Tiếng Nhật thương mại"
        Area.LOGI -> "Logistics"
        Area.ZH -> "Tiếng Trung"
        Area.CUSTOM -> "Chủ đề của tôi"
    }

/** Tên ngắn cho thẻ ở màn hình chính, vừa một dòng kể cả khi cỡ chữ lớn. */
val Area.shortTitle: String
    get() = if (this == Area.BJT) "Tiếng Nhật BJT" else title

/** Tên sổ tay của khu có bộ câu luyện. */
val Area.guideTitle: String
    get() = when (this) {
        Area.BJT -> "Sổ tay kính ngữ"
        Area.LOGI -> "Sổ tay Logistics"
        Area.ZH -> "Lộ trình HSK1"
        else -> "Sổ tay ngữ pháp"
    }

/** Tải lại [load] mỗi khi màn hình hiện lại (sau phiên học, qua ngày mới) hoặc khi [key] đổi. */
@Composable
fun <T> rememberOnResume(vararg key: Any?, load: suspend () -> T): T? {
    val resumes = remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumes.intValue++
        onPauseOrDispose { }
    }
    val value by produceState<T?>(null, resumes.intValue, *key) { value = load() }
    return value
}

/** Khung chung của các màn hình phụ: thanh tiêu đề có nút quay lại và nội dung cuộn được. */
@Composable
fun AppScreen(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    scene: Scene = Scene.FOREST,
    content: @Composable ColumnScope.() -> Unit,
) = ScreenFrame(title, onBack, actions, scene) { padding ->
    Column(
        Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}

/** Như [AppScreen] nhưng nội dung là danh sách cuộn lười, cho danh sách có thể rất dài. */
@Composable
fun LazyAppScreen(
    title: String,
    onBack: () -> Unit,
    scene: Scene = Scene.FOREST,
    content: LazyListScope.() -> Unit,
) = ScreenFrame(title, onBack, {}, scene) { padding ->
    LazyColumn(
        Modifier.padding(padding).fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScreenFrame(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    scene: Scene,
    body: @Composable (PaddingValues) -> Unit,
) = SceneBackground(scene) {
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(title, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleLarge)
                        Bird(scene.mascot, Modifier.size(34.dp), sings = true)
                    }
                },
                navigationIcon = { BackButton(onClick = onBack) },
                actions = {
                    actions()
                    Spacer(Modifier.width(12.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
        content = body,
    )
}

@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    art: (@Composable () -> Unit)? = null,
    tree: Int = 0,
    /** Dòng phụ nhỏ dưới tiêu đề, cho số liệu kèm theo để tiêu đề không bị xuống dòng. */
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    AppCard(modifier, tree = tree) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Sprig()
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            art?.invoke()
        }
        content()
    }
}

/** Thẻ nền phẳng dùng cho mọi khối nội dung. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    /** Kiểu cây chìm ở góc khối, xem [cardTree]. */
    tree: Int = 0,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scene = LocalScene.current
    val scenery = LocalExtraColors.current.scenery
    val bamboo = scene == Scene.CHINA
    val corner = with(LocalDensity.current) { 22.dp.toPx() }
    Card(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = color),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        // Khu tiếng Trung: viền là thân trúc có đốt, vẽ đè lên mép khối.
        border = if (bamboo) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            Modifier.fillMaxWidth()
                .drawBehind { cardTree(scene, scenery, tree) }
                .drawWithContent {
                    drawContent()
                    if (bamboo) bambooBorder(scenery.leaf, scenery.nearTree, corner)
                }
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
        )
    }
}

@Composable
fun LabeledValue(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            label,
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}

/** Một con số lớn kèm nhãn. */
@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Surface(modifier, shape = MaterialTheme.shapes.medium, color = color, contentColor = contentColor) {
        Column(
            Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Giáng sinh: số liệu màu vàng để lướt mắt là thấy.
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                color = if (LocalExtraColors.current.scenery.festive) MaterialTheme.colorScheme.primary else Color.Unspecified,
            )
            Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}

/** Màu nhấn của khu học ứng với cảnh đang hiện; null ở các màn chung (dùng màu chính của theme). */
@Composable
fun sceneAccent(): Accent? = when (LocalScene.current) {
    Scene.JAPAN, Scene.MOMIJI -> Area.JA.accent
    Scene.EUROPE -> Area.EN.accent
    Scene.PORT -> Area.LOGI.accent
    Scene.CHINA -> Area.ZH.accent
    else -> null
}

/** Nút chính, cao và rộng hết thẻ. */
@Composable
fun BigButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    accent: Accent? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
) {
    val chirp = LocalChirp.current
    val voice = LocalScene.current.mascot.voice
    // Không chỉ định thì lấy màu của khu đang đứng, để mọi nút chính trong một khu cùng một màu.
    val accent = accent ?: sceneAccent()
    Button(
        {
            chirp(Cue.TAP, voice)
            onClick()
        },
        modifier.fillMaxWidth().heightIn(min = 54.dp),
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        colors = if (accent == null) {
            ButtonDefaults.buttonColors()
        } else {
            ButtonDefaults.buttonColors(containerColor = accent.strong, contentColor = accent.onStrong)
        },
        contentPadding = contentPadding,
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(label, style = MaterialTheme.typography.titleSmall)
    }
}

/** Dòng việc có dấu tròn đã xong / chưa xong. */
@Composable
fun TaskRow(done: Boolean, text: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CheckDot(done)
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun CheckDot(done: Boolean) {
    val success = LocalExtraColors.current.success
    Surface(
        Modifier.size(22.dp),
        shape = CircleShape,
        color = if (done) success.strong else Color.Transparent,
        contentColor = success.onStrong,
        border = if (done) null else androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
    ) {
        if (done) Icon(AppIcons.Check, "Đã xong", Modifier.padding(3.dp))
    }
}

/** Thông báo "đã xong" màu xanh. */
@Composable
fun DoneBanner(text: String) {
    val success = LocalExtraColors.current.success
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = success.soft, contentColor = success.onSoft) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(AppIcons.Check, null, Modifier.size(20.dp))
            Text(text, style = MaterialTheme.typography.titleSmall)
        }
    }
}

/** Thanh tiến độ bo tròn, [fraction] từ 0 đến 1. */
@Composable
fun RoundedProgress(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    val shown by animateFloatAsState(fraction.coerceIn(0f, 1f), label = "progress")
    Box(
        modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
        Box(Modifier.fillMaxWidth(shown).fillMaxHeight().clip(CircleShape).background(color))
    }
}

@Composable
fun FuriganaToggle(checked: Boolean, label: String = "Furigana", onChange: (Boolean) -> Unit) {
    FilterChip(
        selected = checked,
        onClick = { onChange(!checked) },
        label = { Text(label) },
        leadingIcon = if (checked) {
            { Icon(AppIcons.Check, null, Modifier.size(16.dp)) }
        } else {
            null
        },
    )
}

/** Bật tắt bản dịch gợi ý của câu hỏi khi chưa trả lời. */
@Composable
fun TranslationToggle(checked: Boolean, onChange: (Boolean) -> Unit) {
    FilterChip(
        selected = checked,
        onClick = { onChange(!checked) },
        label = { Text("Dịch") },
        leadingIcon = if (checked) {
            { Icon(AppIcons.Check, null, Modifier.size(16.dp)) }
        } else {
            null
        },
    )
}

/** Bật tắt tự đọc từ sau khi lật thẻ; chữ ngắn để vừa thanh trên cùng với hai nút kia. */
@Composable
fun AutoSpeakToggle(checked: Boolean, onChange: (Boolean) -> Unit) {
    FilterChip(
        selected = checked,
        onClick = { onChange(!checked) },
        label = { Text("Đọc") },
        leadingIcon = {
            Icon(if (checked) AppIcons.VolumeUp else AppIcons.VolumeOff, null, Modifier.size(18.dp))
        },
    )
}

@Composable
fun BackButton(onClick: () -> Unit) {
    IconButton(onClick) { Icon(AppIcons.Back, "Quay lại") }
}
