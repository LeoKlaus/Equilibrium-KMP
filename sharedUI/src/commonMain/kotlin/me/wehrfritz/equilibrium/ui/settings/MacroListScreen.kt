package me.wehrfritz.equilibrium.ui.settings

import androidx.compose.runtime.Composable
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession

@Composable
fun MacroListScreen(onBack: () -> Unit, onError: (String) -> Unit) {
    val session = LocalEquilibriumSession.current
    ManagedListScreen(
        title = "Macros",
        noun = "macro",
        executeLabel = "Execute",
        load = session::loadMacros,
        itemId = { it.id },
        itemName = { it.name ?: "Unnamed Macro" },
        itemSubtitle = {
            val count = it.commandIds?.size ?: 0
            if (count == 1) "1 command" else "$count commands"
        },
        onExecute = session::sendMacro,
        onDelete = session::deleteMacro,
        onBack = onBack,
        onError = onError,
    )
}
