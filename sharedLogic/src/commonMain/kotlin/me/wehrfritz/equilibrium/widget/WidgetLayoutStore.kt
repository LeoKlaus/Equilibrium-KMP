package me.wehrfritz.equilibrium.widget

import kotlinx.serialization.json.Json
import me.wehrfritz.equilibrium.storage.InMemoryKeyValueStore
import me.wehrfritz.equilibrium.storage.KeyValueStore

/**
 * Widget layouts kept on the device, one per hub, scene and widget size. Not reactive: a widget
 * process reads a fresh store each time, and the app reloads the widgets after saving.
 */
class WidgetLayoutStore(private val store: KeyValueStore = InMemoryKeyValueStore()) {

    private val json = Json { ignoreUnknownKeys = true }

    /** The saved layout, or null if none is configured (a layout without cells counts as none). */
    fun layout(hubId: String, sceneId: Int, size: WidgetSize): WidgetLayout? =
        store.getString(key(hubId, sceneId, size))
            ?.let { runCatching { json.decodeFromString<WidgetLayout>(it) }.getOrNull() }
            ?.fittedTo(size)
            ?.takeIf { it.cells.isNotEmpty() }

    fun save(hubId: String, sceneId: Int, size: WidgetSize, layout: WidgetLayout) {
        val fitted = layout.fittedTo(size)
        if (fitted.cells.isEmpty()) clear(hubId, sceneId, size)
        else store.putString(key(hubId, sceneId, size), json.encodeToString(WidgetLayout.serializer(), fitted))
    }

    fun clear(hubId: String, sceneId: Int, size: WidgetSize) = store.remove(key(hubId, sceneId, size))

    private fun key(hubId: String, sceneId: Int, size: WidgetSize) = "widgetLayout/$hubId/$sceneId/${size.key}"
}
