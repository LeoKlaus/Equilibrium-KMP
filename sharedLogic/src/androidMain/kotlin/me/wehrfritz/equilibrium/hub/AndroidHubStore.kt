package me.wehrfritz.equilibrium.hub

import android.content.Context

/** [HubStore] backed by [android.content.SharedPreferences]. */
class AndroidHubStore(context: Context) : HubStore {

    private val key = "currentHub"
    private val prefs = context.applicationContext
        .getSharedPreferences("equilibrium_hub", Context.MODE_PRIVATE)

    override fun loadCurrentHub(): DiscoveredService? =
        prefs.getString(key, null)?.let { DiscoveredService.fromRawValue(it) }

    override fun saveCurrentHub(service: DiscoveredService) {
        prefs.edit().putString(key, service.toRawValue()).apply()
    }
}
