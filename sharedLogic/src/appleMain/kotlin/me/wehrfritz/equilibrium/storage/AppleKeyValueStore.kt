package me.wehrfritz.equilibrium.storage

import platform.Foundation.NSUserDefaults

/**
 * [KeyValueStore] backed by `NSUserDefaults`. Pass an app-group [suiteName]
 * (e.g. `"group.me.wehrfritz.equilibrium"`) to share with the existing SwiftUI app.
 */
class AppleKeyValueStore(suiteName: String? = null) : KeyValueStore {

    private val defaults: NSUserDefaults =
        suiteName?.let { NSUserDefaults(suiteName = it) } ?: NSUserDefaults.standardUserDefaults

    override fun getString(key: String): String? = defaults.stringForKey(key)
    override fun putString(key: String, value: String) = defaults.setObject(value, forKey = key)
    override fun remove(key: String) = defaults.removeObjectForKey(key)
}
