package me.wehrfritz.equilibrium.api

/**
 * The [SlotSymbols] key whose icon stands for this button in lists of commands, or null for the colored and
 * numbered buttons, which the apps draw as a colored dot or the digit itself. Both platforms resolve the key to
 * their own icon, as they do for slot symbols.
 */
val RemoteButton.symbolKey: String?
    get() = when (this) {
        RemoteButton.POWER_TOGGLE, RemoteButton.POWER_ON, RemoteButton.POWER_OFF,
        RemoteButton.TURN_ON, RemoteButton.TURN_OFF -> "power"
        RemoteButton.VOLUME_UP -> "volume_up"
        RemoteButton.VOLUME_DOWN -> "volume_down"
        RemoteButton.MUTE -> "mute"
        RemoteButton.DIRECTION_UP, RemoteButton.CHANNEL_UP -> "up"
        RemoteButton.DIRECTION_DOWN, RemoteButton.CHANNEL_DOWN -> "down"
        RemoteButton.DIRECTION_LEFT -> "left"
        RemoteButton.DIRECTION_RIGHT -> "right"
        RemoteButton.SELECT -> "ok"
        RemoteButton.GUIDE -> "guide"
        RemoteButton.INFO -> "info"
        RemoteButton.BACK -> "back"
        RemoteButton.MENU -> "menu"
        RemoteButton.HOME -> "home"
        RemoteButton.EXIT -> "exit"
        RemoteButton.PLAY, RemoteButton.PLAYPAUSE -> "play"
        RemoteButton.PAUSE -> "pause"
        RemoteButton.STOP -> "stop"
        RemoteButton.FAST_FORWARD -> "fast_forward"
        RemoteButton.REWIND -> "rewind"
        RemoteButton.NEXT_TRACK -> "next"
        RemoteButton.PREVIOUS_TRACK -> "previous"
        RemoteButton.RECORD -> "record"
        RemoteButton.BRIGHTNESS_UP, RemoteButton.BRIGHTNESS_DOWN -> "brightness"
        RemoteButton.OTHER -> "more"
        RemoteButton.GREEN, RemoteButton.RED, RemoteButton.BLUE, RemoteButton.YELLOW,
        RemoteButton.NUMBER_ZERO, RemoteButton.NUMBER_ONE, RemoteButton.NUMBER_TWO, RemoteButton.NUMBER_THREE,
        RemoteButton.NUMBER_FOUR, RemoteButton.NUMBER_FIVE, RemoteButton.NUMBER_SIX, RemoteButton.NUMBER_SEVEN,
        RemoteButton.NUMBER_EIGHT, RemoteButton.NUMBER_NINE -> null
    }

/** The digit a numbered button stands for, else null. */
val RemoteButton.digit: Int?
    get() = when (this) {
        RemoteButton.NUMBER_ZERO -> 0
        RemoteButton.NUMBER_ONE -> 1
        RemoteButton.NUMBER_TWO -> 2
        RemoteButton.NUMBER_THREE -> 3
        RemoteButton.NUMBER_FOUR -> 4
        RemoteButton.NUMBER_FIVE -> 5
        RemoteButton.NUMBER_SIX -> 6
        RemoteButton.NUMBER_SEVEN -> 7
        RemoteButton.NUMBER_EIGHT -> 8
        RemoteButton.NUMBER_NINE -> 9
        else -> null
    }
