package me.wehrfritz.equilibrium

import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import me.wehrfritz.equilibrium.hub.HubRepository
import me.wehrfritz.equilibrium.storage.BrowserKeyValueStore
import me.wehrfritz.equilibrium.ui.EquilibriumApp

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport {
        EquilibriumApp(repository = remember { HubRepository(BrowserKeyValueStore()) })
    }
}
