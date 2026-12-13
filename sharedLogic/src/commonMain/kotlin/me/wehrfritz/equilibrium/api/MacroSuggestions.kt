package me.wehrfritz.equilibrium.api

/** One suggested step of a macro: [command] of [device], followed by a wait of [delayMs] before the next step. */
data class MacroStepSuggestion(
    val device: Device,
    val command: Command,
    val delayMs: Int,
    val isToggle: Boolean = false,
)

const val POWER_DELAY_MS = 1000
const val INPUT_DELAY_MS = 500

/**
 * Suggests the steps of a scene's start macro for its [devices]: every device is powered on first, so they can boot
 * while the others start, and then the inputs are switched. A device is only asked to switch input if it has exactly
 * one input command, as picking between several is up to the user.
 */
fun suggestStartMacro(devices: List<Device>): List<MacroStepSuggestion> {
    val power = devices.mapNotNull { device ->
        val on = device.recordedCommand(RemoteButton.POWER_ON)
        val toggle = device.recordedCommand(RemoteButton.POWER_TOGGLE)
        (on ?: toggle)?.let { MacroStepSuggestion(device, it, POWER_DELAY_MS, isToggle = on == null) }
    }
    val inputs = devices.mapNotNull { device ->
        device.commandsIn(CommandGroupType.INPUT).filter { it.id != null }.singleOrNull()
            ?.let { MacroStepSuggestion(device, it, INPUT_DELAY_MS) }
    }
    return power + inputs
}

private fun Device.recordedCommand(button: RemoteButton): Command? =
    commands.orEmpty().firstOrNull { it.button == button && it.id != null }

/** The macro these steps make up, or null if there are none (the hub needs at least one command). The last step's delay is dropped, as nothing follows it. */
fun List<MacroStepSuggestion>.toMacro(name: String): Macro? {
    if (isEmpty()) return null
    return Macro(name = name, commandIds = map { it.command.id!! }, delays = dropLast(1).map { it.delayMs })
}

/**
 * This scene prepared to be sent as an update with the given macros. The hub treats an update as a full replacement:
 * fields left out are cleared, and the devices are rebuilt from [Scene.deviceIds]. Everything else is therefore
 * carried over. Other macros are left out, as the hub adds those to the scene rather than replacing them.
 */
fun Scene.forUpdate(
    startMacroId: Int? = this.startMacroId ?: startMacro?.id,
    stopMacroId: Int? = this.stopMacroId ?: stopMacro?.id,
): Scene = Scene(
    id = id,
    name = name,
    imageId = imageId ?: image?.id,
    symbol = symbol,
    bluetoothAddress = bluetoothAddress,
    keymap = keymap,
    deviceIds = deviceIds ?: devices.orEmpty().mapNotNull { it.id },
    startMacroId = startMacroId,
    stopMacroId = stopMacroId,
)
