package me.wehrfritz.equilibrium

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import me.wehrfritz.equilibrium.storage.InMemoryKeyValueStore
import me.wehrfritz.equilibrium.ui.EquilibriumApp

/**
 * Tooling-friendly entry point backed by an in-memory store. Real hosts pass a
 * platform-specific store / discovery to [EquilibriumApp] directly.
 */
@Composable
@Preview
fun App() {
    EquilibriumApp(store = remember { InMemoryKeyValueStore() })
}
