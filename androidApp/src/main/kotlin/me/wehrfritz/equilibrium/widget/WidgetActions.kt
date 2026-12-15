package me.wehrfritz.equilibrium.widget

import android.content.Context
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import me.wehrfritz.equilibrium.hub.HubShortcutsApi

val SceneIdKey = ActionParameters.Key<Int>("sceneId")
val CommandIdKey = ActionParameters.Key<Int>("commandId")

/** Runs [block] against the widget's hub, then redraws every widget so the state shown is the hub's. */
private suspend fun Context.withHub(glanceId: GlanceId, refresh: Boolean = true, block: suspend (HubShortcutsApi) -> Unit) {
    val widgetId = GlanceAppWidgetManager(this).getAppWidgetId(glanceId)
    val hub = WidgetDataLoader.hub(this, WidgetConfigStore(this).hubId(widgetId))
    if (hub != null) {
        val api = HubShortcutsApi(hub)
        try {
            block(api)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // The redraw below shows the failure.
        } finally {
            api.close()
        }
    }
    if (refresh) refreshWidgets(this)
}

val VersionKey = longPreferencesKey("version")

/** Redraws every placed widget with fresh data from its hub. */
suspend fun refreshWidgets(context: Context) {
    GlanceAppWidgetManager(context).getGlanceIds(EquilibriumWidget::class.java).forEach { id ->
        updateAppWidgetState(context, id) { it[VersionKey] = System.nanoTime() }
        EquilibriumWidget().update(context, id)
    }
}

class StartSceneAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[SceneIdKey] ?: return
        context.withHub(glanceId) { it.startScene(id) }
    }
}

class StopSceneAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        context.withHub(glanceId) { it.stopCurrentScene() }
    }
}

class SendCommandAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[CommandIdKey] ?: return
        context.withHub(glanceId, refresh = false) { it.sendCommand(id) }
    }
}

class RefreshAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        refreshWidgets(context)
    }
}
