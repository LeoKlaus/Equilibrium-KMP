package me.wehrfritz.equilibrium.storage

import kotlinx.browser.localStorage

/** [KeyValueStore] backed by the browser's `localStorage` (shared by `js` and `wasmJs`). */
class BrowserKeyValueStore : KeyValueStore {
    override fun getString(key: String): String? = localStorage.getItem(key)
    override fun putString(key: String, value: String) = localStorage.setItem(key, value)
    override fun remove(key: String) = localStorage.removeItem(key)
}
