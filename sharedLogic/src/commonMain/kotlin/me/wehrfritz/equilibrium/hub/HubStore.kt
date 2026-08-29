package me.wehrfritz.equilibrium.hub

/**
 * Persistence for the currently selected hub. Swift used an app-group
 * `UserDefaults(suiteName:)`; `commonMain` has no such thing, so platform code
 * supplies an implementation (iOS `NSUserDefaults(suiteName:)`, Android
 * `SharedPreferences`, or a `multiplatform-settings` wrapper).
 *
 * Only `currentHub` lives here — the `connectedHubs` list is UI-layer state in
 * the Swift app and is not touched by [HubConnectionHandler].
 */
interface HubStore {
    fun loadCurrentHub(): DiscoveredService?
    fun saveCurrentHub(service: DiscoveredService)
}

/** No-persistence default so the handler is usable in tests and previews. */
class InMemoryHubStore(initial: DiscoveredService? = null) : HubStore {
    private var current: DiscoveredService? = initial
    override fun loadCurrentHub(): DiscoveredService? = current
    override fun saveCurrentHub(service: DiscoveredService) { current = service }
}
