package me.wehrfritz.equilibrium.api

/**
 * Ported from `Extensions/RemoteButton+Categories.swift`.
 *
 * Groups the [RemoteButton] values into the sections a remote-control UI lays out,
 * with human-readable names. [displayName] strings are English defaults — a UI layer
 * can remap them for localization. Icons are a UI-layer concern and are not modelled here.
 */

/** Presentation order of the command groups (differs from enum declaration order). */
val commandGroupDisplayOrder: List<CommandGroupType> = listOf(
    CommandGroupType.POWER,
    CommandGroupType.VOLUME,
    CommandGroupType.NAVIGATION,
    CommandGroupType.TRANSPORT,
    CommandGroupType.CHANNEL,
    CommandGroupType.NUMERIC,
    CommandGroupType.INPUT,
    CommandGroupType.COLORED_BUTTONS,
    CommandGroupType.OTHER,
)

val CommandGroupType.displayName: String
    get() = when (this) {
        CommandGroupType.POWER -> "Power"
        CommandGroupType.VOLUME -> "Volume"
        CommandGroupType.NAVIGATION -> "Navigation"
        CommandGroupType.TRANSPORT -> "Transport"
        CommandGroupType.COLORED_BUTTONS -> "Color"
        CommandGroupType.CHANNEL -> "Channel"
        CommandGroupType.NUMERIC -> "Numbers"
        CommandGroupType.INPUT -> "Input"
        CommandGroupType.OTHER -> "Other"
    }

/** The [RemoteButton]s that belong to this group, in presentation order. */
val CommandGroupType.buttons: List<RemoteButton>
    get() = when (this) {
        CommandGroupType.POWER -> listOf(
            RemoteButton.POWER_TOGGLE, RemoteButton.POWER_ON, RemoteButton.POWER_OFF,
        )
        CommandGroupType.VOLUME -> listOf(
            RemoteButton.VOLUME_UP, RemoteButton.VOLUME_DOWN, RemoteButton.MUTE,
        )
        CommandGroupType.NAVIGATION -> listOf(
            RemoteButton.DIRECTION_UP, RemoteButton.DIRECTION_DOWN, RemoteButton.DIRECTION_LEFT,
            RemoteButton.DIRECTION_RIGHT, RemoteButton.SELECT, RemoteButton.BACK, RemoteButton.MENU,
            RemoteButton.EXIT, RemoteButton.GUIDE, RemoteButton.INFO, RemoteButton.HOME,
        )
        CommandGroupType.TRANSPORT -> listOf(
            RemoteButton.PLAYPAUSE, RemoteButton.PLAY, RemoteButton.PAUSE, RemoteButton.STOP,
            RemoteButton.FAST_FORWARD, RemoteButton.REWIND, RemoteButton.NEXT_TRACK,
            RemoteButton.PREVIOUS_TRACK, RemoteButton.RECORD,
        )
        CommandGroupType.COLORED_BUTTONS -> listOf(
            RemoteButton.GREEN, RemoteButton.RED, RemoteButton.BLUE, RemoteButton.YELLOW,
        )
        CommandGroupType.NUMERIC -> listOf(
            RemoteButton.NUMBER_ZERO, RemoteButton.NUMBER_ONE, RemoteButton.NUMBER_TWO,
            RemoteButton.NUMBER_THREE, RemoteButton.NUMBER_FOUR, RemoteButton.NUMBER_FIVE,
            RemoteButton.NUMBER_SIX, RemoteButton.NUMBER_SEVEN, RemoteButton.NUMBER_EIGHT,
            RemoteButton.NUMBER_NINE,
        )
        CommandGroupType.INPUT -> listOf(RemoteButton.OTHER)
        CommandGroupType.OTHER -> listOf(
            RemoteButton.BRIGHTNESS_UP, RemoteButton.BRIGHTNESS_DOWN, RemoteButton.TURN_ON,
            RemoteButton.TURN_OFF, RemoteButton.OTHER,
        )
        CommandGroupType.CHANNEL -> listOf(RemoteButton.CHANNEL_UP, RemoteButton.CHANNEL_DOWN)
    }

val RemoteButton.displayName: String
    get() = when (this) {
        RemoteButton.POWER_TOGGLE -> "Power toggle"
        RemoteButton.POWER_OFF -> "Power off"
        RemoteButton.POWER_ON -> "Power on"
        RemoteButton.VOLUME_UP -> "Volume up"
        RemoteButton.VOLUME_DOWN -> "Volume down"
        RemoteButton.MUTE -> "Mute"
        RemoteButton.DIRECTION_UP -> "Up"
        RemoteButton.DIRECTION_DOWN -> "Down"
        RemoteButton.DIRECTION_LEFT -> "Left"
        RemoteButton.DIRECTION_RIGHT -> "Right"
        RemoteButton.SELECT -> "Select"
        RemoteButton.GUIDE -> "Guide"
        RemoteButton.INFO -> "Info"
        RemoteButton.BACK -> "Back"
        RemoteButton.MENU -> "Menu"
        RemoteButton.HOME -> "Home"
        RemoteButton.EXIT -> "Exit"
        RemoteButton.PLAY -> "Play"
        RemoteButton.PAUSE -> "Pause"
        RemoteButton.PLAYPAUSE -> "Play/Pause"
        RemoteButton.STOP -> "Stop"
        RemoteButton.FAST_FORWARD -> "Fast Forward"
        RemoteButton.REWIND -> "Rewind"
        RemoteButton.NEXT_TRACK -> "Next Track"
        RemoteButton.PREVIOUS_TRACK -> "Previous Track"
        RemoteButton.RECORD -> "Record"
        RemoteButton.GREEN -> "Green"
        RemoteButton.RED -> "Red"
        RemoteButton.BLUE -> "Blue"
        RemoteButton.YELLOW -> "Yellow"
        RemoteButton.NUMBER_ZERO -> "0"
        RemoteButton.NUMBER_ONE -> "1"
        RemoteButton.NUMBER_TWO -> "2"
        RemoteButton.NUMBER_THREE -> "3"
        RemoteButton.NUMBER_FOUR -> "4"
        RemoteButton.NUMBER_FIVE -> "5"
        RemoteButton.NUMBER_SIX -> "6"
        RemoteButton.NUMBER_SEVEN -> "7"
        RemoteButton.NUMBER_EIGHT -> "8"
        RemoteButton.NUMBER_NINE -> "9"
        RemoteButton.CHANNEL_UP -> "Channel Up"
        RemoteButton.CHANNEL_DOWN -> "Channel Down"
        RemoteButton.BRIGHTNESS_UP -> "Brightness Up"
        RemoteButton.BRIGHTNESS_DOWN -> "Brightness Down"
        RemoteButton.TURN_ON -> "Turn On"
        RemoteButton.TURN_OFF -> "Turn Off"
        RemoteButton.OTHER -> "Other"
    }

/** A command group bundled with its display name and buttons — convenient for UI layout. */
data class RemoteButtonGroup(
    val type: CommandGroupType,
    val displayName: String,
    val buttons: List<RemoteButton>,
)

/** All groups in [commandGroupDisplayOrder], each with its buttons. */
val remoteButtonGroups: List<RemoteButtonGroup>
    get() = commandGroupDisplayOrder.map {
        RemoteButtonGroup(type = it, displayName = it.displayName, buttons = it.buttons)
    }
