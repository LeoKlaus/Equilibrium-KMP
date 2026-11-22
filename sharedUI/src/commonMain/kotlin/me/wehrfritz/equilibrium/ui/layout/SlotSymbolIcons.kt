package me.wehrfritz.equilibrium.ui.layout

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.wehrfritz.equilibrium.ui.components.HubGlyph
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.Input
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Eject
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PictureInPicture
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsInputAntenna
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Sports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import me.wehrfritz.equilibrium.api.Slot

/** The Material icon standing in for the catalogue symbol under [key] (its SF Symbol on Apple platforms). */
internal fun symbolIcon(key: String): ImageVector? = when (key) {
    "power" -> Icons.Filled.PowerSettingsNew
    "sleep" -> Icons.Filled.Bedtime
    "restart" -> Icons.Filled.Refresh

    "home" -> Icons.Filled.Home
    "back" -> Icons.AutoMirrored.Filled.ArrowBack
    "menu" -> Icons.Filled.Menu
    "more" -> Icons.Filled.MoreHoriz
    "info" -> Icons.Filled.Info
    "search" -> Icons.Filled.Search
    "settings" -> Icons.Filled.Settings
    "guide" -> Icons.AutoMirrored.Filled.ViewList
    "list" -> Icons.AutoMirrored.Filled.List
    "grid" -> Icons.Filled.GridView
    "up" -> Icons.Filled.KeyboardArrowUp
    "down" -> Icons.Filled.KeyboardArrowDown
    "left" -> Icons.Filled.KeyboardArrowLeft
    "right" -> Icons.Filled.KeyboardArrowRight
    "ok" -> Icons.Filled.Check
    "exit" -> Icons.Filled.Close
    "favorite" -> Icons.Filled.Star

    "play" -> Icons.Filled.PlayArrow
    "pause" -> Icons.Filled.Pause
    "stop" -> Icons.Filled.Stop
    "record" -> Icons.Filled.FiberManualRecord
    "rewind" -> Icons.Filled.FastRewind
    "fast_forward" -> Icons.Filled.FastForward
    "previous" -> Icons.Filled.SkipPrevious
    "next" -> Icons.Filled.SkipNext
    "replay_10" -> Icons.Filled.Replay10
    "forward_10" -> Icons.Filled.Forward10
    "shuffle" -> Icons.Filled.Shuffle
    "repeat" -> Icons.Filled.Repeat
    "subtitles" -> Icons.Filled.Subtitles
    "eject" -> Icons.Filled.Eject

    "volume_up" -> Icons.AutoMirrored.Filled.VolumeUp
    "volume_down" -> Icons.AutoMirrored.Filled.VolumeDown
    "mute" -> Icons.AutoMirrored.Filled.VolumeOff
    "voice" -> Icons.Filled.GraphicEq
    "brightness" -> Icons.Filled.LightMode
    "dark" -> Icons.Filled.DarkMode
    "aspect_ratio" -> Icons.Filled.AspectRatio
    "fullscreen" -> Icons.Filled.Fullscreen
    "picture_in_picture" -> Icons.Filled.PictureInPicture
    "plus" -> Icons.Filled.Add
    "minus" -> Icons.Filled.Remove

    "input" -> Icons.AutoMirrored.Filled.Input
    "hdmi" -> Icons.Filled.Cable
    "usb" -> Icons.Filled.Usb
    "antenna" -> Icons.Filled.SettingsInputAntenna
    "wifi" -> Icons.Filled.Wifi
    "cast" -> Icons.Filled.Cast
    "mirror" -> Icons.Filled.ScreenShare

    "tv" -> Icons.Filled.Tv
    "speaker" -> Icons.Filled.Speaker
    "headphones" -> Icons.Filled.Headphones
    "game" -> Icons.Filled.SportsEsports
    "computer" -> Icons.Filled.Computer
    "laptop" -> Icons.Filled.Laptop
    "streaming" -> Icons.Filled.Tv
    "disc" -> Icons.Filled.Album
    "radio" -> Icons.Filled.Radio
    "light" -> Icons.Filled.Lightbulb
    "keyboard" -> Icons.Filled.Keyboard

    "music" -> Icons.Filled.MusicNote
    "movie" -> Icons.Filled.Movie
    "photo" -> Icons.Filled.Photo
    "microphone" -> Icons.Filled.Mic
    "sports" -> Icons.Filled.Sports
    "news" -> Icons.Filled.Newspaper
    "theater" -> Icons.Filled.TheaterComedy
    "language" -> Icons.Filled.Language

    "timer" -> Icons.Filled.Timer
    "alarm" -> Icons.Filled.Alarm
    "lock" -> Icons.Filled.Lock
    "unlock" -> Icons.Filled.LockOpen
    "help" -> Icons.AutoMirrored.Filled.Help
    "warning" -> Icons.Filled.Warning
    else -> null
}

/** The icon a slot's symbol stands for, if it has one this app knows. */
internal fun slotIcon(slot: Slot?): ImageVector? = slot?.symbol?.let(::symbolIcon)

/** Whether [slot] draws an icon (hub image or known symbol) instead of its label. */
internal fun hasSlotIcon(slot: Slot?): Boolean = slot?.iconId != null || slotIcon(slot) != null

/** A slot's hub image if it has one, else its symbol, else [fallback]. */
@Composable
internal fun SlotIcon(slot: Slot?, description: String?, size: Dp = 24.dp, modifier: Modifier = Modifier, fallback: ImageVector? = null) {
    val iconId = slot?.iconId
    val vector = slotIcon(slot) ?: fallback
    when {
        iconId != null -> HubGlyph(iconId, description, size, modifier)
        vector != null -> Icon(vector, description, modifier.size(size))
    }
}
