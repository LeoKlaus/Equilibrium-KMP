package me.wehrfritz.equilibrium.hub

import platform.Foundation.NSUserDefaults

/**
 * [HubStore] backed by `NSUserDefaults` (iOS + macOS).
 *
 * Default is the standard defaults. Pass an app-group [suiteName]
 * (e.g. `"group.me.wehrfritz.equilibrium"`) to share the selection with the
 * existing SwiftUI app — the key (`currentHub`) and JSON-string format match
 * what that app writes.
 */
class AppleHubStore(private val suiteName: String?) : HubStore {

    constructor() : this(null)

    private val key = "currentHub"
    private val defaults: NSUserDefaults =
        suiteName?.let { NSUserDefaults(suiteName = it) } ?: NSUserDefaults.standardUserDefaults

    override fun loadCurrentHub(): DiscoveredService? =
        defaults.stringForKey(key)?.let { DiscoveredService.fromRawValue(it) }

    override fun saveCurrentHub(service: DiscoveredService) {
        defaults.setObject(service.toRawValue(), forKey = key)
    }
}
