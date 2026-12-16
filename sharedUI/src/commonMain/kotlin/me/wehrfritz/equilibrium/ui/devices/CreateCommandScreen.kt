package me.wehrfritz.equilibrium.ui.devices

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.toMutableStateList
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.wehrfritz.equilibrium.api.BluetoothMediaKey
import me.wehrfritz.equilibrium.api.Command
import me.wehrfritz.equilibrium.api.buttons
import me.wehrfritz.equilibrium.api.commandGroupDisplayOrder
import me.wehrfritz.equilibrium.api.CommandDraft
import me.wehrfritz.equilibrium.api.CommandType
import me.wehrfritz.equilibrium.api.CommonBluetoothKey
import me.wehrfritz.equilibrium.api.CustomHeader
import me.wehrfritz.equilibrium.api.Device
import me.wehrfritz.equilibrium.api.HttpMethod
import me.wehrfritz.equilibrium.api.IntegrationAction
import me.wehrfritz.equilibrium.api.IrResponse
import me.wehrfritz.equilibrium.api.isFailure
import me.wehrfritz.equilibrium.api.isRecording
import me.wehrfritz.equilibrium.api.message
import me.wehrfritz.equilibrium.api.CommandGroupType
import me.wehrfritz.equilibrium.api.RemoteButton
import me.wehrfritz.equilibrium.api.displayName
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession
import me.wehrfritz.equilibrium.ui.components.Caption
import me.wehrfritz.equilibrium.ui.components.OptionRow
import me.wehrfritz.equilibrium.ui.components.SectionLabel
import me.wehrfritz.equilibrium.ui.components.ValueRow

private val creatableTypes = listOf(CommandType.IR, CommandType.BLUETOOTH, CommandType.NETWORK, CommandType.INTEGRATION)

private val CommandType.label: String
    get() = when (this) {
        CommandType.IR -> "Infrared"
        CommandType.BLUETOOTH -> "Bluetooth"
        CommandType.NETWORK -> "Network request"
        CommandType.SCRIPT -> "Script"
        CommandType.INTEGRATION -> "Integration"
    }

private val IntegrationAction.label: String
    get() = when (this) {
        IntegrationAction.TOGGLE_LIGHT -> "Toggle Light"
        IntegrationAction.BRIGHTNESS_UP -> "Brightness Up"
        IntegrationAction.BRIGHTNESS_DOWN -> "Brightness Down"
    }

