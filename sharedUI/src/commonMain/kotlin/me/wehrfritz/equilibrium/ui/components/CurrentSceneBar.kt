package me.wehrfritz.equilibrium.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.wehrfritz.equilibrium.api.SceneStatus
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession

/**
 * Ported from `SubViews/CurrentSceneQuickSettings.swift`. Renders nothing when no
 * scene is active; otherwise a compact bar with the scene name and a stop control
 * (or a progress row while starting/stopping). Tapping the bar calls [onOpen].
 */
@Composable
fun CurrentSceneBar(onOpen: () -> Unit, onError: (String) -> Unit) {
    val session = LocalEquilibriumSession.current
    val scope = rememberCoroutineScope()
    val status by session.currentSceneStatus.collectAsState()

    val scene = status?.currentScene ?: return

    fun stop() {
        scope.launch {
            try {
                session.stopCurrentScene()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError("Couldn't stop scene: ${e.message ?: e::class.simpleName}")
            }
        }
    }

    Surface(onClick = onOpen, tonalElevation = 3.dp) {
        HorizontalDivider()
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (status?.sceneStatus) {
                SceneStatus.STARTING, SceneStatus.STOPPING -> {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    val verb = if (status?.sceneStatus == SceneStatus.STARTING) "Starting" else "Stopping"
                    Text(
                        "$verb ${scene.name ?: "scene"}…",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                else -> {
                    Text(
                        scene.name ?: "Current scene",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TextButton(
                        onClick = ::stop,
                        modifier = Modifier.heightIn(min = 32.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Stop", modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }
        }
    }
}
