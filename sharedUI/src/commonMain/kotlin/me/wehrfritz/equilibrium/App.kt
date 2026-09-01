package me.wehrfritz.equilibrium

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import me.wehrfritz.equilibrium.hub.HubRepository
import me.wehrfritz.equilibrium.ui.EquilibriumApp

/**
 * Tooling-friendly entry point backed by an in-memory repository. Real hosts build a
 * platform-specific [HubRepository] / discovery and call [EquilibriumApp] directly.
 */
@Composable
@Preview
fun App() {
    EquilibriumApp(repository = remember { HubRepository() })
}
