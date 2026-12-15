package me.wehrfritz.equilibrium.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeout
import me.wehrfritz.equilibrium.api.Scene
import me.wehrfritz.equilibrium.api.SlotSymbols
import me.wehrfritz.equilibrium.hub.DiscoveredService
import me.wehrfritz.equilibrium.hub.HubRepository
import me.wehrfritz.equilibrium.hub.HubShortcutsApi
import me.wehrfritz.equilibrium.storage.AndroidKeyValueStore
import me.wehrfritz.equilibrium.storage.AppSettings
import me.wehrfritz.equilibrium.ui.layout.symbolIcon
import me.wehrfritz.equilibrium.widget.WidgetLayout
import me.wehrfritz.equilibrium.widget.WidgetLayoutStore
import me.wehrfritz.equilibrium.widget.WidgetSize

/** Everything one widget render needs; fetched up front because widgets can't load anything while drawing. */
sealed interface WidgetData {
    data object NoHub : WidgetData
    data class Failed(val hubName: String) : WidgetData
    data class Idle(val hubName: String, val scenes: List<Scene>) : WidgetData
    data class Active(
        val hubName: String,
        val scene: Scene,
        val layouts: Map<WidgetSize, WidgetLayout>,
        val images: Map<Int, Bitmap>,
        val symbols: Map<String, Bitmap>,
    ) : WidgetData
}

object WidgetDataLoader {
    private const val ICON_PX = 96

    fun hub(context: Context, hubId: String?): DiscoveredService? {
        if (hubId == null) return null
        return HubRepository(AndroidKeyValueStore(context)).hubs.value.firstOrNull { it.id == hubId }
    }

    suspend fun load(context: Context, widgetId: Int): WidgetData {
        val config = WidgetConfigStore(context)
        val hub = hub(context, config.hubId(widgetId)) ?: return WidgetData.NoHub
        val sceneIds = config.sceneIds(widgetId)
        val api = HubShortcutsApi(hub)
        return try {
            withTimeout(10_000) { fetch(context, hub, api, sceneIds) }
        } catch (e: kotlinx.coroutines.CancellationException) {
            if (e is kotlinx.coroutines.TimeoutCancellationException) WidgetData.Failed(hub.name) else throw e
        } catch (_: Exception) {
            WidgetData.Failed(hub.name)
        } finally {
            api.close()
        }
    }

    private suspend fun fetch(context: Context, hub: DiscoveredService, api: HubShortcutsApi, sceneIds: Set<Int>): WidgetData {
        val store = AndroidKeyValueStore(context)
        val running = api.status().currentScene
        val sceneId = running?.id ?: return WidgetData.Idle(hub.name, api.scenes().filter { sceneIds.isEmpty() || it.id in sceneIds })

        val layouts = WidgetLayoutStore(store).let { layouts ->
            WidgetSize.entries.mapNotNull { size -> layouts.layout(hub.id, sceneId, size)?.let { size to it } }.toMap()
        }
        val slots = layouts.values.flatMap { it.cells.map { cell -> cell.slot } }
        val invert = AppSettings(store).invertImagesInDarkMode.value && context.isNight()

        val images = coroutineScope {
            slots.mapNotNull { it.iconId }.distinct().map { id ->
                async { runCatching { id to api.image(id).toWidgetBitmap(ICON_PX, invert) }.getOrNull() }
            }.mapNotNull { it.await() }.mapNotNull { (id, bitmap) -> bitmap?.let { id to it } }.toMap()
        }
        val symbols = slots.filter { it.iconId == null }.mapNotNull { it.symbol }.distinct()
            .mapNotNull { key -> symbolIcon(key)?.let { key to it.toBitmap(ICON_PX) } }.toMap()

        return WidgetData.Active(hub.name, running, layouts, images, symbols)
    }

    private fun Context.isNight() =
        resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
}
