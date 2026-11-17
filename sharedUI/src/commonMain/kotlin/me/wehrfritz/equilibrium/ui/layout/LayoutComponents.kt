package me.wehrfritz.equilibrium.ui.layout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowLeft
import androidx.compose.material.icons.automirrored.filled.ArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import me.wehrfritz.equilibrium.api.Command
import me.wehrfritz.equilibrium.api.LayoutComponent
import me.wehrfritz.equilibrium.api.Slot

/** Resolves slots to the commands they trigger. A slot whose command is gone is shown disabled. */
@Immutable
internal class SlotActions(private val commands: Map<Int, Command>, private val onCommand: (Int) -> Unit) {
    fun isEnabled(slot: Slot?): Boolean = slot?.commandId?.let(commands::containsKey) == true

    fun label(slot: Slot): String = slot.label ?: slot.commandId?.let(commands::get)?.name.orEmpty()

    fun press(slot: Slot) {
        slot.commandId?.let(onCommand)
    }
}

@Composable
internal fun SlotButton(slot: Slot, actions: SlotActions, textSize: TextUnit, modifier: Modifier = Modifier) {
    FilledTonalButton(
        onClick = { actions.press(slot) },
        enabled = actions.isEnabled(slot),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(4.dp),
        modifier = modifier,
    ) {
        SlotLabel(actions.label(slot), textSize, maxLines = 2)
    }
}

@Composable
private fun SlotLabel(text: String, textSize: TextUnit, maxLines: Int = 1) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium.copy(fontSize = textSize),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun RockerView(rocker: LayoutComponent.Rocker, actions: SlotActions, textSize: TextUnit, modifier: Modifier = Modifier) {
    Surface(modifier, shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondaryContainer) {
        Column(Modifier.fillMaxSize()) {
            RockerSegment(rocker.plus, actions, Modifier.weight(1f)) { Icon(Icons.Filled.Add, "Up") }
            rocker.center?.let { slot ->
                RockerSegment(slot, actions, Modifier.weight(1f)) { SlotLabel(actions.label(slot), textSize) }
            }
            RockerSegment(rocker.minus, actions, Modifier.weight(1f)) { Icon(Icons.Filled.Remove, "Down") }
        }
    }
}

@Composable
private fun RockerSegment(slot: Slot?, actions: SlotActions, modifier: Modifier, content: @Composable () -> Unit) {
    Box(
        modifier.fillMaxWidth().clickable(enabled = actions.isEnabled(slot)) { slot?.let(actions::press) },
        contentAlignment = Alignment.Center,
    ) {
        if (slot != null) content()
    }
}

@Composable
internal fun DpadView(dpad: LayoutComponent.Dpad, actions: SlotActions, textSize: TextUnit, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth, maxHeight)
        val arrowSize = side * 0.2f
        val cornerSize = side * 0.22f

        Box(Modifier.size(side)) {
            Surface(
                Modifier.align(Alignment.Center).size(side * 0.8f),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Box(Modifier.fillMaxSize().padding(side * 0.03f)) {
                    DpadArrow(dpad.up, Icons.Filled.ArrowDropUp, "Up", actions, arrowSize, Modifier.align(Alignment.TopCenter))
                    DpadArrow(dpad.down, Icons.Filled.ArrowDropDown, "Down", actions, arrowSize, Modifier.align(Alignment.BottomCenter))
                    DpadArrow(dpad.left, Icons.AutoMirrored.Filled.ArrowLeft, "Left", actions, arrowSize, Modifier.align(Alignment.CenterStart))
                    DpadArrow(dpad.right, Icons.AutoMirrored.Filled.ArrowRight, "Right", actions, arrowSize, Modifier.align(Alignment.CenterEnd))
                    dpad.select?.let { slot ->
                        Surface(
                            onClick = { actions.press(slot) },
                            modifier = Modifier.align(Alignment.Center).size(side * 0.32f),
                            enabled = actions.isEnabled(slot),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Box(contentAlignment = Alignment.Center) { SlotLabel(actions.label(slot), textSize) }
                        }
                    }
                }
            }
            DpadCorner(dpad.topLeft, actions, textSize, cornerSize, Modifier.align(Alignment.TopStart))
            DpadCorner(dpad.topRight, actions, textSize, cornerSize, Modifier.align(Alignment.TopEnd))
            DpadCorner(dpad.bottomLeft, actions, textSize, cornerSize, Modifier.align(Alignment.BottomStart))
            DpadCorner(dpad.bottomRight, actions, textSize, cornerSize, Modifier.align(Alignment.BottomEnd))
        }
    }
}

@Composable
private fun DpadArrow(slot: Slot?, icon: ImageVector, description: String, actions: SlotActions, size: Dp, modifier: Modifier) {
    if (slot == null) return
    IconButton(onClick = { actions.press(slot) }, enabled = actions.isEnabled(slot), modifier = modifier.size(size)) {
        Icon(icon, description, Modifier.size(size))
    }
}

@Composable
private fun DpadCorner(slot: Slot?, actions: SlotActions, textSize: TextUnit, size: Dp, modifier: Modifier) {
    if (slot != null) SlotButton(slot, actions, textSize, modifier.size(size))
}
