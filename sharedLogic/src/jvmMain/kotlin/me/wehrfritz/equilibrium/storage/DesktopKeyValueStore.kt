package me.wehrfritz.equilibrium.storage

import java.util.prefs.Preferences

/** [KeyValueStore] backed by [java.util.prefs.Preferences] for the desktop (JVM) app. */
class DesktopKeyValueStore(
    private val prefs: Preferences = Preferences.userRoot().node("me/wehrfritz/equilibrium"),
) : KeyValueStore {

    override fun getString(key: String): String? = prefs.get(key, null)
    override fun putString(key: String, value: String) = prefs.put(key, value)
    override fun remove(key: String) = prefs.remove(key)
}
