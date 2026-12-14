package me.wehrfritz.equilibrium.ui.scenes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import me.wehrfritz.equilibrium.api.Command
import me.wehrfritz.equilibrium.api.Device
import me.wehrfritz.equilibrium.api.Macro
import me.wehrfritz.equilibrium.api.attachableTo
import me.wehrfritz.equilibrium.api.forAttaching
import me.wehrfritz.equilibrium.api.MacroStepSuggestion
import me.wehrfritz.equilibrium.api.Scene
import me.wehrfritz.equilibrium.api.SceneSetupStep
import me.wehrfritz.equilibrium.api.next
import me.wehrfritz.equilibrium.api.previous
import me.wehrfritz.equilibrium.api.progress
import me.wehrfritz.equilibrium.api.forUpdate
import me.wehrfritz.equilibrium.api.inputCommands
import me.wehrfritz.equilibrium.api.inputOf
import me.wehrfritz.equilibrium.api.suggestStep
import me.wehrfritz.equilibrium.api.withInput
import me.wehrfritz.equilibrium.api.withInputChoice
import me.wehrfritz.equilibrium.api.suggestStartMacro
import me.wehrfritz.equilibrium.api.suggestStopMacro
import me.wehrfritz.equilibrium.api.suggestStopStep
import me.wehrfritz.equilibrium.api.toMacro
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession
import me.wehrfritz.equilibrium.ui.components.CommandButtonIcon
import me.wehrfritz.equilibrium.ui.components.OptionRow
import me.wehrfritz.equilibrium.ui.components.SectionLabel
import me.wehrfritz.equilibrium.ui.components.ValueRow

