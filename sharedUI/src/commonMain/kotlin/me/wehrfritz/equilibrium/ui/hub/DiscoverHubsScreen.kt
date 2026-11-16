package me.wehrfritz.equilibrium.ui.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.wehrfritz.equilibrium.hub.DiscoveredService
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession

/**
 * Ported from `BonjourDiscovery/DiscoverHubsView.swift`: an mDNS browser page and a
 * manual host/port page. Selecting a hub validates it (`/info`) before it is saved.
 */
@Composable
fun DiscoverHubsScreen(onConnected: () -> Unit = {}) {
    val session = LocalEquilibriumSession.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var services by remember { mutableStateOf<List<DiscoveredService>>(emptyList()) }
    var manualConfiguration by rememberSaveable { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }

    val savedIds = session.hubs.collectAsState().value.map { it.id }.toSet()
    val hasCurrentHub = session.currentHub.collectAsState().value != null
    val connectedIds = if (hasCurrentHub) savedIds else emptySet()

    DisposableEffect(session.discovery) {
        session.discovery.start(
            onServices = { services = it },
            onError = { scope.launch { snackbar.showSnackbar(it.message ?: "Discovery error") } },
        )
        onDispose { session.discovery.stop() }
    }

    fun connect(service: DiscoveredService) {
        testing = true
        scope.launch {
            try {
                session.testConnection(service)
                session.switchToHub(service)
                onConnected()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                snackbar.showSnackbar("Couldn't connect: ${e.message ?: e::class.simpleName}")
            } finally {
                testing = false
            }
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            if (manualConfiguration) {
                ManualConfiguration(
                    enabled = !testing,
                    onBack = { manualConfiguration = false },
                    onConnect = ::connect,
                )
            } else {
                BrowserPage(
                    services = services,
                    connectedIds = connectedIds,
                    testing = testing,
                    onSelect = ::connect,
                    onManual = { manualConfiguration = true },
                )
            }
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun ColumnScope.BrowserPage(
    services: List<DiscoveredService>,
    connectedIds: Set<String>,
    testing: Boolean,
    onSelect: (DiscoveredService) -> Unit,
    onManual: () -> Unit,
) {
    Text("Discovered Hubs:", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(12.dp))

    Column(
        modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (services.isEmpty()) {
            Text(
                "Looking for Equilibrium instances in your network…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            CircularProgressIndicator()
        }
        services.forEach { service ->
            val connected = service.id in connectedIds
            OutlinedButton(
                onClick = { onSelect(service) },
                enabled = !testing && !connected,
                modifier = Modifier.fillMaxWidth(),
            ) {
                DiscoveredServiceRow(service, connected)
            }
        }
    }

    Spacer(Modifier.height(16.dp))
    OutlinedButton(onClick = onManual, enabled = !testing) { Text("Manual configuration") }
}

@Composable
private fun DiscoveredServiceRow(service: DiscoveredService, connected: Boolean) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(service.name, style = MaterialTheme.typography.bodyLarge)
        Text("${service.host}:${service.port}", style = MaterialTheme.typography.bodySmall)
        if (connected) Text("Already connected", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ManualConfiguration(
    enabled: Boolean,
    onBack: () -> Unit,
    onConnect: (DiscoveredService) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("Equilibrium") }
    var host by rememberSaveable { mutableStateOf("") }
    var port by rememberSaveable { mutableStateOf("8000") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = host,
                onValueChange = { host = it },
                label = { Text("Host") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = port,
                onValueChange = { port = it.filter(Char::isDigit) },
                label = { Text("Port") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(110.dp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = onBack, enabled = enabled) { Text("Back") }
            Button(
                onClick = {
                    onConnect(
                        DiscoveredService(
                            name = name.ifBlank { "Equilibrium" },
                            host = host,
                            port = port.toIntOrNull() ?: 8000,
                        ),
                    )
                },
                enabled = enabled && host.isNotBlank(),
            ) { Text("Connect") }
        }
        if (!enabled) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
    }
}
