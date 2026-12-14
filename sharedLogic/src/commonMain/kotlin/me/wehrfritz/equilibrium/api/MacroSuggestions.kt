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
const val POWER_OFF_DELAY_MS = 50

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
        device.inputCommands().singleOrNull()
            ?.let { MacroStepSuggestion(device, it, INPUT_DELAY_MS) }
    }
    return power + inputs
}

/** Suggests the steps of a scene's stop macro: every device is powered off, in the reverse order of the start macro. */
fun suggestStopMacro(devices: List<Device>): List<MacroStepSuggestion> = devices.asReversed().mapNotNull { device ->
    val off = device.recordedCommand(RemoteButton.POWER_OFF)
    val toggle = device.recordedCommand(RemoteButton.POWER_TOGGLE)
    (off ?: toggle)?.let { MacroStepSuggestion(device, it, POWER_OFF_DELAY_MS, isToggle = off == null) }
}

private fun Device.recordedCommand(button: RemoteButton): Command? =
    commands.orEmpty().firstOrNull { it.button == button && it.id != null }

/** A step for [command] of [device] with the usual wait for its kind: devices need longer to power on than to switch input. */
fun suggestStep(device: Device, command: Command): MacroStepSuggestion = MacroStepSuggestion(
    device = device,
    command = command,
    delayMs = if (command.commandGroup == CommandGroupType.POWER) POWER_DELAY_MS else INPUT_DELAY_MS,
    isToggle = command.button == RemoteButton.POWER_TOGGLE,
)

/** Like [suggestStep] for a stop macro, where devices powering off need no long wait. */
fun suggestStopStep(device: Device, command: Command): MacroStepSuggestion = suggestStep(device, command).let {
    if (command.commandGroup == CommandGroupType.POWER) it.copy(delayMs = POWER_OFF_DELAY_MS) else it
}

/** The commands of [device] that select an input. */
fun Device.inputCommands(): List<Command> = commandsIn(CommandGroupType.INPUT).filter { it.id != null }

/** The devices with several input commands, where [suggestStartMacro] leaves the choice to the user. */
fun List<Device>.withInputChoice(): List<Device> = filter { it.inputCommands().size > 1 }

/** The input command these steps select on [device], if any. */
fun List<MacroStepSuggestion>.inputOf(device: Device): Command? =
    firstOrNull { it.device.id == device.id && it.command.commandGroup == CommandGroupType.INPUT }?.command

/** These steps with [device]'s input step replaced by [command], added at the end if there was none, or removed if [command] is null. */
fun List<MacroStepSuggestion>.withInput(device: Device, command: Command?): List<MacroStepSuggestion> {
    val index = indexOfFirst { it.device.id == device.id && it.command.commandGroup == CommandGroupType.INPUT }
    val step = command?.let { suggestStep(device, it) }
    return when {
        index >= 0 && step != null -> toMutableList().also { it[index] = step.copy(delayMs = this[index].delayMs) }
        index >= 0 -> filterIndexed { i, _ -> i != index }
        step != null -> this + step
        else -> this
    }
}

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
    macroIds = emptyList(), // hub rejects null and appends listed macros
)

/** This scene prepared to be sent as an update that adds the macros with [macroIds]; see [forUpdate]. */
fun Scene.forAttaching(macroIds: List<Int>): Scene = forUpdate().copy(macroIds = macroIds)

/** The macros that can still be added to this scene as shortcuts: not its start or stop macro, and not added yet. */
fun List<Macro>.attachableTo(scene: Scene): List<Macro> {
    val taken = setOfNotNull(
        scene.startMacroId ?: scene.startMacro?.id,
        scene.stopMacroId ?: scene.stopMacro?.id,
    ) + scene.macros.orEmpty().mapNotNull { it.id }
    return filter { it.id != null && it.id !in taken }
}
