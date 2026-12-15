package me.wehrfritz.equilibrium

import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import kotlinx.browser.window
import me.wehrfritz.equilibrium.hub.DiscoveredService
import me.wehrfritz.equilibrium.storage.BrowserKeyValueStore
import me.wehrfritz.equilibrium.ui.EquilibriumApp

/** The hub serving this page, or null when the page isn't served from the hub's /ui/ mount. */
private fun hostingHub(): DiscoveredService? {
    val location = window.location
    if (!location.pathname.startsWith("/ui")) return null
    return DiscoveredService(
        name = "This hub",
        host = location.hostname,
        port = location.port.toIntOrNull() ?: 80,
    )
}

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport {
        EquilibriumApp(store = remember { BrowserKeyValueStore() }, defaultHub = hostingHub())
    }
}
