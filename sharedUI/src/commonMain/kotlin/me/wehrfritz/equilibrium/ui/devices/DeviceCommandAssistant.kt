package me.wehrfritz.equilibrium.ui.devices

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.wehrfritz.equilibrium.api.AssistantStep
import me.wehrfritz.equilibrium.api.CommandGroupType
import me.wehrfritz.equilibrium.api.Command
import me.wehrfritz.equilibrium.api.Device
import me.wehrfritz.equilibrium.api.RemoteButton
import me.wehrfritz.equilibrium.api.availableButtons
import me.wehrfritz.equilibrium.api.commandsIn
import me.wehrfritz.equilibrium.api.descriptionText
import me.wehrfritz.equilibrium.api.displayName
import me.wehrfritz.equilibrium.api.group
import me.wehrfritz.equilibrium.api.next
import me.wehrfritz.equilibrium.api.previous
import me.wehrfritz.equilibrium.api.progress
import me.wehrfritz.equilibrium.api.skipped
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession
import me.wehrfritz.equilibrium.ui.components.CommandButtonIcon
import me.wehrfritz.equilibrium.ui.components.DeleteConfirmDialog
import me.wehrfritz.equilibrium.ui.components.SectionLabel
import me.wehrfritz.equilibrium.ui.components.ValueRow

/**
 * Ported from `Assistant/DeviceCommandAssistant.swift` and `CommandGroupView.swift`. Walks through the command
 * groups of a new device, one at a time, as a single screen that steps forwards and back instead of stacking a
 * screen per group. [onDone] closes the assistant, whether it was finished or left early.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceCommandAssistant(initial: Device, onDone: () -> Unit, onError: (String) -> Unit) {
    val session = LocalEquilibriumSession.current
    var device by remember { mutableStateOf(initial) }
    var step by remember { mutableStateOf<AssistantStep>(AssistantStep.first) }
    var creating by remember { mutableStateOf<RemoteButton?>(null) }
    var editing by remember { mutableStateOf<Command?>(null) }
    var reloads by remember { mutableStateOf(0) }

    LaunchedEffect(step, reloads) {
        val id = device.id ?: return@LaunchedEffect
        if (step !is AssistantStep.Commands) return@LaunchedEffect
        try {
            device = session.loadDevice(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError("Couldn't refresh device: ${e.message ?: e::class.simpleName}")
        }
    }

    val toEdit = editing
    if (toEdit != null) {
        CreateCommandScreen(
            device = device,
            group = toEdit.commandGroup,
            button = toEdit.button,
            existing = toEdit,
            onBack = { editing = null },
            onSaved = { editing = null; reloads++ },
            onError = onError,
        )
        return
    }

    val button = creating
    val group = step.group
    if (button != null && group != null) {
        CreateCommandScreen(
            device = device,
            group = group,
            button = button,
            onBack = { creating = null },
            onSaved = { creating = null; reloads++ },
            onError = onError,
        )
        return
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(device.name) },
                navigationIcon = {
                    val previous = step.previous
                    if (previous != null) {
                        IconButton(onClick = { step = previous }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                    }
                },
                actions = {
                    IconButton(onClick = onDone) { Icon(Icons.Filled.Close, "Close") }
                },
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
                when (val current = step) {
                    is AssistantStep.Intro -> IntroStep(device, current.group, onAdd = { step = current.next }, onSkip = { step = current.skipped })
                    is AssistantStep.Commands -> CommandsStep(device, current.group, onCreate = { creating = it }, onEdit = { editing = it }, onDeleted = { reloads++ }, onNext = { step = current.next }, onError = onError)
                    AssistantStep.Done -> DoneStep(device, onDone)
                }
            }
        }
    }
}

@Composable
private fun IntroStep(device: Device, group: CommandGroupType, onAdd: () -> Unit, onSkip: () -> Unit) {
    if (group == AssistantStep.first.group) {
        Text(
            "In the next steps, you will teach Equilibrium the different commands to control your ${device.name}. " +
                "This guide will ask for different groups of commands and create them in Equilibrium.",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    Text(group.descriptionText, style = MaterialTheme.typography.bodyLarge)
    if (group == AssistantStep.first.group) {
        Text(
            "If you want to control the device via Bluetooth, select yes for any group you want to create commands for.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("Add ${group.displayName} commands") }
    OutlinedButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) {
        Text("This device doesn't have ${group.displayName} commands")
    }
}

@Composable
private fun CommandsStep(
    device: Device,
    group: CommandGroupType,
    onCreate: (RemoteButton) -> Unit,
    onEdit: (Command) -> Unit,
    onDeleted: () -> Unit,
    onNext: () -> Unit,
    onError: (String) -> Unit,
) {
    val session = LocalEquilibriumSession.current
    val scope = rememberCoroutineScope()
    var pendingDelete by remember { mutableStateOf<Command?>(null) }
    val recorded = device.commandsIn(group)
    val available = device.availableButtons(group)

    fun test(command: Command) {
        val id = command.id ?: return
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

    pendingDelete?.let { command ->
        DeleteConfirmDialog(
            name = command.name,
            onConfirm = {
                pendingDelete = null
                val id = command.id ?: return@DeleteConfirmDialog onError("${command.name} has no id")
                scope.launch {
                    try {
                        session.deleteCommand(id)
                        onDeleted()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        onError("Couldn't delete command: ${e.message ?: e::class.simpleName}")
                    }
                }
            },
            onDismiss = { pendingDelete = null },
        )
    }

    Text("${group.displayName} commands", style = MaterialTheme.typography.titleLarge)

    if (recorded.isNotEmpty()) {
        SectionLabel("Recorded Commands")
        recorded.forEach { command ->
            var menuOpen by remember { mutableStateOf(false) }
            Box {
                ValueRow(command.name, "", leading = { CommandButtonIcon(command.button) }) { menuOpen = true }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text("Test ${command.name}") }, onClick = { menuOpen = false; test(command) })
                    DropdownMenuItem(text = { Text("Edit ${command.name}") }, onClick = { menuOpen = false; onEdit(command) })
                    DropdownMenuItem(
                        text = { Text("Delete ${command.name}", color = MaterialTheme.colorScheme.error) },
                        onClick = { menuOpen = false; pendingDelete = command },
                    )
                }
            }
            HorizontalDivider()
        }
    }

    if (available.isNotEmpty()) {
        SectionLabel("Available Commands")
        available.forEach { button ->
            ValueRow(button.displayName, "", leading = { CommandButtonIcon(button) }) { onCreate(button) }
            HorizontalDivider()
        }
    }

    Button(onClick = onNext, modifier = Modifier.fillMaxWidth()) { Text("Next") }
}

@Composable
private fun DoneStep(device: Device, onDone: () -> Unit) {
    Text("${device.name} is now ready to use!", style = MaterialTheme.typography.titleMedium)
    Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text("Done") }
}
