package me.wehrfritz.equilibrium.ui.devices

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PowerSettingsNew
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.wehrfritz.equilibrium.api.Device
import me.wehrfritz.equilibrium.api.Macro
import me.wehrfritz.equilibrium.api.powerOffCommandId
import me.wehrfritz.equilibrium.api.powerOnCommandId
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession
import me.wehrfritz.equilibrium.ui.layout.CommandGroup
import me.wehrfritz.equilibrium.ui.layout.LayoutEditActions
import me.wehrfritz.equilibrium.ui.layout.LayoutEditMenu
import me.wehrfritz.equilibrium.ui.layout.RemoteLayout

/** Ported from `Devices/DeviceDetailView.swift`: the device's control layout, plus the power and macros toolbar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceDetailScreen(
    initial: Device,
    onBack: () -> Unit,
    onEdit: (Device) -> Unit,
    onCommands: (Device) -> Unit,
    onError: (String) -> Unit,
) {
    val session = LocalEquilibriumSession.current
    val scope = rememberCoroutineScope()
    val status by session.currentSceneStatus.collectAsState()
    var device by remember(initial.id) { mutableStateOf(initial) }
    var macrosMenu by remember { mutableStateOf(false) }

    LaunchedEffect(initial.id) {
        val id = initial.id ?: run { onError("${initial.name} has no id"); return@LaunchedEffect }
        try {
            device = session.device(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError("Couldn't load device: ${e.message ?: e::class.simpleName}")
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

    fun sendCommand(id: Int) = run({ session.sendCommand(id) }, "Couldn't send command")

    fun send(macro: Macro) {
        val id = macro.id ?: return onError("${macro.name ?: "Macro"} has no id")
        run({ session.sendMacro(id) }, "Couldn't run macro")
    }

    val macros = device.macros ?: emptyList()
    val commands = device.commands ?: emptyList()
    val powered = session.isPowered(device, status)
    val powerOffId = device.powerOffCommandId
    val powerOnId = device.powerOnCommandId

    val editor = remember(initial.id) { session.deviceLayoutEditor(requireNotNull(initial.id)) }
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
                title = { Text(if (editing) "Edit layout" else device.name) },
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
                        LayoutEditMenu(
                            detailsLabel = "Edit device",
                            onEditLayout = { run({ editor.startEditing() }, "Couldn't start editing") },
                            onEditDetails = { onEdit(device) },
                            onShowCommands = { onCommands(device) },
                        )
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
                        if (powered && powerOffId != null) {
                            IconButton(onClick = { sendCommand(powerOffId) }) {
                                Icon(
                                    Icons.Filled.PowerSettingsNew,
                                    contentDescription = "Turn ${device.name} off",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        } else if (powerOnId != null) {
                            IconButton(onClick = { sendCommand(powerOnId) }) {
                                Icon(
                                    Icons.Filled.PowerSettingsNew,
                                    contentDescription = "Turn ${device.name} on",
                                    tint = Color(0xFF34C759),
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { insets ->
        RemoteLayout(
            editor = editor,
            commandGroups = listOf(CommandGroup(device.name, commands)),
            onCommand = ::sendCommand,
            onError = onError,
            modifier = Modifier.padding(insets),
        )
    }
}
