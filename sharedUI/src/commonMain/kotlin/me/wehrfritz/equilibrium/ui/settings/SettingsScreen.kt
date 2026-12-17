package me.wehrfritz.equilibrium.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Webhook
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.CancellationException
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession
import me.wehrfritz.equilibrium.ui.hub.DiscoverHubsScreen

private sealed interface SettingsRoute {
    data object Menu : SettingsRoute
    data object Hubs : SettingsRoute
    data object AddHub : SettingsRoute
    data object Bluetooth : SettingsRoute
    data object Images : SettingsRoute
    data object Commands : SettingsRoute
    data object Macros : SettingsRoute
    data object Webhooks : SettingsRoute
}

@Composable
fun SettingsScreen(onError: (String) -> Unit) {
    val backStack: SnapshotStateList<SettingsRoute> =
        remember { listOf<SettingsRoute>(SettingsRoute.Menu).toMutableStateList() }

    fun push(route: SettingsRoute) { backStack.add(route) }
    fun pop() { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }

    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = backStack.size > 1,
        onBackCompleted = ::pop,
    )

    when (backStack.last()) {
        SettingsRoute.Menu -> SettingsMenu(
            onOpenHubs = { push(SettingsRoute.Hubs) },
            onOpenIcons = { push(SettingsRoute.Images) },
            onOpenBluetooth = { push(SettingsRoute.Bluetooth) },
            onOpenCommands = { push(SettingsRoute.Commands) },
            onOpenMacros = { push(SettingsRoute.Macros) },
            onOpenWebhooks = { push(SettingsRoute.Webhooks) },
        )
        SettingsRoute.Hubs -> ConnectedHubsScreen(onBack = ::pop, onAddHub = { push(SettingsRoute.AddHub) })
        SettingsRoute.AddHub -> DiscoverHubsScreen(onConnected = ::pop)
        SettingsRoute.Images -> IconListScreen(onBack = ::pop, onError = onError)
        SettingsRoute.Bluetooth -> BluetoothDevicesScreen(onBack = ::pop, onError = onError)
        SettingsRoute.Commands -> CommandListScreen(onBack = ::pop, onError = onError)
        SettingsRoute.Macros -> MacroListScreen(onBack = ::pop, onError = onError)
        SettingsRoute.Webhooks -> WebhookListScreen(onBack = ::pop, onError = onError)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsMenu(
    onOpenHubs: () -> Unit,
    onOpenIcons: () -> Unit,
    onOpenBluetooth: () -> Unit,
    onOpenCommands: () -> Unit,
    onOpenMacros: () -> Unit,
    onOpenWebhooks: () -> Unit,
) {
    val session = LocalEquilibriumSession.current
    val currentHub by session.currentHub.collectAsState()
    val webhooksEnabled by produceState(false, currentHub) {
        value = try { session.webhooksEnabled() } catch (e: CancellationException) { throw e } catch (_: Exception) { false }
    }
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = { TopAppBar(title = { Text("Settings") }) },
    ) { insets ->
        Column(Modifier.fillMaxSize().padding(insets)) {
            MenuRow("Connected Hubs", Icons.Filled.Dns, onClick = onOpenHubs)
            HorizontalDivider()
            MenuRow("Icons", Icons.Filled.Image, onClick = onOpenIcons)
            MenuRow("Bluetooth Devices", Icons.Filled.Bluetooth, onClick = onOpenBluetooth)
            MenuRow("Commands", Icons.Filled.Terminal, onClick = onOpenCommands)
            MenuRow("Macros", Icons.Filled.Bolt, onClick = onOpenMacros)
            if (webhooksEnabled) MenuRow("Webhooks", Icons.Filled.Webhook, onClick = onOpenWebhooks)
            HorizontalDivider()
            InvertImagesRow()
        }
    }
}

@Composable
private fun MenuRow(label: String, icon: ImageVector, onClick: (() -> Unit)? = null) {
    val enabled = onClick != null
    ListItem(
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
        headlineContent = {
            Text(label, color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
        },
        supportingContent = if (enabled) null else ({ Text("Coming soon") }),
        leadingContent = {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        },
        trailingContent = if (enabled) ({
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }) else null,
    )
}

@Composable
private fun InvertImagesRow() {
    val settings = LocalEquilibriumSession.current.settings
    val invert by settings.invertImagesInDarkMode.collectAsState()
    ListItem(
        headlineContent = { Text("Invert Images in Dark Mode") },
        supportingContent = {
            Text(
                "Inverts all images for scenes and devices while in dark mode " +
                    "(especially useful for black & white icons).",
            )
        },
        trailingContent = { Switch(checked = invert, onCheckedChange = settings::setInvertImagesInDarkMode) },
    )
}
