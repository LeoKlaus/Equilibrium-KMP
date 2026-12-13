package me.wehrfritz.equilibrium.ui.devices

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.wehrfritz.equilibrium.api.Device
import me.wehrfritz.equilibrium.api.DeviceType
import me.wehrfritz.equilibrium.api.deviceTypeDisplayOrder
import me.wehrfritz.equilibrium.api.displayName
import me.wehrfritz.equilibrium.api.examples
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession
import me.wehrfritz.equilibrium.ui.components.Caption
import me.wehrfritz.equilibrium.ui.components.ImageSymbolPicker
import me.wehrfritz.equilibrium.ui.components.OptionRow
import me.wehrfritz.equilibrium.ui.components.SectionLabel
import me.wehrfritz.equilibrium.ui.components.ValueRow
import me.wehrfritz.equilibrium.ui.settings.BluetoothDeviceField

/**
 * Ported (scaled back) from `Assistant/BasicDeviceCreationView.swift`. Name,
 * manufacturer, model, type, image and bluetooth device are editable. Saving returns to the previous screen
 * (the original continues into the `DeviceCommandAssistant`, not ported yet).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateDeviceScreen(
    existing: Device?,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onError: (String) -> Unit,
) {
    val session = LocalEquilibriumSession.current
    val scope = rememberCoroutineScope()
    val isEdit = existing != null

    var name by remember { mutableStateOf(existing?.name ?: "") }
    var manufacturer by remember { mutableStateOf(existing?.manufacturer ?: "") }
    var model by remember { mutableStateOf(existing?.model ?: "") }
    var type by remember { mutableStateOf(existing?.type ?: DeviceType.OTHER) }
    var imageId by remember { mutableStateOf(existing?.imageId ?: existing?.image?.id) }
    var symbol by remember { mutableStateOf(existing?.symbol) }
    var bluetoothAddress by remember { mutableStateOf(existing?.bluetoothAddress) }
    var saving by remember { mutableStateOf(false) }
    var pickingType by remember { mutableStateOf(false) }

    fun save() {
        saving = true
        val device = Device(
            id = existing?.id,
            name = name,
            manufacturer = manufacturer.ifEmpty { null },
            model = model.ifEmpty { null },
            type = type,
            bluetoothAddress = bluetoothAddress,
            imageId = imageId,
            symbol = symbol,
        )
        scope.launch {
            try {
                if (isEdit) session.updateDevice(device) else session.createDevice(device)
                onSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError("Couldn't save device: ${e.message ?: e::class.simpleName}")
            } finally {
                saving = false
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "Edit Device" else "New Device") },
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
            OutlinedTextField(
                value = manufacturer,
                onValueChange = { manufacturer = it },
                label = { Text("Manufacturer") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text("Model") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            ValueRow("Type", type.displayName) { pickingType = true }
            Caption("Select the type that best fits your device. This information will be used to automatically suggest key maps for your remote.")

            SectionLabel("Image or symbol")
            ImageSymbolPicker(imageId, symbol, onChange = { newImage, newSymbol -> imageId = newImage; symbol = newSymbol })

            SectionLabel("Bluetooth Device")
            BluetoothDeviceField(bluetoothAddress, onChange = { bluetoothAddress = it }, onError = onError)
            Caption("If this device can be controlled with a bluetooth keyboard (like an Apple TV), Equilibrium can connect to it that way.")

            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            Button(
                onClick = ::save,
                enabled = !saving && name.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (saving) {
                    CircularProgressIndicator(Modifier.padding(end = 8.dp).size(18.dp), strokeWidth = 2.dp)
                    Text("Saving device…")
                } else {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.padding(end = 8.dp).size(18.dp))
                    Text(if (isEdit) "Save Changes" else "Save Device")
                }
            }
        }
    }

    if (pickingType) {
        AlertDialog(
            onDismissRequest = { pickingType = false },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { pickingType = false }) { Text("Cancel") } },
            title = { Text("Type") },
            text = {
                Column {
                    deviceTypeDisplayOrder.forEach { option ->
                        OptionRow(option.displayName, option == type, supporting = option.examples) {
                            type = option
                            pickingType = false
                        }
                    }
                }
            },
        )
    }
}
