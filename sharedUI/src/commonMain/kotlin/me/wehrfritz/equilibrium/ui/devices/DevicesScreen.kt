package me.wehrfritz.equilibrium.ui.devices

import androidx.compose.foundation.ExperimentalFoundationApi
import me.wehrfritz.equilibrium.ui.components.contextMenuClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.wehrfritz.equilibrium.api.Device
import me.wehrfritz.equilibrium.api.RemoteButton
import me.wehrfritz.equilibrium.api.commandId
import me.wehrfritz.equilibrium.api.displayName
import me.wehrfritz.equilibrium.ui.settings.CommandList
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession
import me.wehrfritz.equilibrium.ui.components.DeleteConfirmDialog

private sealed interface DevicesRoute {
    data object List : DevicesRoute
    data class Detail(val device: Device) : DevicesRoute
    data class Edit(val device: Device) : DevicesRoute
    data object Create : DevicesRoute
    data class Assistant(val device: Device) : DevicesRoute
    data class Commands(val device: Device) : DevicesRoute
}

/**
 * Ported from `Devices/DevicesView.swift` plus its navigation targets. Hosts a small
 * back stack: list → detail / create / edit.
 */
@Composable
fun DevicesScreen(onError: (String) -> Unit) {
    val backStack: SnapshotStateList<DevicesRoute> =
        remember { listOf<DevicesRoute>(DevicesRoute.List).toMutableStateList() }

    fun push(route: DevicesRoute) { backStack.add(route) }
    fun pop() { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }

    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = backStack.size > 1,
        onBackCompleted = ::pop,
    )

    when (val route = backStack.last()) {
        DevicesRoute.List -> DevicesList(
            onOpen = { push(DevicesRoute.Detail(it)) },
            onEdit = { push(DevicesRoute.Edit(it)) },
            onCreate = { push(DevicesRoute.Create) },
            onError = onError,
        )
        is DevicesRoute.Detail -> DeviceDetailScreen(
            initial = route.device,
            onBack = ::pop,
            onEdit = { push(DevicesRoute.Edit(it)) },
            onCommands = { push(DevicesRoute.Commands(it)) },
            onError = onError,
        )
        is DevicesRoute.Commands -> {
            val session = LocalEquilibriumSession.current
            CommandList(
                title = "${route.device.name} Commands",
                load = { route.device.id?.let { session.loadDevice(it).commands } ?: emptyList() },
                subtitle = { it.commandGroup.displayName },
                addFor = route.device,
                onBack = ::pop,
                onError = onError,
            )
        }
        is DevicesRoute.Edit -> CreateDeviceScreen(
            existing = route.device,
            onBack = ::pop,
            onSaved = { pop() },
            onError = onError,
        )
        DevicesRoute.Create -> CreateDeviceScreen(
            existing = null,
            onBack = ::pop,
            // The created device is already on the hub, so the assistant replaces the form rather than sitting on top of it.
            onSaved = { created -> pop(); push(DevicesRoute.Assistant(created)) },
            onError = onError,
        )
        is DevicesRoute.Assistant -> DeviceCommandAssistant(initial = route.device, onDone = ::pop, onError = onError)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun DevicesList(
    onOpen: (Device) -> Unit,
    onEdit: (Device) -> Unit,
    onCreate: () -> Unit,
    onError: (String) -> Unit,
) {
    val session = LocalEquilibriumSession.current
    val scope = rememberCoroutineScope()
    val devices by session.devices.collectAsState()
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Device?>(null) }

    suspend fun refresh() {
        loading = true
        try {
            session.loadDevices()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError("Couldn't load devices: ${e.message ?: e::class.simpleName}")
        } finally {
            loading = false
        }
    }

    LaunchedEffect(session) { refresh() }

    fun sendCommand(id: Int) {
        scope.launch {
            try {
                session.sendCommand(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError("Couldn't send command: ${e.message ?: e::class.simpleName}")
            }
        }
    }

    fun delete(device: Device) {
        val id = device.id
        if (id == null) { onError("${device.name} has no ID"); return }
        scope.launch {
            try {
                session.deleteDevice(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError("Couldn't delete device: ${e.message ?: e::class.simpleName}")
            }
        }
    }

    pendingDelete?.let { device ->
        DeleteConfirmDialog(
            name = device.name,
            onConfirm = { pendingDelete = null; delete(device) },
            onDismiss = { pendingDelete = null },
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = { TopAppBar(title = { Text("Devices") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreate,
                text = { Text("Add Device") },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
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
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 8.dp),
            ) {
                if (devices.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            if (loading) {
                                CircularProgressIndicator()
                            } else {
                                TextButton(onClick = onCreate) { Text("No devices found. Create one now?") }
                            }
                        }
                    }
                }

                items(devices, key = { it.id ?: it.hashCode() }) { device ->
                    DeviceRow(
                        device = device,
                        onOpen = { onOpen(device) },
                        onCommand = ::sendCommand,
                        onEdit = { onEdit(device) },
                        onDelete = { pendingDelete = device },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DeviceRow(
    device: Device,
    onOpen: () -> Unit,
    onCommand: (Int) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val toggleId = device.commandId(RemoteButton.POWER_TOGGLE)
    val onId = device.commandId(RemoteButton.POWER_ON)
    val offId = device.commandId(RemoteButton.POWER_OFF)

    Box {
        Box(
            Modifier
                .fillMaxWidth()
                .contextMenuClickable(onClick = onOpen, onMenu = { menuOpen = true })
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            DeviceListItem(device)
        }

        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            if (toggleId != null) {
                PowerItem("Toggle Power") { menuOpen = false; onCommand(toggleId) }
            }
            if (onId != null) {
                PowerItem("Turn On") { menuOpen = false; onCommand(onId) }
            }
            if (offId != null) {
                PowerItem("Turn Off") { menuOpen = false; onCommand(offId) }
            }
            DropdownMenuItem(
                text = { Text("Edit ${device.name}") },
                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                onClick = { menuOpen = false; onEdit() },
            )
            DropdownMenuItem(
                text = { Text("Delete ${device.name}", color = MaterialTheme.colorScheme.error) },
                leadingIcon = {
                    Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                },
                onClick = { menuOpen = false; onDelete() },
            )
        }
    }
}

@Composable
private fun PowerItem(text: String, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text) },
        leadingIcon = { Icon(Icons.Filled.PowerSettingsNew, contentDescription = null) },
        onClick = onClick,
    )
}
