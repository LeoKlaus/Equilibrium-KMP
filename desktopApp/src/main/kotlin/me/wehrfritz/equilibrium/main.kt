package me.wehrfritz.equilibrium

import androidx.compose.runtime.remember
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import me.wehrfritz.equilibrium.hub.HubRepository
import me.wehrfritz.equilibrium.storage.DesktopKeyValueStore
import me.wehrfritz.equilibrium.ui.EquilibriumApp

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Equilibrium",
    ) {
        EquilibriumApp(repository = remember { HubRepository(DesktopKeyValueStore()) })
    }
}
