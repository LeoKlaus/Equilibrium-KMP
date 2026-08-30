package me.wehrfritz.equilibrium.api

/**
 * Ported from `Helpers/BluetoothActionType.swift` — pickers for the Bluetooth key of a
 * `bluetooth`-type command. [wireValue] is what goes into [Command.btAction] /
 * [Command.btMediaAction]; [displayName]s are English defaults for a UI to localize.
 */

/** UI toggle between the regular-key and media-key pickers (no wire representation). */
enum class BluetoothActionType(val displayName: String) {
    REGULAR_KEY("Regular Key"),
    MEDIA_KEY("Media Key"),
}

/** Common HID keys for [Command.btAction]. */
enum class CommonBluetoothKey(val wireValue: String, val displayName: String) {
    ESC("KEY_ESC", "Escape"),
    ENTER("KEY_ENTER", "Enter"),
    UP("KEY_UP", "Up"),
    DOWN("KEY_DOWN", "Down"),
    LEFT("KEY_LEFT", "Left"),
    RIGHT("KEY_RIGHT", "Right"),
    OTHER("other", "Other"),
    ;

    companion object {
        /** `null` for an unknown value — Swift falls back to [OTHER] at the call site. */
        fun fromWireValue(value: String?): CommonBluetoothKey? =
            entries.firstOrNull { it.wireValue == value }
    }
}

/** Media / consumer-control keys for [Command.btMediaAction]. */
enum class BluetoothMediaKey(val wireValue: String, val displayName: String) {
    PLAY("KEY_PLAY", "Play"),
    PAUSE("KEY_PAUSE", "Pause"),
    PLAY_PAUSE("KEY_PLAY_PAUSE", "Play/Pause"),
    FAST_FORWARD("KEY_FAST_FORWARD", "Fast Forward"),
    REWIND("KEY_REWIND", "Rewind"),
    NEXT_TRACK("KEY_NEXT_TRACK", "Next Track"),
    PREVIOUS_TRACK("KEY_PREVIOUS_TRACK", "Previous Track"),
    STOP("KEY_STOP", "Stop"),
    MENU("KEY_MENU", "Menu"),
    VOLUME_UP("KEY_VOLUME_UP", "Volume Up"),
    VOLUME_DOWN("KEY_VOLUME_DOWN", "Volume Down"),
    MUTE("KEY_MUTE", "Mute"),
    POWER("KEY_POWER", "Power"),
    MENU_PICK("KEY_MENU_PICK", "Menu Select"),
    SEARCH("KEY_AC_SEARCH", "Search"),
    HOME("KEY_AC_HOME", "Home"),
    ;

    companion object {
        /** `null` for an unknown value — Swift falls back to [PLAY] at the call site. */
        fun fromWireValue(value: String?): BluetoothMediaKey? =
            entries.firstOrNull { it.wireValue == value }
    }
}
