package me.wehrfritz.equilibrium.ui.devices

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.wehrfritz.equilibrium.api.Device
import me.wehrfritz.equilibrium.api.subtitle
import me.wehrfritz.equilibrium.ui.components.HubImage
import me.wehrfritz.equilibrium.ui.layout.symbolIcon

/** Ported from `Devices/DeviceListItem.swift`: image or type icon, name and subtitle. */
@Composable
fun DeviceListItem(device: Device) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            val image = device.image
            val symbol = device.symbol?.let(::symbolIcon)
            if (image != null) {
                HubImage(image, size = 44)
            } else {
                Icon(
                    symbol ?: device.type.icon,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Column(
            modifier = Modifier.padding(start = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                device.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (device.subtitle.isNotBlank()) {
                Text(
                    device.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
