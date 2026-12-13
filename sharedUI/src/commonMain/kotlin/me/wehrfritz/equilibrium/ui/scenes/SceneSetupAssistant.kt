package me.wehrfritz.equilibrium.ui.scenes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import me.wehrfritz.equilibrium.api.Scene
import me.wehrfritz.equilibrium.api.SceneSetupStep
import me.wehrfritz.equilibrium.api.next
import me.wehrfritz.equilibrium.api.previous
import me.wehrfritz.equilibrium.api.progress

/**
 * Walks through setting up a new scene after its details are saved: start macro, stop macro, then done.
 * [onDone] closes the assistant, whether it was finished or left early.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SceneSetupAssistant(scene: Scene, onDone: () -> Unit) {
    var step by remember { mutableStateOf(SceneSetupStep.first) }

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
                        onNext = { step = step.next },
                    )
                    SceneSetupStep.STOP_MACRO -> MacroStep(
                        "Stop macro",
                        "This macro runs every time the scene is stopped. It usually turns the devices off again.",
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
private fun MacroStep(title: String, description: String, onNext: () -> Unit) {
    Text(title, style = MaterialTheme.typography.titleLarge)
    Text(description, style = MaterialTheme.typography.bodyLarge)
    Text(
        "Suggested commands will show up here in the next update.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Button(onClick = onNext, modifier = Modifier.fillMaxWidth()) { Text("Next") }
    OutlinedButton(onClick = onNext, modifier = Modifier.fillMaxWidth()) { Text("Skip") }
}
