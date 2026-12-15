package me.wehrfritz.equilibrium.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import me.wehrfritz.equilibrium.hub.DiscoveredService
import me.wehrfritz.equilibrium.hub.HubDiscovery
import me.wehrfritz.equilibrium.hub.HubRepository
import me.wehrfritz.equilibrium.hub.NoOpHubDiscovery
import me.wehrfritz.equilibrium.storage.AppSettings
import me.wehrfritz.equilibrium.storage.KeyValueStore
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
    sceneTools: List<SceneTool> = emptyList(),
    defaultHub: DiscoveredService? = null,
) {
    val session = remember(store, discovery) {
        val repository = HubRepository(store)
        if (defaultHub != null && repository.currentHub.value == null) repository.selectHub(defaultHub)
        EquilibriumSession(
            repository = repository,
            settings = AppSettings(store),
            discovery = discovery,
        )
    }

    EquilibriumTheme {
        CompositionLocalProvider(LocalEquilibriumSession provides session, LocalSceneTools provides sceneTools) {
            val currentHub by session.currentHub.collectAsState()
            if (currentHub == null) {
                DiscoverHubsScreen()
            } else {
                MainScreen()
            }
        }
    }
}
