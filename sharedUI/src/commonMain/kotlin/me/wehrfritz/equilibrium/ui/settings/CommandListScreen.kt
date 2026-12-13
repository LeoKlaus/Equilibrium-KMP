package me.wehrfritz.equilibrium.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import me.wehrfritz.equilibrium.api.Command
import me.wehrfritz.equilibrium.api.displayName
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession
import me.wehrfritz.equilibrium.ui.devices.CreateCommandScreen

@Composable
fun CommandListScreen(onBack: () -> Unit, onError: (String) -> Unit) {
    val session = LocalEquilibriumSession.current
    CommandList(
        title = "Commands",
        load = session::loadCommands,
        subtitle = { "${it.device?.name ?: "No device"} - ${it.commandGroup.displayName}" },
        onBack = onBack,
        onError = onError,
    )
}

@Composable
fun CommandList(
    title: String,
    load: suspend () -> List<Command>,
    subtitle: (Command) -> String?,
    onBack: () -> Unit,
    onError: (String) -> Unit,
) {
    val session = LocalEquilibriumSession.current
    var editing by remember { mutableStateOf<Command?>(null) }
    var reloads by remember { mutableStateOf(0) }

    val command = editing
    if (command != null) {
        CreateCommandScreen(
            device = command.device,
            group = command.commandGroup,
            button = command.button,
            existing = command,
            onBack = { editing = null },
            onSaved = { editing = null; reloads++ },
            onError = onError,
        )
        return
    }

    ManagedListScreen(
        title = title,
        noun = "command",
        executeLabel = "Send",
        load = load,
        itemId = { it.id },
        itemName = { it.name },
        itemSubtitle = subtitle,
        onExecute = session::sendCommand,
        onEdit = { editing = it },
        onDelete = session::deleteCommand,
        reloadKey = reloads,
        onBack = onBack,
        onError = onError,
    )
}
