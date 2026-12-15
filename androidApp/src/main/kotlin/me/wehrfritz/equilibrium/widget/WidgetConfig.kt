package me.wehrfritz.equilibrium.widget

import android.content.Context

/** Which hub each widget instance talks to; picked in [WidgetConfigActivity]. */
class WidgetConfigStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("widget_config", Context.MODE_PRIVATE)

    fun hubId(widgetId: Int): String? = prefs.getString("$widgetId.hub", null)

    /** The scenes the idle widget lists; empty means all of the hub's scenes. */
    fun sceneIds(widgetId: Int): Set<Int> =
        prefs.getString("$widgetId.scenes", "").orEmpty().split(",").mapNotNull { it.toIntOrNull() }.toSet()

    fun save(widgetId: Int, hubId: String, sceneIds: Set<Int>) {
        prefs.edit().putString("$widgetId.hub", hubId).putString("$widgetId.scenes", sceneIds.joinToString(",")).apply()
    }

    fun remove(widgetId: Int) = prefs.edit().remove("$widgetId.hub").remove("$widgetId.scenes").apply()
}