/**
 * Walks through setting up a new scene after its details are saved: start macro, stop macro, then done.
 * [onDone] closes the assistant, whether it was finished or left early.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SceneSetupAssistant(initial: Scene, onDone: () -> Unit, onError: (String) -> Unit) {
    val session = LocalEquilibriumSession.current
    val scope = rememberCoroutineScope()
    var scene by remember { mutableStateOf(initial) }
    var saving by remember { mutableStateOf(false) }
    val startSteps: SnapshotStateList<MacroStepSuggestion> = remember { mutableStateListOf() }
    val stopSteps: SnapshotStateList<MacroStepSuggestion> = remember { mutableStateListOf() }
    var step by remember { mutableStateOf(SceneSetupStep.first) }
    var loaded by remember { mutableStateOf(false) }
    var sceneDevices by remember { mutableStateOf<List<Device>>(emptyList()) }
    var otherMacros by remember { mutableStateOf<List<Macro>?>(null) }
    val selectedMacros = remember { mutableStateListOf<Int>() }

    LaunchedEffect(step) {
        if (step != SceneSetupStep.OTHER_MACROS) return@LaunchedEffect
        try {
            otherMacros = session.loadMacros().attachableTo(scene)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            otherMacros = emptyList()
            onError("Couldn't load macros: ${e.message ?: e::class.simpleName}")
        }
    }

    LaunchedEffect(initial) {
        try {
            val ids = (initial.deviceIds.orEmpty() + initial.devices.orEmpty().mapNotNull { it.id }).toSet()
            sceneDevices = session.loadDevices().filter { it.id in ids }
            startSteps.addAll(suggestStartMacro(sceneDevices))
            stopSteps.addAll(suggestStopMacro(sceneDevices))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError("Couldn't load devices: ${e.message ?: e::class.simpleName}")
        }
        loaded = true
    }

    /** Saves [steps] as the scene's macro of the given kind, then moves on; nothing is saved if there are no steps. */
    fun saveMacro(steps: List<MacroStepSuggestion>, name: String, setOn: (Scene, Int) -> Scene) {
        val macro = steps.toMacro("$name ${scene.name ?: ""}".trim())
        if (macro == null) {
            step = step.next
            return
        }
        saving = true
        scope.launch {
            try {
                val saved = session.createMacro(macro)
                scene = session.updateScene(setOn(scene, saved.id!!))
                step = step.next
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError("Couldn't save macro: ${e.message ?: e::class.simpleName}")
            } finally {
                saving = false
            }
        }
    }

    /** Adds the selected macros to the scene as shortcuts, then moves on; nothing is saved if none are selected. */
    fun attachMacros() {
        if (selectedMacros.isEmpty()) {
            step = step.next
            return
        }
        saving = true
        scope.launch {
            try {
                scene = session.updateScene(scene.forAttaching(selectedMacros.toList()))
                step = step.next
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError("Couldn't add macros: ${e.message ?: e::class.simpleName}")
            } finally {
                saving = false
            }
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
                        steps = if (loaded) startSteps else null,
                        devices = sceneDevices,
                        withInputs = true,
                        saving = saving,
                        onNext = { saveMacro(startSteps, "Start") { scene, id -> scene.forUpdate(startMacroId = id) } },
                        onSkip = { step = step.next },
                    )
                    SceneSetupStep.STOP_MACRO -> MacroStep(
                        "Stop macro",
                        "This macro runs every time the scene is stopped. It usually turns the devices off again.",
                        steps = if (loaded) stopSteps else null,
                        devices = sceneDevices,
                        withInputs = false,
                        saving = saving,
                        onNext = { saveMacro(stopSteps, "Stop") { scene, id -> scene.forUpdate(stopMacroId = id) } },
                        onSkip = { step = step.next },
                    )
                    SceneSetupStep.OTHER_MACROS -> OtherMacrosStep(
                        macros = otherMacros,
                        selected = selectedMacros,
                        saving = saving,
                        onNext = ::attachMacros,
                        onSkip = { step = step.next },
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
private fun OtherMacrosStep(
    macros: List<Macro>?,
    selected: MutableList<Int>,
    saving: Boolean,
    onNext: () -> Unit,
    onSkip: () -> Unit,
) {
    Text("Other macros", style = MaterialTheme.typography.titleLarge)
    Text("Macros you select here are available as shortcuts for this scene.", style = MaterialTheme.typography.bodyLarge)

    SectionLabel("Macros")
    when {
        macros == null -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        macros.isEmpty() -> Text(
            "There are no other macros to add.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        else -> macros.forEach { macro ->
            val id = macro.id!!
            Row(
                Modifier.fillMaxWidth()
                    .toggleable(
                        value = id in selected,
                        onValueChange = { on -> if (on) selected.add(id) else selected.remove(id) },
                    )
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = id in selected, onCheckedChange = null)
                Text(macro.name ?: "Unnamed Macro", modifier = Modifier.padding(start = 12.dp))
            }
        }
    }

    Button(onClick = onNext, enabled = !saving, modifier = Modifier.fillMaxWidth()) {
        if (saving) {
            CircularProgressIndicator(Modifier.padding(end = 8.dp).size(18.dp), strokeWidth = 2.dp)
            Text("Saving…")
        } else {
            Text(if (selected.isEmpty()) "Next" else "Save and continue")
        }
    }
    OutlinedButton(onClick = onSkip, enabled = !saving, modifier = Modifier.fillMaxWidth()) { Text("Skip") }
}

@Composable
private fun MacroStep(
    title: String,
    description: String,
    steps: MutableList<MacroStepSuggestion>?,
    devices: List<Device>,
    withInputs: Boolean,
    saving: Boolean,
    onNext: () -> Unit,
    onSkip: () -> Unit,
) {
    Text(title, style = MaterialTheme.typography.titleLarge)
    Text(description, style = MaterialTheme.typography.bodyLarge)

    SectionLabel("Commands")
    when {
        steps == null -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        steps.isEmpty() -> Text(
            "Nothing to suggest yet. The scene's devices have no power or input commands.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        else -> {
            steps.forEachIndexed { index, step ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    CommandButtonIcon(step.command.button)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(step.command.name)
                        Text(
                            step.device.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { steps.move(index, index - 1) }, enabled = index > 0) {
                        Icon(Icons.Filled.KeyboardArrowUp, "Move up")
                    }
                    IconButton(onClick = { steps.move(index, index + 1) }, enabled = index < steps.lastIndex) {
                        Icon(Icons.Filled.KeyboardArrowDown, "Move down")
                    }
                    IconButton(onClick = { steps.removeAt(index) }) { Icon(Icons.Filled.Close, "Remove") }
                }
                if (index < steps.lastIndex) {
                    var text by remember(step.delayMs) { mutableStateOf(step.delayMs.toString()) }
                    OutlinedTextField(
                        value = text,
                        onValueChange = { input ->
                            text = input.filter { it.isDigit() }.take(6)
                            steps[index] = step.copy(delayMs = text.toIntOrNull() ?: 0)
                        },
                        label = { Text("Wait after (ms)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                HorizontalDivider()
            }
            if (steps.any { it.isToggle }) {
                Text(
                    "Some devices only have a power toggle, which switches them off if they are already on.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    var adding by remember { mutableStateOf(false) }
    var choosingInputOf by remember { mutableStateOf<Device?>(null) }

    if (steps != null) {
        TextButton(onClick = { adding = true }) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.padding(end = 8.dp).size(18.dp))
            Text("Add command")
        }
        val inputDevices = if (withInputs) devices.withInputChoice() else emptyList()
        if (inputDevices.isNotEmpty()) {
            SectionLabel("Inputs")
            inputDevices.forEach { device ->
                ValueRow(device.name, steps.inputOf(device)?.name ?: "None") { choosingInputOf = device }
                HorizontalDivider()
            }
            Text(
                "These devices have several inputs. Choose the one this macro should switch to.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (adding && steps != null) {
        AlertDialog(
            onDismissRequest = { adding = false },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { adding = false }) { Text("Cancel") } },
            title = { Text("Add command") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    val withCommands = devices.filter { device -> device.commands.orEmpty().any { it.id != null } }
                    if (withCommands.isEmpty()) Text("The scene's devices have no commands yet.")
                    withCommands.forEach { device ->
                        SectionLabel(device.name)
                        device.commands.orEmpty().filter { it.id != null }.forEach { command ->
                            OptionRow(command.name, selected = false) {
                                steps.add(if (withInputs) suggestStep(device, command) else suggestStopStep(device, command))
                                adding = false
                            }
                        }
                    }
                }
            },
        )
    }

    choosingInputOf?.let { device ->
        AlertDialog(
            onDismissRequest = { choosingInputOf = null },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { choosingInputOf = null }) { Text("Cancel") } },
            title = { Text("${device.name} input") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    val current = steps?.inputOf(device)
                    fun choose(command: Command?) {
                        if (steps != null) {
                            val updated = steps.withInput(device, command)
                            steps.clear()
                            steps.addAll(updated)
                        }
                        choosingInputOf = null
                    }
                    OptionRow("None", current == null) { choose(null) }
                    device.inputCommands().forEach { command ->
                        OptionRow(command.name, command.id == current?.id) { choose(command) }
                    }
                }
            },
        )
    }

    Button(onClick = onNext, enabled = !saving, modifier = Modifier.fillMaxWidth()) {
        if (saving) {
            CircularProgressIndicator(Modifier.padding(end = 8.dp).size(18.dp), strokeWidth = 2.dp)
            Text("Saving macro…")
        } else {
            Text(if (steps.isNullOrEmpty()) "Next" else "Save and continue")
        }
    }
    OutlinedButton(onClick = onSkip, enabled = !saving, modifier = Modifier.fillMaxWidth()) { Text("Skip") }
}

private fun <T> MutableList<T>.move(from: Int, to: Int) {
    add(to, removeAt(from))
}
