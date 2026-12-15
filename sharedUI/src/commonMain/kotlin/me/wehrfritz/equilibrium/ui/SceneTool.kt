package me.wehrfritz.equilibrium.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import me.wehrfritz.equilibrium.api.Scene

/** An extra screen a host adds to a scene's edit menu. Hosts for platforms that don't support it pass none. */
class SceneTool(val label: String, val content: @Composable (scene: Scene, onBack: () -> Unit) -> Unit)

val LocalSceneTools = staticCompositionLocalOf<List<SceneTool>> { emptyList() }
