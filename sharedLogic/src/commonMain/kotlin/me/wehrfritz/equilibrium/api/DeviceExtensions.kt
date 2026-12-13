package me.wehrfritz.equilibrium.api

import me.wehrfritz.equilibrium.util.spacedString

/** Ported from `Extensions/DeviceType+Image.swift` (the display name; icons stay per-UI). */
val DeviceType.displayName: String
    get() = when (this) {
        DeviceType.DISPLAY -> "Display"
        DeviceType.AMPLIFIER -> "Amplifier"
        DeviceType.PLAYER -> "Player"
        DeviceType.INTEGRATION -> "Integration"
        DeviceType.OTHER -> "Other"
    }

/** A few typical devices of the type, to help choosing one. */
val DeviceType.examples: String
    get() = when (this) {
        DeviceType.DISPLAY -> "e.g. TV, projector"
        DeviceType.AMPLIFIER -> "e.g. AV receiver, soundbar"
        DeviceType.PLAYER -> "e.g. Apple TV, Roku, Playstation"
        DeviceType.INTEGRATION -> "e.g. lights, shades"
        DeviceType.OTHER -> "Everything else"
    }

/** Order shown in pickers, matching the Swift `allCases`. */
val deviceTypeDisplayOrder: List<DeviceType> = listOf(
    DeviceType.DISPLAY,
    DeviceType.AMPLIFIER,
    DeviceType.PLAYER,
    DeviceType.INTEGRATION,
    DeviceType.OTHER,
)

/** "Manufacturer Model" for list rows. */
val Device.subtitle: String get() = spacedString(manufacturer, model)

/** Id of the first command bound to [button], if any. */
fun Device.commandId(button: RemoteButton): Int? = commands?.firstOrNull { it.button == button }?.id

/** Command used to switch the device on: explicit power-on, else the toggle. */
val Device.powerOnCommandId: Int? get() = commandId(RemoteButton.POWER_ON) ?: commandId(RemoteButton.POWER_TOGGLE)

/** Command used to switch the device off: explicit power-off, else the toggle. */
val Device.powerOffCommandId: Int? get() = commandId(RemoteButton.POWER_OFF) ?: commandId(RemoteButton.POWER_TOGGLE)
