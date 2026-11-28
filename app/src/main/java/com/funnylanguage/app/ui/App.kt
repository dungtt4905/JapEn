package com.funnylanguage.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.funnylanguage.app.AppContainer
import com.funnylanguage.app.data.content.ContentException
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.ui.session.SessionRoute

private sealed interface ContentState {
    data object Loading : ContentState
    data object Ready : ContentState
    data class Failed(val message: String) : ContentState
}

@Composable
fun App(container: AppContainer) {
    val content by produceState<ContentState>(ContentState.Loading) {
        value = try {
            container.contentImporter.importIfNewer()
            ContentState.Ready
        } catch (e: ContentException) {
            ContentState.Failed(e.message.orEmpty())
        }
    }
    Surface(Modifier.fillMaxSize()) {
        when (val state = content) {
            ContentState.Loading -> Box(contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is ContentState.Failed -> Box(Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                Text("Không nạp được nội dung: ${state.message}", color = MaterialTheme.colorScheme.error)
            }
            ContentState.Ready -> Navigation(container)
        }
    }
}

@Composable
private fun Navigation(container: AppContainer) {
    val nav = rememberNavController()
    NavHost(nav, startDestination = "home") {
        composable("home") { entry ->
            HomeScreen(container) { area -> if (entry.isResumed()) nav.navigate("area/${area.name}") }
        }
        composable("area/{area}") { entry ->
            val area = Area.valueOf(entry.arguments!!.getString("area")!!)
            AreaScreen(
                container = container,
                area = area,
                onBack = { if (entry.isResumed()) nav.popBackStack() },
                onStart = { extra -> if (entry.isResumed()) nav.navigate("session/${area.name}/$extra") },
            )
        }
        composable("session/{area}/{extra}") { entry ->
            SessionRoute(
                container = container,
                area = Area.valueOf(entry.arguments!!.getString("area")!!),
                extra = entry.arguments!!.getString("extra").toBoolean(),
                onClose = { if (entry.isResumed()) nav.popBackStack() },
            )
        }
    }
}
