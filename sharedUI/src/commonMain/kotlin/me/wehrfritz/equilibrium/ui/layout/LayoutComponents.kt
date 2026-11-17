package me.wehrfritz.equilibrium.ui.layout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import me.wehrfritz.equilibrium.api.Command
import me.wehrfritz.equilibrium.api.LayoutComponent
import me.wehrfritz.equilibrium.api.RemoteButton
import me.wehrfritz.equilibrium.api.Slot

/** Resolves slots to the commands they trigger. A slot whose command is gone is shown disabled. */
@Immutable
internal class SlotActions(private val commands: Map<Int, Command>, private val onCommand: (Int) -> Unit) {
    fun isEnabled(slot: Slot?): Boolean = slot?.commandId?.let(commands::containsKey) == true

    fun button(slot: Slot): RemoteButton? = slot.commandId?.let(commands::get)?.button

    fun label(slot: Slot): String = slot.label ?: slot.commandId?.let(commands::get)?.name.orEmpty()

    fun press(slot: Slot) {
        slot.commandId?.let(onCommand)
    }
}

@Composable
internal fun SlotButton(slot: Slot, actions: SlotActions, textSize: TextUnit, modifier: Modifier = Modifier, maxLines: Int = 2) {
    FilledTonalButton(
        onClick = { actions.press(slot) },
        enabled = actions.isEnabled(slot),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(4.dp),
        modifier = modifier,
    ) {
        SlotLabel(actions.label(slot), textSize, maxLines)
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
    if (slot != null) SlotButton(slot, actions, textSize, modifier.size(size), maxLines = 1)
}

private val ComponentGap = 6.dp
private val ButtonShape = RoundedCornerShape(14.dp)

/** Fills [columns] x rows evenly with [items]; a null item leaves its cell empty. */
@Composable
private fun <T : Any> ButtonGrid(items: List<T?>, columns: Int, modifier: Modifier, item: @Composable (T, Modifier) -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(ComponentGap)) {
        items.chunked(columns).forEach { row ->
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(ComponentGap)) {
                repeat(columns) { column ->
                    Box(Modifier.weight(1f).fillMaxHeight()) { row.getOrNull(column)?.let { item(it, Modifier.fillMaxSize()) } }
                }
            }
        }
    }
}

@Composable
internal fun TransportView(transport: LayoutComponent.Transport, rows: Int, actions: SlotActions, textSize: TextUnit, modifier: Modifier = Modifier) {
    val perRow = (transport.buttons.size + rows - 1) / rows
    ButtonGrid(transport.buttons, perRow.coerceAtLeast(1), modifier) { slot, buttonModifier ->
        FilledTonalButton(
            onClick = { actions.press(slot) },
            enabled = actions.isEnabled(slot),
            shape = ButtonShape,
            contentPadding = PaddingValues(0.dp),
            modifier = buttonModifier,
        ) {
            val icons = if (slot.label == null) transportIcons(actions.button(slot)) else emptyList()
            if (icons.isEmpty()) SlotLabel(actions.label(slot), textSize)
            icons.forEach { Icon(it, actions.label(slot), Modifier.size(textSize.value.dp * 1.8f)) }
        }
    }
}

private fun transportIcons(button: RemoteButton?): List<ImageVector> = when (button) {
    RemoteButton.PLAY -> listOf(Icons.Filled.PlayArrow)
    RemoteButton.PAUSE -> listOf(Icons.Filled.Pause)
    RemoteButton.PLAYPAUSE -> listOf(Icons.Filled.PlayArrow, Icons.Filled.Pause)
    RemoteButton.STOP -> listOf(Icons.Filled.Stop)
    RemoteButton.FAST_FORWARD -> listOf(Icons.Filled.FastForward)
    RemoteButton.REWIND -> listOf(Icons.Filled.FastRewind)
    RemoteButton.NEXT_TRACK -> listOf(Icons.Filled.SkipNext)
    RemoteButton.PREVIOUS_TRACK -> listOf(Icons.Filled.SkipPrevious)
    RemoteButton.RECORD -> listOf(Icons.Filled.FiberManualRecord)
    else -> emptyList()
}

@Composable
internal fun ColorsView(colors: LayoutComponent.Colors, actions: SlotActions, modifier: Modifier = Modifier) {
    val buttons = listOf(
        colors.red to Color(0xFFE53935), colors.green to Color(0xFF43A047),
        colors.yellow to Color(0xFFFDD835), colors.blue to Color(0xFF1E88E5),
    )
    ButtonGrid(buttons, columns = buttons.size, modifier) { (slot, color), buttonModifier ->
        val enabled = actions.isEnabled(slot)
        Surface(
            onClick = { slot?.let(actions::press) },
            modifier = buttonModifier,
            enabled = enabled,
            shape = ButtonShape,
            color = color.copy(alpha = if (enabled) 1f else 0.2f),
        ) {}
    }
}

@Composable
internal fun NumpadView(numpad: LayoutComponent.Numpad, actions: SlotActions, textSize: TextUnit, modifier: Modifier = Modifier) {
    val keys = (1..9).map { it } + listOf(null, 0, null)
    ButtonGrid(keys, columns = 3, modifier) { digit, buttonModifier ->
        val slot = numpad.digits[digit]
        FilledTonalButton(
            onClick = { slot?.let(actions::press) },
            enabled = actions.isEnabled(slot),
            shape = ButtonShape,
            contentPadding = PaddingValues(0.dp),
            modifier = buttonModifier,
        ) {
            Text(digit.toString(), style = MaterialTheme.typography.titleMedium.copy(fontSize = textSize * 1.4f))
        }
    }
}
