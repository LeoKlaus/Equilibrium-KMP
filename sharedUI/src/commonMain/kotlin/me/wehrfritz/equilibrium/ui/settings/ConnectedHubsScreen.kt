package me.wehrfritz.equilibrium.ui.settings

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.wehrfritz.equilibrium.hub.DiscoveredService
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession

/**
 * Ported from `Settings/ConnectedHubsList.swift`: the saved hubs with the current one
 * checked. Tap (or long-press) a hub to switch to it or disconnect from it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectedHubsScreen(
    onBack: () -> Unit,
    onAddHub: () -> Unit,
) {
    val session = LocalEquilibriumSession.current
    val hubs by session.hubs.collectAsState()
    val currentHub by session.currentHub.collectAsState()

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text("Connected Hubs") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onAddHub) {
                        Icon(Icons.Filled.Add, contentDescription = "Add Hub")
                    }
                },
            )
        },
    ) { insets ->
        LazyColumn(Modifier.fillMaxSize().padding(insets)) {
            if (hubs.isEmpty()) {
                item {
                    Text(
                        "No hubs connected.",
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(hubs, key = { it.id }) { hub ->
                HubRow(
                    hub = hub,
                    isCurrent = hub.id == currentHub?.id,
                    onSwitch = { session.switchToHub(hub); onBack() },
                    onDisconnect = { session.removeHub(hub) },
                )
                HorizontalDivider()
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HubRow(
    hub: DiscoveredService,
    isCurrent: Boolean,
    onSwitch: () -> Unit,
    onDisconnect: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = { menuOpen = true }, onLongClick = { menuOpen = true })
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(hub.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "${hub.host}:${hub.port}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (isCurrent) {
                Icon(Icons.Filled.Check, contentDescription = "Current hub", tint = MaterialTheme.colorScheme.primary)
            }
        }

        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            if (!isCurrent) {
                DropdownMenuItem(
                    text = { Text("Switch to ${hub.name}") },
                    leadingIcon = { Icon(Icons.Filled.SwapHoriz, contentDescription = null) },
                    onClick = { menuOpen = false; onSwitch() },
                )
            }
            DropdownMenuItem(
                text = { Text("Disconnect from ${hub.name}", color = MaterialTheme.colorScheme.error) },
                leadingIcon = {
                    Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                },
                onClick = { menuOpen = false; onDisconnect() },
            )
        }
    }
}
