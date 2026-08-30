package me.wehrfritz.equilibrium

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import me.wehrfritz.equilibrium.hub.DiscoveredService
import me.wehrfritz.equilibrium.hub.HubConnectionHandler
import me.wehrfritz.equilibrium.hub.HubDiscovery
import me.wehrfritz.equilibrium.hub.HubRepository
import me.wehrfritz.equilibrium.hub.NoOpHubDiscovery

/**
 * Compose counterpart of the SwiftUI `HubTestView`: mDNS discovery + a manual
 * host/port form; the [HubRepository] keeps the saved-hub inventory and selection.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HubTestScreen(
    discovery: HubDiscovery = NoOpHubDiscovery(),
    repository: HubRepository = HubRepository(),
) {
    MaterialTheme {
        val scope = rememberCoroutineScope()
        val hub = remember { HubConnectionHandler(repository) }
        val currentHub by hub.currentHub.collectAsState()
        val savedHubs by repository.hubs.collectAsState()

        var services by remember { mutableStateOf<List<DiscoveredService>>(emptyList()) }
        var discoveryError by remember { mutableStateOf<String?>(null) }
        var manualHost by remember { mutableStateOf("") }
        var manualPort by remember { mutableStateOf("8000") }
        var status by remember { mutableStateOf("Idle") }
        var busy by remember { mutableStateOf(false) }

        DisposableEffect(discovery) {
            discovery.start(
                onServices = { services = it },
                onError = { discoveryError = it.message ?: "Discovery error" },
            )
            onDispose { discovery.stop() }
        }

        fun connect(service: DiscoveredService) {
            busy = true
            status = "Connecting to ${service.host}:${service.port}…"
            hub.switchToHub(service)
            scope.launch {
                status = try {
                    val sc = hub.getScenes()
                    val dv = hub.getDevices()
                    "✅ ${service.name} — ${sc.size} scenes, ${dv.size} devices"
                } catch (e: Exception) {
                    "❌ ${e.message}"
                }
                busy = false
            }
        }

        Scaffold(topBar = { TopAppBar(title = { Text("Hub Connection Test") }) }) { insets ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(insets).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(
                        currentHub?.let { "Current hub: ${it.name} (${it.host}:${it.port})" }
                            ?: "Current hub: none",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                item { Text("Saved hubs", style = MaterialTheme.typography.titleSmall) }
                if (savedHubs.isEmpty()) {
                    item { Text("None saved yet", style = MaterialTheme.typography.bodyMedium) }
                }
                items(savedHubs, key = { "saved-${it.id}" }) { svc ->
                    Card(onClick = { connect(svc) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth().padding(start = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f).padding(vertical = 16.dp)) {
                                Text(svc.name, style = MaterialTheme.typography.bodyLarge)
                                Text("${svc.host}:${svc.port}", style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton(onClick = { repository.removeHub(svc) }, enabled = !busy) {
                                Text("Remove")
                            }
                        }
                    }
                }

                item { HorizontalDivider() }
                item { Text("Discovered hubs", style = MaterialTheme.typography.titleSmall) }
                if (services.isEmpty()) {
                    item { Text("Searching…", style = MaterialTheme.typography.bodyMedium) }
                }
                items(services, key = { "found-${it.id}" }) { svc ->
                    Card(onClick = { connect(svc) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(svc.name, style = MaterialTheme.typography.bodyLarge)
                            Text("${svc.host}:${svc.port}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                discoveryError?.let { err ->
                    item { Text(err, color = MaterialTheme.colorScheme.error) }
                }

                item { HorizontalDivider() }
                item { Text("Manual", style = MaterialTheme.typography.titleSmall) }
                item {
                    OutlinedTextField(
                        value = manualHost,
                        onValueChange = { manualHost = it },
                        label = { Text("Host") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    OutlinedTextField(
                        value = manualPort,
                        onValueChange = { manualPort = it },
                        label = { Text("Port") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    Button(
                        onClick = {
                            connect(
                                DiscoveredService(
                                    name = "Manual",
                                    host = manualHost,
                                    port = manualPort.toIntOrNull() ?: 8000,
                                ),
                            )
                        },
                        enabled = !busy && manualHost.isNotBlank(),
                    ) { Text("Connect") }
                }

                item { HorizontalDivider() }
                item { Text("Result", style = MaterialTheme.typography.titleSmall) }
                item {
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(
                        status,
                        color = if (status.startsWith("❌")) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                }
            }
        }
    }
}
