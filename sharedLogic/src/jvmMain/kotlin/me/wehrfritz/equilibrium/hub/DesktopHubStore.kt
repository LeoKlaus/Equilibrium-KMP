package me.wehrfritz.equilibrium.hub

import java.util.prefs.Preferences

/** [HubStore] backed by [java.util.prefs.Preferences] for the desktop (JVM) app. */
class DesktopHubStore(private val key: String = "currentHub") : HubStore {

    private val prefs: Preferences = Preferences.userRoot().node("me/wehrfritz/equilibrium")

    override fun loadCurrentHub(): DiscoveredService? =
        prefs.get(key, null)?.let { DiscoveredService.fromRawValue(it) }

    override fun saveCurrentHub(service: DiscoveredService) {
        prefs.put(key, service.toRawValue())
    }
}
