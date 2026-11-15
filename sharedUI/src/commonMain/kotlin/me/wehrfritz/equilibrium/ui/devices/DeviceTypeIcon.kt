package me.wehrfritz.equilibrium.ui.devices

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Tv
import androidx.compose.ui.graphics.vector.ImageVector
import me.wehrfritz.equilibrium.api.DeviceType

/** Material icon per device type (the SwiftUI app uses SF Symbols). */
val DeviceType.icon: ImageVector
    get() = when (this) {
        DeviceType.DISPLAY -> Icons.Filled.Tv
        DeviceType.AMPLIFIER -> Icons.Filled.Speaker
        DeviceType.PLAYER -> Icons.Filled.PlayCircle
        DeviceType.INTEGRATION -> Icons.Filled.Extension
        DeviceType.OTHER -> Icons.Filled.Memory
    }
