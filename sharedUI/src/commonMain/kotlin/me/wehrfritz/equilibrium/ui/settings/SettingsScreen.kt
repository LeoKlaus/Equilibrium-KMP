package me.wehrfritz.equilibrium.ui.settings

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession

/** Mostly a placeholder (like the iOS `SettingsView`), with a hub-disconnect escape hatch. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen() {
    val session = LocalEquilibriumSession.current
    val currentHub by session.currentHub.collectAsState()

    Scaffold(contentWindowInsets = WindowInsets(0), topBar = { TopAppBar(title = { Text("Settings") }) }) { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("More settings — coming soon", color = MaterialTheme.colorScheme.onSurfaceVariant)
            currentHub?.let { hub ->
                Text("Connected to ${hub.name} (${hub.host}:${hub.port})", style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = { session.forgetCurrentHub() }) { Text("Disconnect hub") }
            }
        }
    }
}
