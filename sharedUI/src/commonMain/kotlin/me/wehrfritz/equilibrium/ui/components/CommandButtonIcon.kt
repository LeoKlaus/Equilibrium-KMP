package me.wehrfritz.equilibrium.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.wehrfritz.equilibrium.api.RemoteButton
import me.wehrfritz.equilibrium.api.digit
import me.wehrfritz.equilibrium.api.symbolKey
import me.wehrfritz.equilibrium.ui.layout.symbolIcon

/** The icon for a command's [button] in lists: its catalogue symbol, a colored dot, or the digit it stands for. */
@Composable
fun CommandButtonIcon(button: RemoteButton, modifier: Modifier = Modifier) {
    val tint = MaterialTheme.colorScheme.primary
    Box(modifier.size(28.dp), contentAlignment = Alignment.Center) {
        val symbol = button.symbolKey?.let(::symbolIcon)
        val dot = when (button) {
            RemoteButton.GREEN -> Color(0xFF34C759)
            RemoteButton.RED -> Color(0xFFFF3B30)
            RemoteButton.BLUE -> Color(0xFF007AFF)
            RemoteButton.YELLOW -> Color(0xFFFFCC00)
            else -> null
        }
        when {
            symbol != null -> Icon(symbol, contentDescription = null, tint = tint)
            dot != null -> Box(Modifier.size(18.dp).clip(CircleShape).background(dot))
            button.digit != null -> Text("${button.digit}", color = tint, fontWeight = FontWeight.Bold)
        }
    }
}
