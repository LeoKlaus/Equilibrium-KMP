package me.wehrfritz.equilibrium.api

/**
 * An icon a slot can show, named by a stable [key] stored on the hub. Each app draws it with its
 * platform's own icon: [sfSymbol] on Apple platforms, the matching Material icon elsewhere.
 */
data class SlotSymbol(
    val key: String,
    val label: String,
    val category: String,
    val sfSymbol: String,
    val keywords: List<String> = emptyList(),
) {
    fun matches(query: String): Boolean {
        val terms = query.trim().lowercase().split(' ').filter { it.isNotEmpty() }
        val haystack = (listOf(label, key) + keywords).joinToString(" ").lowercase()
        return terms.all { it in haystack }
    }
}

object SlotSymbols {

    private fun symbol(category: String, key: String, label: String, sf: String, vararg keywords: String) =
        SlotSymbol(key, label, category, sf, keywords.toList())

    val all: List<SlotSymbol> = listOf(
        symbol("Power", "power", "Power", "power", "on", "off", "standby"),
        symbol("Power", "sleep", "Sleep", "moon.zzz.fill", "timer", "night"),
        symbol("Power", "restart", "Restart", "arrow.clockwise", "reboot", "refresh", "reload"),

        symbol("Navigation", "home", "Home", "house.fill"),
        symbol("Navigation", "back", "Back", "chevron.backward", "return"),
        symbol("Navigation", "menu", "Menu", "line.3.horizontal", "hamburger"),
        symbol("Navigation", "more", "More", "ellipsis", "options"),
        symbol("Navigation", "info", "Info", "info.circle", "information", "details"),
        symbol("Navigation", "search", "Search", "magnifyingglass", "find"),
        symbol("Navigation", "settings", "Settings", "gearshape.fill", "preferences", "options"),
        symbol("Navigation", "guide", "Guide", "list.bullet.rectangle", "epg", "programme", "schedule"),
        symbol("Navigation", "list", "List", "list.bullet"),
        symbol("Navigation", "grid", "Grid", "square.grid.2x2", "apps"),
        symbol("Navigation", "up", "Up", "chevron.up", "arrow"),
        symbol("Navigation", "down", "Down", "chevron.down", "arrow"),
        symbol("Navigation", "left", "Left", "chevron.left", "arrow"),
        symbol("Navigation", "right", "Right", "chevron.right", "arrow"),
        symbol("Navigation", "ok", "OK", "checkmark", "confirm", "select", "yes"),
        symbol("Navigation", "exit", "Exit", "xmark", "close", "cancel"),
        symbol("Navigation", "favorite", "Favorite", "star.fill", "star", "favourite"),

        symbol("Playback", "play", "Play", "play.fill", "start"),
        symbol("Playback", "pause", "Pause", "pause.fill", "hold"),
        symbol("Playback", "stop", "Stop", "stop.fill"),
        symbol("Playback", "record", "Record", "record.circle", "rec"),
        symbol("Playback", "rewind", "Rewind", "backward.fill", "back"),
        symbol("Playback", "fast_forward", "Fast forward", "forward.fill", "ahead"),
        symbol("Playback", "previous", "Previous", "backward.end.fill", "track", "skip"),
        symbol("Playback", "next", "Next", "forward.end.fill", "track", "skip"),
        symbol("Playback", "replay_10", "Back 10 seconds", "gobackward.10", "replay", "rewind", "skip"),
        symbol("Playback", "forward_10", "Forward 10 seconds", "goforward.10", "skip", "ahead"),
        symbol("Playback", "shuffle", "Shuffle", "shuffle", "random"),
        symbol("Playback", "repeat", "Repeat", "repeat", "loop"),
        symbol("Playback", "subtitles", "Subtitles", "captions.bubble", "captions", "cc"),
        symbol("Playback", "eject", "Eject", "eject.fill", "disc"),

        symbol("Sound & picture", "volume_up", "Volume up", "speaker.wave.3.fill", "louder"),
        symbol("Sound & picture", "volume_down", "Volume down", "speaker.wave.1.fill", "quieter"),
        symbol("Sound & picture", "mute", "Mute", "speaker.slash.fill", "silent", "off"),
        symbol("Sound & picture", "voice", "Voice", "waveform", "audio", "sound", "equalizer"),
        symbol("Sound & picture", "brightness", "Brightness", "sun.max.fill", "light", "picture"),
        symbol("Sound & picture", "dark", "Dark mode", "moon.fill", "night", "dim"),
        symbol("Sound & picture", "aspect_ratio", "Aspect ratio", "aspectratio", "zoom", "picture"),
        symbol("Sound & picture", "fullscreen", "Fullscreen", "arrow.up.left.and.arrow.down.right", "expand"),
        symbol("Sound & picture", "picture_in_picture", "Picture in picture", "pip", "pip", "window"),
        symbol("Sound & picture", "plus", "Plus", "plus", "add", "more", "increase"),
        symbol("Sound & picture", "minus", "Minus", "minus", "remove", "less", "decrease"),

        symbol("Inputs", "input", "Input", "arrow.right.to.line", "source", "switch"),
        symbol("Inputs", "hdmi", "HDMI", "cable.connector", "cable", "port"),
        symbol("Inputs", "usb", "USB", "cable.connector.horizontal", "cable", "port"),
        symbol("Inputs", "antenna", "Antenna", "antenna.radiowaves.left.and.right", "aerial", "tuner", "broadcast"),
        symbol("Inputs", "wifi", "Wi-Fi", "wifi", "wireless", "network", "internet"),
        symbol("Inputs", "cast", "Cast", "airplayvideo", "airplay", "stream"),
        symbol("Inputs", "mirror", "Screen mirroring", "rectangle.on.rectangle", "share", "cast"),

        symbol("Devices", "tv", "TV", "tv", "television", "screen", "display"),
        symbol("Devices", "speaker", "Speaker", "hifispeaker.fill", "soundbar", "audio", "hifi"),
        symbol("Devices", "headphones", "Headphones", "headphones", "audio"),
        symbol("Devices", "game", "Game console", "gamecontroller.fill", "gaming", "controller", "playstation", "xbox", "switch"),
        symbol("Devices", "computer", "Computer", "desktopcomputer", "pc", "desktop"),
        symbol("Devices", "laptop", "Laptop", "laptopcomputer", "computer", "notebook"),
        symbol("Devices", "streaming", "Streaming box", "appletv.fill", "apple tv", "set top", "player"),
        symbol("Devices", "disc", "Disc player", "opticaldisc.fill", "bluray", "dvd", "cd"),
        symbol("Devices", "radio", "Radio", "radio", "tuner"),
        symbol("Devices", "light", "Light", "lightbulb.fill", "lamp", "bulb"),
        symbol("Devices", "keyboard", "Keyboard", "keyboard", "type"),

        symbol("Content", "music", "Music", "music.note", "song", "audio"),
        symbol("Content", "movie", "Movies", "film", "film", "cinema", "video"),
        symbol("Content", "photo", "Photos", "photo", "pictures", "images"),
        symbol("Content", "microphone", "Microphone", "mic.fill", "voice", "podcast", "karaoke"),
        symbol("Content", "sports", "Sports", "sportscourt.fill", "football", "match"),
        symbol("Content", "news", "News", "newspaper.fill", "headlines"),
        symbol("Content", "theater", "Theater", "theatermasks.fill", "drama", "comedy"),
        symbol("Content", "language", "Language", "globe", "audio language", "world"),

        symbol("Other", "timer", "Timer", "timer", "clock", "countdown"),
        symbol("Other", "alarm", "Alarm", "alarm.fill", "clock", "wake"),
        symbol("Other", "lock", "Lock", "lock.fill", "secure", "child lock"),
        symbol("Other", "unlock", "Unlock", "lock.open.fill", "open"),
        symbol("Other", "help", "Help", "questionmark.circle", "question", "support"),
        symbol("Other", "warning", "Warning", "exclamationmark.triangle.fill", "alert", "caution"),
    )

    val categories: List<String> = all.map { it.category }.distinct()

    private val byKey = all.associateBy { it.key }

    fun find(key: String?): SlotSymbol? = key?.let(byKey::get)
}
