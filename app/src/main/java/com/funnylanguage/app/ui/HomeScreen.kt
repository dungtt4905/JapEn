package com.funnylanguage.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.study.AreaOverview
import com.funnylanguage.app.domain.Area

@Composable
fun HomeScreen(container: AppContainer, onOpen: (Area) -> Unit) {
    val overviews = rememberOnResume { Area.entries.associateWith { container.study.overview(it) } }
    Scaffold { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("FunnyLanguage", style = MaterialTheme.typography.headlineMedium)
            Area.entries.forEach { area -> AreaCard(area, overviews?.get(area)) { onOpen(area) } }
        }
    }
}

@Composable
private fun AreaCard(area: Area, overview: AreaOverview?, onClick: () -> Unit) {
    Card(onClick, Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(area.title, style = MaterialTheme.typography.titleLarge)
            if (overview == null) return@Column
            LabeledValue("Cần ôn", "${overview.dueNow}")
            LabeledValue("Từ mới hôm nay", "${overview.newToday}")
            Text(
                when {
                    overview.doneToday -> "✓ Đã học từ vựng hôm nay"
                    overview.dueNow == 0 && overview.newToday == 0 -> "Hôm nay không còn mục nào cần học"
                    else -> "Việc hôm nay: học phiên từ vựng"
                },
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