/**
 * Ported from `Commands/CreateCommandView.swift` and `EditCommandView.swift`. Without [existing] it creates a
 * command for one [button] of [device]; the device, group and button are fixed by where the form is opened
 * from, so only the name and the type-specific settings are asked for. Infrared commands are recorded from the
 * original remote instead of saved. With [existing] it edits that command: the device, group and button can be
 * changed too, but not the type, and an infrared command keeps its recorded signal.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateCommandScreen(
    device: Device?,
    group: CommandGroupType,
    button: RemoteButton,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onError: (String) -> Unit,
    existing: Command? = null,
    chooseTarget: Boolean = false,
) {
    val session = LocalEquilibriumSession.current
    val scope = rememberCoroutineScope()
    val isEdit = existing != null
    val targetEditable = isEdit || chooseTarget
    val initial = remember { existing?.let(CommandDraft::from) ?: CommandDraft(device?.id, group, button) }
    var devices by remember { mutableStateOf(listOfNotNull(device)) }

    LaunchedEffect(targetEditable) {
        if (!targetEditable) return@LaunchedEffect
        try {
            devices = session.loadDevices()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    var deviceId by remember { mutableStateOf(initial.deviceId) }
    var group by remember { mutableStateOf(initial.group) }
    var button by remember { mutableStateOf(initial.button) }
    var name by remember { mutableStateOf(initial.name) }
    var type by remember { mutableStateOf(initial.type) }
    var btKeyIsMedia by remember { mutableStateOf(initial.btKeyIsMedia) }
    var btKey by remember { mutableStateOf(initial.btKey) }
    var btMediaKey by remember { mutableStateOf(initial.btMediaKey) }
    var btCustomKey by remember { mutableStateOf(initial.btCustomKey) }
    var host by remember { mutableStateOf(initial.host) }
    var method by remember { mutableStateOf(initial.method) }
    var body by remember { mutableStateOf(initial.body) }
    val headers = remember { initial.headers.toMutableStateList() }
    var integrationAction by remember { mutableStateOf(initial.integrationAction) }
    var integrationEntity by remember { mutableStateOf(initial.integrationEntity) }
    val selectedDevice = devices.firstOrNull { it.id == deviceId }
    var saving by remember { mutableStateOf(false) }
    var irResponse by remember { mutableStateOf<IrResponse?>(null) }
    var recording by remember { mutableStateOf<Job?>(null) }

    val draft = CommandDraft(deviceId, group, button).also {
        it.id = existing?.id
        it.name = name
        it.type = type
        it.btKeyIsMedia = btKeyIsMedia
        it.btKey = btKey
        it.btMediaKey = btMediaKey
        it.btCustomKey = btCustomKey
        it.host = host
        it.method = method
        it.body = body
        it.headers = headers.toList()
        it.integrationAction = integrationAction
        it.integrationEntity = integrationEntity
    }

    fun save() {
        saving = true
        scope.launch {
            try {
                if (isEdit) session.updateCommand(draft.toCommand()) else session.createCommand(draft.toCommand())
                onSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError("Couldn't save command: ${e.message ?: e::class.simpleName}")
            } finally {
                saving = false
            }
        }
    }

    fun record() {
        irResponse = null
        recording = scope.launch {
            try {
                session.recordIrCommand(draft.toCommand()) { response ->
                    irResponse = response
                    if (response == IrResponse.DONE) {
                        scope.launch {
                            delay(1000)
                            onSaved()
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError("Couldn't record command: ${e.message ?: e::class.simpleName}")
            } finally {
                recording = null
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "Edit Command" else "New Command") },
                navigationIcon = { IconButton(onClick = { recording?.cancel(); onBack() }) { Icon(Icons.Filled.Close, "Cancel") } },
            )
        },
    ) { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                placeholder = { Text(button.displayName) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (targetEditable) {
                ChoiceRow("Device", deviceId, listOf<Int?>(null) + devices.map { it.id }, { id -> devices.firstOrNull { it.id == id }?.name ?: "None" }) { deviceId = it }
                ChoiceRow("Command group", group, commandGroupDisplayOrder, { it.displayName }) {
                    group = it
                    if (button !in it.buttons) button = it.buttons.first()
                }
                ChoiceRow("Button", button, group.buttons.let { if (button in it) it else it + button }, { it.displayName }) { button = it }
            } else {
                ValueRow("Device", device?.name ?: "None", enabled = false)
                ValueRow("Command group", group.displayName, enabled = false)
                ValueRow("Button", button.displayName, enabled = false)
            }
            Caption("Setting the correct button allows Equilibrium to automatically suggest key maps for scenes.")

            if (isEdit) ValueRow("Type", type.label, enabled = false)
            else ChoiceRow("Type", type, creatableTypes, { it.label }) { type = it }

            when (type) {
                CommandType.BLUETOOTH -> {
                    SectionLabel("Bluetooth Command")
                    ChoiceRow("Type", btKeyIsMedia, listOf(false, true), { if (it) "Media Key" else "Regular Key" }) { btKeyIsMedia = it }
                    if (btKeyIsMedia) {
                        ChoiceRow("Media Key", btMediaKey, BluetoothMediaKey.entries, { it.displayName }) { btMediaKey = it }
                    } else {
                        ChoiceRow("Key", btKey, CommonBluetoothKey.entries, { it.displayName }) { btKey = it }
                        if (btKey == CommonBluetoothKey.OTHER) {
                            OutlinedTextField(
                                value = btCustomKey,
                                onValueChange = { btCustomKey = it },
                                label = { Text("KEY_CODE") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    if ((selectedDevice ?: device)?.bluetoothAddress.isNullOrEmpty()) {
                        Text(
                            "This device has no associated Bluetooth address! You can still create this command, but you might need to configure the connection for it to work.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                CommandType.NETWORK -> {
                    SectionLabel("Network Command")
                    OutlinedTextField(
                        value = host,
                        onValueChange = { host = it },
                        label = { Text("Host") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ChoiceRow("Method", method, HttpMethod.entries, { it.name }) { method = it }
                    if (draft.usesBody) {
                        OutlinedTextField(
                            value = body,
                            onValueChange = { body = it },
                            label = { Text("Body") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    SectionLabel("Headers")
                    headers.forEachIndexed { index, header ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = header.header,
                                onValueChange = { headers[index] = header.copy(header = it) },
                                label = { Text("Header") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = header.value,
                                onValueChange = { headers[index] = header.copy(value = it) },
                                label = { Text("Value") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { headers.removeAt(index) }) { Icon(Icons.Filled.Delete, "Remove header") }
                        }
                    }
                    OutlinedButton(onClick = { headers.add(CustomHeader()) }) {
                        Icon(Icons.Filled.Add, null, Modifier.padding(end = 8.dp).size(18.dp))
                        Text("Add Header")
                    }
                }

                CommandType.INTEGRATION -> {
                    SectionLabel("Integration Command")
                    ChoiceRow("Action", integrationAction, IntegrationAction.entries, { it.label }) { integrationAction = it }
                    if (draft.needsEntity) {
                        OutlinedTextField(
                            value = integrationEntity,
                            onValueChange = { integrationEntity = it },
                            label = { Text("Entity") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Caption("Enter the lights full entity ID from Home Assistant (e.g. \"light.ceiling_lamp\")")
                    }
                }

                CommandType.IR -> if (!isEdit) {
                    SectionLabel("Infrared Command")
                    val response = irResponse
                    if (response != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (response.isRecording) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(
                                response.message(draft.resolvedName),
                                color = if (response.isFailure) MaterialTheme.colorScheme.error else Color.Unspecified,
                            )
                        }
                    } else if (recording != null) {
                        Text("Connecting to the hub…")
                    } else {
                        Caption("Point the original remote at the hub's infrared receiver and press the key when asked.")
                    }
                }

                CommandType.SCRIPT -> Unit
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            if (type == CommandType.IR && !isEdit) {
                val busy = recording != null
                Button(onClick = ::record, enabled = !busy && irResponse != IrResponse.DONE, modifier = Modifier.fillMaxWidth()) {
                    Text(if (irResponse?.isFailure == true) "Try Again" else "Start Recording ${draft.resolvedName}")
                }
            } else Button(onClick = ::save, enabled = !saving && draft.isValid, modifier = Modifier.fillMaxWidth()) {
                if (saving) {
                    CircularProgressIndicator(Modifier.padding(end = 8.dp).size(18.dp), strokeWidth = 2.dp)
                    Text("Saving command…")
                } else {
                    Icon(Icons.Filled.Save, null, Modifier.padding(end = 8.dp).size(18.dp))
                    Text("Save")
                }
            }
        }
    }
}

/** A row showing [value]'s label that opens a dialog to pick another of [options]. */
@Composable
internal fun <T> ChoiceRow(label: String, value: T, options: List<T>, text: (T) -> String, onPick: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ValueRow(label, text(value)) { open = true }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } },
            title = { Text(label) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    options.forEach { option ->
                        OptionRow(text(option), option == value) {
                            onPick(option)
                            open = false
                        }
                    }
                }
            },
        )
    }
}
