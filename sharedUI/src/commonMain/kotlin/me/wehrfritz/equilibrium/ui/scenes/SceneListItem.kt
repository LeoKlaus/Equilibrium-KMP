package me.wehrfritz.equilibrium.ui.scenes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.wehrfritz.equilibrium.api.Scene
import me.wehrfritz.equilibrium.api.SceneStatus
import me.wehrfritz.equilibrium.api.StatusReport
import me.wehrfritz.equilibrium.ui.components.HubImage
import me.wehrfritz.equilibrium.ui.layout.symbolIcon

/**
 * Ported from `Scenes/SceneListItem.swift`: a 44dp scene glyph (stop button while
 * active, spinner while transitioning, image/initial otherwise) plus name and devices.
 */
@Composable
fun SceneListItem(
    scene: Scene,
    status: StatusReport?,
    onStart: () -> Unit,
    onStop: () -> Unit,
) {
    val isCurrent = status?.currentScene == scene
    val symbol = scene.symbol?.let(::symbolIcon)

    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            when {
                isCurrent && status?.sceneStatus == SceneStatus.ACTIVE -> {
                    IconButton(onClick = onStop) {
                        Icon(
                            Icons.Filled.Stop,
                            contentDescription = "Stop ${scene.name ?: "scene"}",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                isCurrent -> CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                scene.image != null -> HubImage(scene.image!!, size = 44)
                symbol != null -> Icon(
                    symbol,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> Surface(shape = CircleShape, tonalElevation = 3.dp, modifier = Modifier.size(44.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            (scene.name?.firstOrNull() ?: 'U').toString(),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.padding(start = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                scene.name ?: "Unnamed Scene",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                (scene.devices ?: emptyList()).joinToString(" - ") { it.name },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
