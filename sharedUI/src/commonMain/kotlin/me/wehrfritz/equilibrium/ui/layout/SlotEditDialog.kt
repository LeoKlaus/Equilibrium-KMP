package me.wehrfritz.equilibrium.ui.layout

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import me.wehrfritz.equilibrium.api.LayoutComponent
import me.wehrfritz.equilibrium.api.Slot
import me.wehrfritz.equilibrium.ui.components.OptionRow
import me.wehrfritz.equilibrium.ui.components.SectionLabel

/** Picks the command (and an optional label) for one slot of [component]; a null result removes the slot. */
@Composable
internal fun SlotEditDialog(
    component: LayoutComponent,
    key: String,
    slot: Slot?,
    groups: List<CommandGroup>,
    onApply: (Slot?) -> Unit,
    onDismiss: () -> Unit,
) {
    var commandId by remember { mutableStateOf(slot?.commandId) }
    var label by remember { mutableStateOf(slot?.label.orEmpty()) }
    val removable = component is LayoutComponent.Dpad || component is LayoutComponent.Rocker || component is LayoutComponent.Transport

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${component.displayName} \u2013 ${slotName(component, key)}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label") },
                    placeholder = { Text("Command name") },
                    singleLine = true,
                )
                OptionRow("No command", commandId == null) { commandId = null }
                groups.filter { it.commands.isNotEmpty() }.forEach { group ->
                    if (groups.size > 1) SectionLabel(group.title)
                    group.commands.forEach { command ->
                        OptionRow(command.name, command.id == commandId) { commandId = command.id }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(Slot(commandId, label.trim().ifEmpty { null }, slot?.iconId)); onDismiss() }) { Text("Apply") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
            if (removable && slot != null) {
                TextButton(onClick = { onApply(null); onDismiss() }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
            }
        },
    )
}

private fun slotName(component: LayoutComponent, key: String): String = when {
    component is LayoutComponent.Transport -> "Button ${(key.toIntOrNull() ?: 0) + 1}"
    component is LayoutComponent.Numpad -> "Digit $key"
    key == "slot" -> "Button"
    else -> key.replace('_', ' ').replaceFirstChar { it.uppercase() }
}
