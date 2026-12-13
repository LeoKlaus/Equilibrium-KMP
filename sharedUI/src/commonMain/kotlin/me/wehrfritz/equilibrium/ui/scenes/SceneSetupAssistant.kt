package me.wehrfritz.equilibrium.ui.scenes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.coroutines.cancellation.CancellationException
import me.wehrfritz.equilibrium.api.Device
import me.wehrfritz.equilibrium.api.MacroStepSuggestion
import me.wehrfritz.equilibrium.api.Scene
import me.wehrfritz.equilibrium.api.SceneSetupStep
import me.wehrfritz.equilibrium.api.next
import me.wehrfritz.equilibrium.api.previous
import me.wehrfritz.equilibrium.api.progress
import me.wehrfritz.equilibrium.api.suggestStartMacro
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession
import me.wehrfritz.equilibrium.ui.components.CommandButtonIcon
import me.wehrfritz.equilibrium.ui.components.SectionLabel

/**
 * Walks through setting up a new scene after its details are saved: start macro, stop macro, then done.
 * [onDone] closes the assistant, whether it was finished or left early.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SceneSetupAssistant(scene: Scene, onDone: () -> Unit, onError: (String) -> Unit) {
    val session = LocalEquilibriumSession.current
    var step by remember { mutableStateOf(SceneSetupStep.first) }
    var devices by remember { mutableStateOf<List<Device>?>(null) }

    LaunchedEffect(scene) {
        try {
            val ids = (scene.deviceIds.orEmpty() + scene.devices.orEmpty().mapNotNull { it.id }).toSet()
            devices = session.loadDevices().filter { it.id in ids }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError("Couldn't load devices: ${e.message ?: e::class.simpleName}")
            devices = emptyList()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(scene.name ?: "Scene") },
                navigationIcon = {
                    step.previous?.let { previous ->
                        IconButton(onClick = { step = previous }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                    }
                },
                actions = { IconButton(onClick = onDone) { Icon(Icons.Filled.Close, "Close") } },
            )
        },
    ) { insets ->
        Column(Modifier.fillMaxSize().padding(insets)) {
            step.progress?.let { (number, total) ->
                LinearProgressIndicator(progress = { number.toFloat() / total }, modifier = Modifier.fillMaxWidth())
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (step) {
                    SceneSetupStep.START_MACRO -> MacroStep(
                        "Start macro",
                        "This macro runs every time the scene is started. It usually turns on the devices and switches their inputs.",
                        suggestions = devices?.let(::suggestStartMacro),
                        onNext = { step = step.next },
                    )
                    SceneSetupStep.STOP_MACRO -> MacroStep(
                        "Stop macro",
                        "This macro runs every time the scene is stopped. It usually turns the devices off again.",
                        suggestions = null,
                        onNext = { step = step.next },
                    )
                    SceneSetupStep.DONE -> {
                        Text("${scene.name ?: "The scene"} is set up.", style = MaterialTheme.typography.bodyLarge)
                        Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text("Done") }
                    }
                }
            }
        }
    }
}

@Composable
private fun MacroStep(title: String, description: String, suggestions: List<MacroStepSuggestion>?, onNext: () -> Unit) {
    Text(title, style = MaterialTheme.typography.titleLarge)
    Text(description, style = MaterialTheme.typography.bodyLarge)

    SectionLabel("Suggested commands")
    when {
        suggestions == null -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        suggestions.isEmpty() -> Text(
            "Nothing to suggest yet. The scene's devices have no power or input commands.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        else -> {
            suggestions.forEachIndexed { index, suggestion ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CommandButtonIcon(suggestion.command.button)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(suggestion.command.name)
                        Text(
                            suggestion.device.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (index < suggestions.lastIndex) {
                        Text(
                            "${suggestion.delayMs / 1000.0} s",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                HorizontalDivider()
            }
            if (suggestions.any { it.isToggle }) {
                Text(
                    "Some devices only have a power toggle, which switches them off if they are already on.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    Text(
        "Saving the macro will be added in the next update.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Button(onClick = onNext, modifier = Modifier.fillMaxWidth()) { Text("Next") }
    OutlinedButton(onClick = onNext, modifier = Modifier.fillMaxWidth()) { Text("Skip") }
}
