package me.wehrfritz.equilibrium.hub

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import me.wehrfritz.equilibrium.storage.InMemoryKeyValueStore
import me.wehrfritz.equilibrium.storage.KeyValueStore

/**
 * The inventory of configured hubs plus the currently selected one, persisted as
 * JSON via a [KeyValueStore]. Mirrors the original app's `connectedHubs` +
 * `currentHub` split.
 *
 * [hubs] and [currentHub] are kept in sync with the store on every mutating call.
 * The store itself is not reactive, so changes made to it from outside this
 * instance are not reflected until the next process launch — fine for this app.
 */
class HubRepository internal constructor(
    private val store: KeyValueStore,
    private val json: Json,
) {
    constructor(store: KeyValueStore = InMemoryKeyValueStore()) :
        this(store, Json { ignoreUnknownKeys = true })

    private val listSerializer = ListSerializer(DiscoveredService.serializer())

    private val _hubs = MutableStateFlow(readHubs())
    val hubs: StateFlow<List<DiscoveredService>> = _hubs.asStateFlow()

    private val _currentHub = MutableStateFlow(readCurrentHub())
    val currentHub: StateFlow<DiscoveredService?> = _currentHub.asStateFlow()

    /** Adds [service] to the inventory (replacing any entry with the same id). */
    fun addHub(service: DiscoveredService) {
        val updated = _hubs.value.filterNot { it.id == service.id } + service
        _hubs.value = updated
        persistHubs(updated)
    }

    /** Removes [service]; clears the selection if it was the current hub. */
    fun removeHub(service: DiscoveredService) {
        val updated = _hubs.value.filterNot { it.id == service.id }
        _hubs.value = updated
        persistHubs(updated)
        if (_currentHub.value?.id == service.id) clearCurrent()
    }

    /** Adds [service] if absent and makes it the current hub. */
    fun selectHub(service: DiscoveredService) {
        addHub(service)
        _currentHub.value = service
        store.putString(KEY_CURRENT_ID, service.id)
    }

    /** Deselects the current hub without removing it from the inventory. */
    fun clearCurrent() {
        _currentHub.value = null
        store.remove(KEY_CURRENT_ID)
    }

    private fun readHubs(): List<DiscoveredService> =
        store.getString(KEY_HUBS)
            ?.let { runCatching { json.decodeFromString(listSerializer, it) }.getOrNull() }
            ?: emptyList()

    private fun readCurrentHub(): DiscoveredService? {
        val id = store.getString(KEY_CURRENT_ID) ?: return null
        return readHubs().firstOrNull { it.id == id }
    }

    private fun persistHubs(hubs: List<DiscoveredService>) {
        store.putString(KEY_HUBS, json.encodeToString(listSerializer, hubs))
    }

    private companion object {
        const val KEY_HUBS = "hubs"
        const val KEY_CURRENT_ID = "currentHubId"
    }
}
