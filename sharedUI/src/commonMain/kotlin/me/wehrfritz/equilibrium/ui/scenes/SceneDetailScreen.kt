package me.wehrfritz.equilibrium.ui.scenes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.wehrfritz.equilibrium.api.CommandGroupType
import me.wehrfritz.equilibrium.api.Macro
import me.wehrfritz.equilibrium.api.Scene
import me.wehrfritz.equilibrium.api.SceneStatus
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession
import me.wehrfritz.equilibrium.ui.LocalSceneTools
import me.wehrfritz.equilibrium.ui.SceneTool
import me.wehrfritz.equilibrium.ui.layout.LayoutEditActions
import me.wehrfritz.equilibrium.ui.layout.LayoutEditMenu
import me.wehrfritz.equilibrium.ui.layout.CommandGroup
import me.wehrfritz.equilibrium.ui.layout.RemoteLayout

/** Ported from `Scenes/SceneDetailView.swift`: the scene's control layout, plus the start/stop and macros toolbar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SceneDetailScreen(
    initial: Scene,
    onBack: () -> Unit,
    onEdit: ((Scene) -> Unit)?,
    onError: (String) -> Unit,
    allowsEditing: Boolean = true,
    onOpenTool: (SceneTool, Scene) -> Unit = { _, _ -> },
) {
    val session = LocalEquilibriumSession.current
    val scope = rememberCoroutineScope()
    val status by session.currentSceneStatus.collectAsState()
    var scene by remember(initial.id) { mutableStateOf(initial) }
    var macrosMenu by remember { mutableStateOf(false) }
    var fixMenu by remember { mutableStateOf(false) }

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

    fun sendCommand(id: Int) = run({ session.sendCommand(id) }, "Couldn't send command")

    fun send(macro: Macro) {
        val id = macro.id ?: return onError("${macro.name ?: "Macro"} has no id")
        run({ session.sendMacro(id) }, "Couldn't run macro")
    }

    val isCurrent = status?.currentScene?.id == scene.id
    val transitioning =
        status?.sceneStatus == SceneStatus.STARTING || status?.sceneStatus == SceneStatus.STOPPING
    val macros = scene.macros ?: emptyList()
    val fixes = scene.startMacro?.commands.orEmpty().mapNotNull { command ->
        val id = command.id ?: return@mapNotNull null
        if (command.commandGroup != CommandGroupType.POWER && command.commandGroup != CommandGroupType.INPUT) return@mapNotNull null
        Triple(command.name, scene.devices.orEmpty().firstOrNull { it.id == command.deviceId }?.name, id)
    }

    val editor = remember(initial.id) { session.sceneLayoutEditor(requireNotNull(initial.id)) }
    val saved by editor.saved.collectAsState()
    val editing = editor.draft.collectAsState().value != null

    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = editing,
        onBackCompleted = editor::cancel,
    )

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(if (editing) "Edit layout" else scene.name ?: "Scene") },
                navigationIcon = {
                    if (editing) {
                        IconButton(onClick = editor::cancel) { Icon(Icons.Filled.Close, contentDescription = "Cancel") }
                    } else {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    if (editing) {
                        LayoutEditActions(
                            isDefault = saved?.isDefault ?: true,
                            onReset = { run({ editor.reset() }, "Couldn't reset layout") },
                            onSave = { run({ editor.save() }, "Couldn't save layout") },
                        )
                    } else {
                        if (allowsEditing) {
                            LayoutEditMenu(
                                detailsLabel = "Edit scene",
                                onEditLayout = { run({ editor.startEditing() }, "Couldn't start editing") },
                                onEditDetails = onEdit?.let { edit -> { edit(scene) } },
                                extraItems = LocalSceneTools.current.map { tool -> tool.label to { onOpenTool(tool, scene) } },
                            )
                        }
                        if (isCurrent && fixes.isNotEmpty()) {
                            IconButton(onClick = { fixMenu = true }) {
                                Icon(Icons.Filled.Build, contentDescription = "Fix")
                            }
                            DropdownMenu(expanded = fixMenu, onDismissRequest = { fixMenu = false }) {
                                fixes.forEach { (title, device, id) ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(title)
                                                if (device != null) {
                                                    Text(device, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        },
                                        onClick = { fixMenu = false; sendCommand(id) },
                                    )
                                }
                            }
                        }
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
                    }
                },
            )
        },
    ) { insets ->
        RemoteLayout(
            editor = editor,
            commandGroups = scene.devices.orEmpty().map { CommandGroup(it.name, it.commands.orEmpty()) },
            onCommand = ::sendCommand,
            onError = onError,
            modifier = Modifier.padding(insets),
        )
    }
}
