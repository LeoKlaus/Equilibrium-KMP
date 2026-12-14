package me.wehrfritz.equilibrium.ui.settings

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import me.wehrfritz.equilibrium.api.Device
import me.wehrfritz.equilibrium.api.Macro
import me.wehrfritz.equilibrium.api.MacroStepSuggestion
import me.wehrfritz.equilibrium.api.suggestStep
import me.wehrfritz.equilibrium.api.toMacro
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession
import me.wehrfritz.equilibrium.ui.components.SectionLabel
import me.wehrfritz.equilibrium.ui.scenes.AddCommandDialog
import me.wehrfritz.equilibrium.ui.scenes.MacroStepList

/** Creates a macro from commands of any device. [onSaved] gets the macro the hub created. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateMacroScreen(onBack: () -> Unit, onSaved: (Macro) -> Unit, onError: (String) -> Unit) {
    val session = LocalEquilibriumSession.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    val steps = remember { mutableStateListOf<MacroStepSuggestion>() }
    var devices by remember { mutableStateOf<List<Device>>(emptyList()) }
    var adding by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        try {
            devices = session.loadDevices()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError("Couldn't load devices: ${e.message ?: e::class.simpleName}")
        }
    }

    val macro = steps.toMacro(name.trim())
    val canSave = name.isNotBlank() && macro != null && !saving

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text("New Macro") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                },
            )
        },
    ) { insets ->
        Column(
            Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            SectionLabel("Commands")
            if (steps.isEmpty()) {
                Text(
                    "Add the commands this macro should send, in order.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                MacroStepList(steps)
            }
            TextButton(onClick = { adding = true }) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.padding(end = 8.dp).size(18.dp))
                Text("Add command")
            }
            Button(
                onClick = {
                    saving = true
                    scope.launch {
                        try {
                            onSaved(session.createMacro(macro!!))
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            onError("Couldn't save macro: ${e.message ?: e::class.simpleName}")
                        } finally {
                            saving = false
                        }
                    }
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (saving) {
                    CircularProgressIndicator(Modifier.padding(end = 8.dp).size(18.dp), strokeWidth = 2.dp)
                    Text("Saving macro…")
                } else {
                    Text("Save Macro")
                }
            }
        }
    }

    if (adding) {
        AddCommandDialog(
            devices = devices,
            onPick = { device, command ->
                steps.add(suggestStep(device, command))
                adding = false
            },
            onDismiss = { adding = false },
        )
    }
}
