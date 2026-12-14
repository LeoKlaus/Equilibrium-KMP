package me.wehrfritz.equilibrium.ui.scenes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import me.wehrfritz.equilibrium.api.Command
import me.wehrfritz.equilibrium.api.Device
import me.wehrfritz.equilibrium.api.MacroStepSuggestion
import me.wehrfritz.equilibrium.ui.components.CommandButtonIcon
import me.wehrfritz.equilibrium.ui.components.OptionRow
import me.wehrfritz.equilibrium.ui.components.SectionLabel

/** The steps of a macro, which can be reordered, removed and given a wait before the next step. */
@Composable
internal fun MacroStepList(steps: MutableList<MacroStepSuggestion>) {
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

/** Lets the user pick one of the commands of [devices], and reports it. */
@Composable
internal fun AddCommandDialog(devices: List<Device>, onPick: (Device, Command) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        title = { Text("Add command") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val withCommands = devices.filter { device -> device.commands.orEmpty().any { it.id != null } }
                if (withCommands.isEmpty()) Text("There are no commands to add yet.")
                withCommands.forEach { device ->
                    SectionLabel(device.name)
                    device.commands.orEmpty().filter { it.id != null }.forEach { command ->
                        OptionRow(command.name, selected = false) { onPick(device, command) }
                    }
                }
            }
        },
    )
}

private fun <T> MutableList<T>.move(from: Int, to: Int) {
    add(to, removeAt(from))
}
