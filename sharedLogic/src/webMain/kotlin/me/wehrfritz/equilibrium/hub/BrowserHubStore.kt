package me.wehrfritz.equilibrium.hub

import kotlinx.browser.localStorage

/**
 * [HubStore] backed by the browser's `localStorage` — the web analog of
 * `NSUserDefaults` / `SharedPreferences`: synchronous string key/value that
 * survives reloads. Shared by the `js` and `wasmJs` targets.
 */
class BrowserHubStore(private val key: String = "equilibrium.currentHub") : HubStore {

    override fun loadCurrentHub(): DiscoveredService? =
        localStorage.getItem(key)?.let { DiscoveredService.fromRawValue(it) }

    override fun saveCurrentHub(service: DiscoveredService) {
        localStorage.setItem(key, service.toRawValue())
    }
}
