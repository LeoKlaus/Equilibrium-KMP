package me.wehrfritz.equilibrium.hub

import kotlinx.serialization.Serializable

/**
 * Ported from `BonjourDiscovery/DiscoveredService.swift`. The value type is shared;
 * the actual mDNS/NSD discovery that produces these stays platform-specific.
 *
 * `@Serializable` so `HubRepository` can persist the saved-hub list.
 */
@Serializable
data class DiscoveredService(
    val name: String,
    val host: String,
    val port: Int = 8000,
) {
    /** Matches Swift's `Identifiable` conformance; not serialized. */
    val id: String get() = name + host + port.toString()
}
