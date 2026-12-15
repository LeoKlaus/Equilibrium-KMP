package me.wehrfritz.equilibrium.ui

import me.wehrfritz.equilibrium.storage.KeyValueStore
import me.wehrfritz.equilibrium.ui.scenes.WidgetLayoutScreen
import me.wehrfritz.equilibrium.widget.WidgetLayoutStore

/** The scene menu entry that edits the buttons a home screen widget shows for the scene. */
fun widgetLayoutTool(store: KeyValueStore) =
    SceneTool("Edit widget layout") { scene, onBack -> WidgetLayoutScreen(scene, WidgetLayoutStore(store), onBack) }
