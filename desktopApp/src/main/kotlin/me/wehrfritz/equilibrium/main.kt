package me.wehrfritz.equilibrium

import androidx.compose.runtime.remember
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import me.wehrfritz.equilibrium.storage.DesktopKeyValueStore
import me.wehrfritz.equilibrium.ui.EquilibriumApp
import me.wehrfritz.equilibrium.ui.widgetLayoutTool

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Equilibrium",
    ) {
        val store = remember { DesktopKeyValueStore() }
        EquilibriumApp(store = store, sceneTools = listOf(widgetLayoutTool(store)))
    }
}
