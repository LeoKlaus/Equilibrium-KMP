package me.wehrfritz.equilibrium.api

/**
 * Ported from `Helpers/CustomHeader.swift` — a UI-editable HTTP header row for building
 * [Command.headers]. Swift carries a `UUID` for SwiftUI list identity; that is a UI
 * concern and is omitted here. Blank rows are kept, matching Swift.
 */
data class CustomHeader(
    val header: String = "",
    val value: String = "",
)

/**
 * Collapses header rows to the wire form (port of Swift's `toDictionary()`).
 * Duplicate names keep the last value — Swift's `Dictionary(uniqueKeysWithValues:)`
 * traps instead.
 */
fun List<CustomHeader>.toHeaderMap(): Map<String, String> =
    associate { it.header to it.value }

/** The reverse — for editing an existing command's headers. */
fun Map<String, String>.toCustomHeaders(): List<CustomHeader> =
    map { (header, value) -> CustomHeader(header, value) }
