package com.funnylanguage.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavBackStackEntry
import androidx.lifecycle.Lifecycle
import com.funnylanguage.app.domain.Area

/** Chặn bấm đúp khi màn hình đang chuyển. */
fun NavBackStackEntry.isResumed() = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)

val Area.title: String get() = if (this == Area.JA) "Tiếng Nhật" else "Tiếng Anh"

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

@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
fun LabeledValue(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
fun FuriganaToggle(checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Furigana", style = MaterialTheme.typography.labelLarge)
        Switch(checked, onChange)
    }
}

@Composable
fun BackButton(label: String = "‹ Quay lại", onClick: () -> Unit) {
    TextButton(onClick) { Text(label) }
}
