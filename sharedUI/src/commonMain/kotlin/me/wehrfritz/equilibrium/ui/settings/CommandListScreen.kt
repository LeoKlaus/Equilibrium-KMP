package me.wehrfritz.equilibrium.ui.settings

import androidx.compose.runtime.Composable
import me.wehrfritz.equilibrium.api.displayName
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession

@Composable
fun CommandListScreen(onBack: () -> Unit, onError: (String) -> Unit) {
    val session = LocalEquilibriumSession.current
    ManagedListScreen(
        title = "Commands",
        noun = "command",
        executeLabel = "Send",
        load = session::loadCommands,
        itemId = { it.id },
        itemName = { it.name },
        itemSubtitle = { "${it.device?.name ?: "No device"} - ${it.commandGroup.displayName}" },
        onExecute = session::sendCommand,
        onDelete = session::deleteCommand,
        onBack = onBack,
        onError = onError,
    )
}
