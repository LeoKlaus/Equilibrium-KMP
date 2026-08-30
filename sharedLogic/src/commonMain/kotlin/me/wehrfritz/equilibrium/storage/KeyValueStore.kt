package me.wehrfritz.equilibrium.storage

/**
 * A minimal synchronous string key/value store — the shared abstraction over
 * `NSUserDefaults` / `SharedPreferences` / `java.util.prefs.Preferences` /
 * `localStorage`. General-purpose: hub selection, app settings, etc.
 *
 * Not reactive. Consumers that need change notifications keep their own
 * [kotlinx.coroutines.flow.StateFlow] and update it on write (see `HubRepository`).
 * External writes to the same underlying store (another process/tab) are therefore
 * not observed — acceptable for this app.
 */
interface KeyValueStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
}

/** In-memory [KeyValueStore] for tests and previews. */
class InMemoryKeyValueStore(initial: Map<String, String> = emptyMap()) : KeyValueStore {
    private val map = initial.toMutableMap()
    override fun getString(key: String): String? = map[key]
    override fun putString(key: String, value: String) { map[key] = value }
    override fun remove(key: String) { map.remove(key) }
}
