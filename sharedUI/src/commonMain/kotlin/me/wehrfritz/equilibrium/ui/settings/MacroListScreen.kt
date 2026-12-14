package me.wehrfritz.equilibrium.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession

@Composable
fun MacroListScreen(onBack: () -> Unit, onError: (String) -> Unit) {
    val session = LocalEquilibriumSession.current
    var creating by remember { mutableStateOf(false) }
    var reloads by remember { mutableStateOf(0) }

    if (creating) {
        CreateMacroScreen(
            onBack = { creating = false },
            onSaved = { creating = false; reloads++ },
            onError = onError,
        )
        return
    }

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
        reloadKey = reloads,
        topBarActions = {
            IconButton(onClick = { creating = true }) { Icon(Icons.Filled.Add, contentDescription = "New macro") }
        },
        onBack = onBack,
        onError = onError,
    )
}
