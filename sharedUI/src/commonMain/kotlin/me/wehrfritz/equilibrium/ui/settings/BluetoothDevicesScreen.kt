package me.wehrfritz.equilibrium.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.wehrfritz.equilibrium.api.BleDevice
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession

private val StatusGreen = Color(0xFF34C759)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BluetoothDevicesScreen(
    onBack: () -> Unit,
    onError: (String) -> Unit,
    selected: String? = null,
    onPick: ((String?) -> Unit)? = null,
) {
    val session = LocalEquilibriumSession.current
    val scope = rememberCoroutineScope()
    var devices by remember { mutableStateOf<List<BleDevice>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }

    fun run(failure: String, block: suspend () -> Unit) {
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

    suspend fun refresh() {
        try {
            devices = session.loadBleDevices()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError("Couldn't load bluetooth devices: ${e.message ?: e::class.simpleName}")
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) { refresh() }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(if (onPick != null) "Bluetooth Device" else "Bluetooth Devices") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { insets ->
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                scope.launch {
                    refreshing = true
                    refresh()
                    refreshing = false
                }
            },
            modifier = Modifier.fillMaxSize().padding(insets),
        ) {
            LazyColumn(Modifier.fillMaxSize()) {
                if (devices.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            if (loading) CircularProgressIndicator() else Text("No bluetooth devices connected")
                        }
                    }
                }
                if (onPick != null) {
                    item {
                        Row(
                            Modifier.fillMaxWidth().clickable { onPick(null) }.padding(horizontal = 16.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("None", style = MaterialTheme.typography.titleMedium)
                            if (selected == null) Icon(Icons.Filled.Check, "Selected", tint = MaterialTheme.colorScheme.primary)
                        }
                        HorizontalDivider()
                    }
                }
                items(devices, key = { it.address }) { device ->
                    BleDeviceRow(
                        device = device,
                        picked = if (onPick != null) device.address == selected else null,
                        onPick = onPick?.let { pick -> { pick(device.address) } },
                        onConnect = { run("Couldn't connect") { session.connectBleDevice(device.address) } },
                        onDisconnect = { run("Couldn't disconnect") { session.disconnectBleDevices() } },
                    )
                    HorizontalDivider()
                }
                item {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "To pair Equilibrium to a new bluetooth device, enable discovery here first and then " +
                                "connect to \"Equilibrium Virtual Keyboard\" from the bluetooth settings of your device. " +
                                    "If pairing doesn't start automatically, use the \"Pair devices\" button below after connecting to the hub.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        OutlinedButton(
                            onClick = { run("Couldn't enable discovery") { session.advertiseBle() } },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Enable discovery") }
                        OutlinedButton(
                            onClick = { run("Couldn't start pairing") { session.pairBle() } },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Pair devices") }
                        Text(
                            "Warning: The Bluetooth integration in Equilibrium is in the earlier stages of development. " +
                                "While connecting to paired devices and controlling them (usually) works reliably, " +
                                "pairing can take a few attempts to work.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BleDeviceRow(
    device: BleDevice,
    picked: Boolean?,
    onPick: (() -> Unit)?,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val name = device.name.ifBlank { "Unknown device" }

    Box {
        Row(
            Modifier.fillMaxWidth().clickable { if (onPick != null) onPick() else menuOpen = true }.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    device.address,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(horizontalAlignment = Alignment.End) {
                    StatusText("Connected", "Not connected", device.connected)
                    StatusText("Paired", "Not paired", device.paired)
                }
                if (picked == true) Icon(Icons.Filled.Check, "Selected", tint = MaterialTheme.colorScheme.primary)
            }
        }

        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            if (device.connected) {
                DropdownMenuItem(
                    text = { Text("Disconnect from $name") },
                    onClick = { menuOpen = false; onDisconnect() },
                )
            } else {
                DropdownMenuItem(
                    text = { Text("Connect to $name") },
                    onClick = { menuOpen = false; onConnect() },
                )
            }
        }
    }
}

@Composable
private fun StatusText(yes: String, no: String, value: Boolean) {
    Text(
        if (value) yes else no,
        style = MaterialTheme.typography.bodySmall,
        color = if (value) StatusGreen else MaterialTheme.colorScheme.error,
    )
}
