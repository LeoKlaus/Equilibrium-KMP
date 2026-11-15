package me.wehrfritz.equilibrium.ui.scenes

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.wehrfritz.equilibrium.api.Macro
import me.wehrfritz.equilibrium.api.Scene
import me.wehrfritz.equilibrium.api.SceneStatus
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession

/**
 * Ported (scaled back) from `Scenes/SceneDetailView.swift`. The original hosts a
 * paged control-pad `TabView` (`CommonControlsView` / `NumberControlGroup` /
 * `OtherControlGroup`), which lands with the remote/command port; for now this
 * lists the scene's devices and macros with a start/stop + macros toolbar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SceneDetailScreen(
    initial: Scene,
    onBack: () -> Unit,
    onEdit: (Scene) -> Unit,
    onError: (String) -> Unit,
) {
    val session = LocalEquilibriumSession.current
    val scope = rememberCoroutineScope()
    val status by session.currentSceneStatus.collectAsState()
    var scene by remember(initial.id) { mutableStateOf(initial) }
    var macrosMenu by remember { mutableStateOf(false) }

    LaunchedEffect(initial.id) {
        val id = initial.id ?: run { onError("${initial.name ?: "scene"} has no id"); return@LaunchedEffect }
        try {
            scene = session.scene(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError("Couldn't load scene: ${e.message ?: e::class.simpleName}")
        }
    }

    fun run(block: suspend () -> Unit, failure: String) {
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError("$failure: ${e.message ?: e::class.simpleName}")
            }
        }
    }

    fun start() {
        val id = scene.id ?: return onError("${scene.name ?: "scene"} has no id")
        run({ session.startScene(id) }, "Couldn't start scene")
    }

    fun stop() = run({ session.stopCurrentScene() }, "Couldn't stop scene")

    fun send(macro: Macro) {
        val id = macro.id ?: return onError("${macro.name ?: "Macro"} has no id")
        run({ session.sendMacro(id) }, "Couldn't run macro")
    }

    val isCurrent = status?.currentScene == scene
    val transitioning =
        status?.sceneStatus == SceneStatus.STARTING || status?.sceneStatus == SceneStatus.STOPPING
    val macros = scene.macros ?: emptyList()

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(scene.name ?: "Scene") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (macros.isNotEmpty()) {
                        IconButton(onClick = { macrosMenu = true }) {
                            Icon(Icons.Filled.Bolt, contentDescription = "Macros")
                        }
                        DropdownMenu(expanded = macrosMenu, onDismissRequest = { macrosMenu = false }) {
                            macros.forEach { macro ->
                                DropdownMenuItem(
                                    text = { Text(macro.name ?: "Unnamed Macro") },
                                    onClick = { macrosMenu = false; send(macro) },
                                )
                            }
                        }
                    }
                    when {
                        transitioning -> CircularProgressIndicator(Modifier.padding(end = 12.dp).size(20.dp))
                        isCurrent -> IconButton(onClick = ::stop) {
                            Icon(Icons.Filled.Stop, contentDescription = "Stop", tint = MaterialTheme.colorScheme.error)
                        }
                        else -> IconButton(onClick = ::start) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Start")
                        }
                    }
                },
            )
        },
    ) { insets ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(insets),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { SectionHeader("Devices") }
            val devices = scene.devices ?: emptyList()
            if (devices.isEmpty()) {
                item { Text("No devices", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(devices, key = { it.id ?: it.hashCode() }) { device ->
                    Column {
                        Text(device.name, style = MaterialTheme.typography.bodyLarge)
                        val subtitle = listOfNotNull(device.manufacturer, device.model).joinToString(" ")
                        if (subtitle.isNotBlank()) {
                            Text(
                                subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (macros.isNotEmpty()) {
                item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
                item { SectionHeader("Macros") }
                items(macros, key = { it.id ?: it.hashCode() }) { macro ->
                    TextButton(onClick = { send(macro) }) { Text(macro.name ?: "Unnamed Macro") }
                }
            }

            item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
            item {
                Text(
                    "Remote control-pads for this scene arrive with the command port.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                TextButton(onClick = { onEdit(scene) }) { Text("Edit scene") }
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.fillMaxWidth(),
    )
}
