package me.wehrfritz.equilibrium.ui.settings

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.systemBarsPadding
import kotlinx.coroutines.CancellationException
import me.wehrfritz.equilibrium.api.BleDevice
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession
import me.wehrfritz.equilibrium.ui.components.ValueRow

/**
 * A "Device" row for choosing the bluetooth device that controls a device or scene. Shows the chosen
 * device's name where the hub knows it, else its address.
 */
@Composable
fun BluetoothDeviceField(address: String?, onChange: (String?) -> Unit, onError: (String) -> Unit) {
    val session = LocalEquilibriumSession.current
    var devices by remember { mutableStateOf<List<BleDevice>>(emptyList()) }
    var picking by remember { mutableStateOf(false) }

    LaunchedEffect(session, picking) {
        if (picking) return@LaunchedEffect
        devices = try {
            session.loadBleDevices()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    val match = devices.firstOrNull { it.address == address }
    ValueRow("Device", match?.name?.ifBlank { null } ?: address ?: "None") { picking = true }

    if (picking) {
        Dialog(onDismissRequest = { picking = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxSize()) {
                Column(Modifier.systemBarsPadding()) {
                    BluetoothDevicesScreen(
                        onBack = { picking = false },
                        onError = onError,
                        selected = address,
                        onPick = { picked ->
                            onChange(picked)
                            picking = false
                        },
                    )
                }
            }
        }
    }
}
