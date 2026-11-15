package me.wehrfritz.equilibrium.ui.scenes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.wehrfritz.equilibrium.api.Device
import me.wehrfritz.equilibrium.api.Macro
import me.wehrfritz.equilibrium.api.Scene
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession

/**
 * Ported from `Scenes/CreateSceneView.swift`. Name, device and macro selection are
 * wired up; the image and bluetooth-device pickers are read-only until the
 * image-library / BLE-scanning ports land.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateSceneScreen(
    existing: Scene?,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onError: (String) -> Unit,
) {
    val session = LocalEquilibriumSession.current
    val scope = rememberCoroutineScope()
    val isEdit = existing != null

    var name by remember { mutableStateOf(existing?.name ?: "") }
    var startMacro by remember { mutableStateOf(existing?.startMacro) }
    var stopMacro by remember { mutableStateOf(existing?.stopMacro) }
    val devices: SnapshotStateList<Device> = remember { (existing?.devices ?: emptyList()).toMutableStateList() }
    val assignedMacros: SnapshotStateList<Macro> = remember { (existing?.macros ?: emptyList()).toMutableStateList() }

    var allMacros by remember { mutableStateOf<List<Macro>>(emptyList()) }
    var allDevices by remember { mutableStateOf<List<Device>>(emptyList()) }
    var saving by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<Dialog?>(null) }

    LaunchedEffect(session) {
        try {
            allMacros = session.loadMacros()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError("Couldn't load macros: ${e.message ?: e::class.simpleName}")
        }
        try {
            allDevices = session.loadDevices()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError("Couldn't load devices: ${e.message ?: e::class.simpleName}")
        }
    }

    fun save() {
        saving = true
        val scene = Scene(
            id = existing?.id,
            name = name,
            imageId = existing?.imageId ?: existing?.image?.id,
            bluetoothAddress = existing?.bluetoothAddress,
            deviceIds = devices.mapNotNull { it.id },
            startMacroId = startMacro?.id,
            stopMacroId = stopMacro?.id,
            macroIds = assignedMacros.mapNotNull { it.id },
        )
        scope.launch {
            try {
                if (isEdit) session.updateScene(scene) else session.createScene(scene)
                onSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError("Couldn't save scene: ${e.message ?: e::class.simpleName}")
            } finally {
                saving = false
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "Edit Scene" else "New Scene") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel")
                    }
                },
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
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            SectionLabel("Image")
            ValueRow("Image", existing?.image?.filename ?: "None", enabled = false)

            SectionLabel("Bluetooth Device")
            ValueRow("Device", existing?.bluetoothAddress ?: "None", enabled = false)
            Caption("If this device can be controlled with a bluetooth keyboard (like an Apple TV), Equilibrium can connect to it that way.")

            SectionLabel("Start/Stop Macros")
            ValueRow("Start Macro", startMacro?.name ?: "None") { dialog = Dialog.StartMacro }
            ValueRow("Stop Macro", stopMacro?.name ?: "None") { dialog = Dialog.StopMacro }
            Caption("These macros run every time the scene is started or stopped.")

            SectionLabel("Devices")
            ValueRow("Devices", summary(devices.map { it.name })) { dialog = Dialog.Devices }
            Caption("Devices used by the start/stop macros are added automatically; you can add more here.")

            SectionLabel("Other Macros")
            ValueRow("Macros", summary(assignedMacros.map { it.name ?: "Unnamed Macro" })) { dialog = Dialog.Macros }
            Caption("These macros are available as shortcuts for this scene.")

            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            Button(onClick = ::save, enabled = !saving, modifier = Modifier.fillMaxWidth()) {
                if (saving) {
                    CircularProgressIndicator(Modifier.padding(end = 8.dp).size(18.dp), strokeWidth = 2.dp)
                    Text("Saving scene…")
                } else {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.padding(end = 8.dp).size(18.dp))
                    Text(if (isEdit) "Save Changes" else "Save Scene")
                }
            }
        }
    }

    when (dialog) {
        Dialog.StartMacro -> SingleSelectDialog(
            title = "Start Macro",
            options = allMacros,
            selected = startMacro,
            label = { it.name ?: "Unnamed Macro" },
            onPick = { startMacro = it; dialog = null },
            onDismiss = { dialog = null },
        )
        Dialog.StopMacro -> SingleSelectDialog(
            title = "Stop Macro",
            options = allMacros,
            selected = stopMacro,
            label = { it.name ?: "Unnamed Macro" },
            onPick = { stopMacro = it; dialog = null },
            onDismiss = { dialog = null },
        )
        Dialog.Devices -> MultiSelectDialog(
            title = "Devices",
            options = allDevices,
            selected = devices,
            label = { it.name },
            onDismiss = { dialog = null },
        )
        Dialog.Macros -> MultiSelectDialog(
            title = "Macros",
            options = allMacros,
            selected = assignedMacros,
            label = { it.name ?: "Unnamed Macro" },
            onDismiss = { dialog = null },
        )
        null -> Unit
    }
}

private enum class Dialog { StartMacro, StopMacro, Devices, Macros }

private fun summary(names: List<String>): String = when (names.size) {
    0 -> "None"
    1 -> names.first()
    else -> names.size.toString()
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun Caption(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ValueRow(label: String, value: String, enabled: Boolean = true, onClick: (() -> Unit)? = null) {
    val interactive = enabled && onClick != null
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (interactive) it.clickable(onClick = onClick!!) else it }
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (interactive) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun <T> SingleSelectDialog(
    title: String,
    options: List<T>,
    selected: T?,
    label: (T) -> String,
    onPick: (T?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OptionRow("None", selected == null) { onPick(null) }
                options.forEach { option ->
                    OptionRow(label(option), option == selected) { onPick(option) }
                }
            }
        },
    )
}

@Composable
private fun OptionRow(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().selectable(selected = selected, onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(text, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun <T> MultiSelectDialog(
    title: String,
    options: List<T>,
    selected: SnapshotStateList<T>,
    label: (T) -> String,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (options.isEmpty()) Text("Nothing available")
                options.forEach { option ->
                    val checked = selected.contains(option)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = checked,
                                onValueChange = { on -> if (on) selected.add(option) else selected.remove(option) },
                            )
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = checked, onCheckedChange = null)
                        Text(label(option), modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        },
    )
}
