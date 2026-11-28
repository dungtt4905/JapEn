package com.funnylanguage.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.R
import com.funnylanguage.app.data.content.ContentException

private sealed interface StartState {
    data object Loading : StartState
    data class Ready(val ja: Int, val patterns: Int, val en: Int, val toeic: Int) : StartState
    data class Failed(val message: String) : StartState
}

/** Màn hình tạm của giai đoạn 1: nạp nội dung và cho thấy số mục thật đang có. */
@Composable
fun StartScreen(container: AppContainer) {
    val state by produceState<StartState>(StartState.Loading) {
        value = try {
            container.contentImporter.importIfNewer()
            val dao = container.database.contentDao()
            StartState.Ready(dao.jaWordCount(), dao.patternCount(), dao.enWordCount(), dao.toeicQuestionCount())
        } catch (e: ContentException) {
            StartState.Failed(e.message.orEmpty())
        }
    }
    Scaffold { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
            when (val s = state) {
                StartState.Loading -> CircularProgressIndicator()
                is StartState.Failed -> Text(
                    stringResource(R.string.content_error, s.message),
                    color = MaterialTheme.colorScheme.error,
                )
                is StartState.Ready -> {
                    AreaCard(
                        stringResource(R.string.area_japanese),
                        stringResource(R.string.counts_japanese, s.ja, s.patterns),
                    )
                    AreaCard(
                        stringResource(R.string.area_english),
                        stringResource(R.string.counts_english, s.en, s.toeic),
                    )
                }
            }
        }
    }
}

@Composable
private fun AreaCard(title: String, detail: String) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(detail)
        }
    }
}
