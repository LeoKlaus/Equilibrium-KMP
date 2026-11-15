package me.wehrfritz.equilibrium.ui.devices

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.PowerSettingsNew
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.wehrfritz.equilibrium.api.Device
import me.wehrfritz.equilibrium.api.Macro
import me.wehrfritz.equilibrium.api.powerOffCommandId
import me.wehrfritz.equilibrium.api.powerOnCommandId
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession

/**
 * Ported (scaled back) from `Devices/DeviceDetailView.swift`. The paged control-pad
 * `TabView` arrives with the command port; for now this lists the device's commands
 * (tap to send) and macros, with the power and macros toolbar actions ported as-is.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceDetailScreen(
    initial: Device,
    onBack: () -> Unit,
    onEdit: (Device) -> Unit,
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

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(device.name) },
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
                },
            )
        },
    ) { insets ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(insets),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { SectionHeader("Commands") }
            if (commands.isEmpty()) {
                item { Text("No commands", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(commands, key = { it.id ?: it.hashCode() }) { command ->
                    TextButton(
                        onClick = { command.id?.let(::sendCommand) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(command.name, modifier = Modifier.fillMaxWidth()) }
                }
            }

            if (macros.isNotEmpty()) {
                item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
                item { SectionHeader("Macros") }
                items(macros, key = { it.id ?: it.hashCode() }) { macro ->
                    TextButton(onClick = { send(macro) }, modifier = Modifier.fillMaxWidth()) {
                        Text(macro.name ?: "Unnamed Macro", modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
            item {
                Text(
                    "Remote control-pads for this device arrive with the command port.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item { TextButton(onClick = { onEdit(device) }) { Text("Edit device") } }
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
