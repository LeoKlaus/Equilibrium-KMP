package me.wehrfritz.equilibrium.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.CancellationException
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import me.wehrfritz.equilibrium.api.Command
import me.wehrfritz.equilibrium.api.CommandGroupType
import me.wehrfritz.equilibrium.api.RemoteButton
import me.wehrfritz.equilibrium.api.Device
import me.wehrfritz.equilibrium.api.displayName
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession
import me.wehrfritz.equilibrium.ui.components.CommandButtonIcon
import me.wehrfritz.equilibrium.ui.devices.CreateCommandScreen
import me.wehrfritz.equilibrium.ui.devices.DeviceCommandAssistant

@Composable
fun CommandListScreen(onBack: () -> Unit, onError: (String) -> Unit) {
    val session = LocalEquilibriumSession.current
    CommandList(
        title = "Commands",
        load = session::loadCommands,
        subtitle = { "${it.device?.name ?: "No device"} - ${it.commandGroup.displayName}" },
        pickDeviceToAdd = true,
        onBack = onBack,
        onError = onError,
    )
}

@Composable
fun CommandList(
    title: String,
    load: suspend () -> List<Command>,
    subtitle: (Command) -> String?,
    addFor: Device? = null,
    pickDeviceToAdd: Boolean = false,
    onBack: () -> Unit,
    onError: (String) -> Unit,
) {
    val session = LocalEquilibriumSession.current
    var editing by remember { mutableStateOf<Command?>(null) }
    var reloads by remember { mutableStateOf(0) }

    var creating by remember { mutableStateOf(false) }
    var assistantFor by remember { mutableStateOf<Device?>(null) }
    var devices by remember { mutableStateOf<List<Device>>(emptyList()) }
    var deviceMenu by remember { mutableStateOf(false) }

    LaunchedEffect(pickDeviceToAdd) {
        if (!pickDeviceToAdd) return@LaunchedEffect
        try {
            devices = session.loadDevices()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    if (creating) {
        CreateCommandScreen(
            device = null,
            group = CommandGroupType.OTHER,
            button = RemoteButton.OTHER,
            chooseTarget = true,
            onBack = { creating = false },
            onSaved = { creating = false; reloads++ },
            onError = onError,
        )
        return
    }

    val assistantDevice = assistantFor
    if (assistantDevice != null) {
        DeviceCommandAssistant(
            initial = assistantDevice,
            onDone = { assistantFor = null; reloads++ },
            onError = onError,
        )
        return
    }

    val command = editing
    if (command != null) {
        CreateCommandScreen(
            device = command.device,
            group = command.commandGroup,
            button = command.button,
            existing = command,
            onBack = { editing = null },
            onSaved = { editing = null; reloads++ },
            onError = onError,
        )
        return
    }

    ManagedListScreen(
        title = title,
        noun = "command",
        executeLabel = "Send",
        load = load,
        itemId = { it.id },
        itemName = { it.name },
        itemSubtitle = subtitle,
        onExecute = session::sendCommand,
        onEdit = { editing = it },
        onDelete = session::deleteCommand,
        reloadKey = reloads,
        leading = { CommandButtonIcon(it.button) },
        topBarActions = {
            if (addFor != null) {
                IconButton(onClick = { assistantFor = addFor }) { Icon(Icons.Filled.Add, contentDescription = "Add commands") }
            } else if (pickDeviceToAdd) {
                IconButton(onClick = { deviceMenu = true }) { Icon(Icons.Filled.Add, contentDescription = "Add commands") }
                DropdownMenu(expanded = deviceMenu, onDismissRequest = { deviceMenu = false }) {
                    DropdownMenuItem(text = { Text("New command") }, onClick = { deviceMenu = false; creating = true })
                    HorizontalDivider()
                    Text("Add commands to", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                    devices.forEach { device ->
                        DropdownMenuItem(
                            text = { Text(device.name) },
                            onClick = { deviceMenu = false; assistantFor = device },
                        )
                    }
                }
            }
        },
        onBack = onBack,
        onError = onError,
    )
}
