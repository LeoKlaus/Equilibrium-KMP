package me.wehrfritz.equilibrium.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import me.wehrfritz.equilibrium.hub.HubDiscovery
import me.wehrfritz.equilibrium.hub.HubRepository
import me.wehrfritz.equilibrium.hub.NoOpHubDiscovery
import me.wehrfritz.equilibrium.storage.AppSettings
import me.wehrfritz.equilibrium.storage.KeyValueStore
import me.wehrfritz.equilibrium.widget.WidgetLayoutStore
import me.wehrfritz.equilibrium.ui.hub.DiscoverHubsScreen
import me.wehrfritz.equilibrium.ui.theme.EquilibriumTheme

/**
 * Compose entry point, shared across Android / desktop / web. Mirrors the SwiftUI
 * `RootView`: hub onboarding until one is selected, then the tabbed main UI.
 */
@Composable
fun EquilibriumApp(
    store: KeyValueStore,
    discovery: HubDiscovery = NoOpHubDiscovery(),
) {
    val session = remember(store, discovery) {
        EquilibriumSession(
            repository = HubRepository(store),
            settings = AppSettings(store),
            widgetLayouts = WidgetLayoutStore(store),
            discovery = discovery,
        )
    }

    EquilibriumTheme {
        CompositionLocalProvider(LocalEquilibriumSession provides session) {
            val currentHub by session.currentHub.collectAsState()
            if (currentHub == null) {
                DiscoverHubsScreen()
            } else {
                MainScreen()
            }
        }
    }
}
