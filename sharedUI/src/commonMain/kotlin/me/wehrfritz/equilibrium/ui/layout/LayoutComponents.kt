package me.wehrfritz.equilibrium.ui.layout

import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import me.wehrfritz.equilibrium.api.Command
import me.wehrfritz.equilibrium.api.LayoutComponent
import me.wehrfritz.equilibrium.api.hasRoom
import me.wehrfritz.equilibrium.api.RemoteButton
import me.wehrfritz.equilibrium.api.Slot

/**
 * Resolves slots to the commands they trigger. While [editing], pressing a slot opens it for editing
 * instead, and every slot stays tappable so empty ones can be filled.
 */
@Immutable
internal class SlotActions(
    private val commands: Map<Int, Command>,
    private val onCommand: (Int) -> Unit,
    val editing: Boolean = false,
    private val cellId: String = "",
    private val onEditSlot: (cellId: String, key: String) -> Unit = { _, _ -> },
) {
    fun forCell(id: String) = SlotActions(commands, onCommand, editing, id, onEditSlot)

    fun isAssigned(slot: Slot?): Boolean = slot?.commandId?.let(commands::containsKey) == true

    fun isEnabled(slot: Slot?): Boolean = editing || isAssigned(slot)

    fun button(slot: Slot): RemoteButton? = slot.commandId?.let(commands::get)?.button

    fun label(slot: Slot): String = slot.label ?: slot.commandId?.let(commands::get)?.name.orEmpty()

    fun press(key: String, slot: Slot?) {
        if (editing) onEditSlot(cellId, key) else slot?.commandId?.let(onCommand)
    }
}

/** Outlines a slot that is present but has no working command while editing. */
@Composable
private fun Modifier.unassignedMarker(actions: SlotActions, slot: Slot?, shape: Shape): Modifier =
    if (actions.editing && slot != null && !actions.isAssigned(slot)) border(1.5.dp, MaterialTheme.colorScheme.error, shape) else this

/** What an absent slot shows while editing, so it can be tapped to add one. */
@Composable
private fun EmptySlot(key: String, actions: SlotActions, shape: Shape, modifier: Modifier) {
    Box(
        modifier
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable { actions.press(key, null) },
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Filled.Add, "Add", Modifier.alpha(0.5f)) }
}

private val ButtonShape = RoundedCornerShape(14.dp)

@Composable
internal fun SlotButton(
    slot: Slot,
    key: String,
    actions: SlotActions,
    textSize: TextUnit,
    modifier: Modifier = Modifier,
    maxLines: Int = 2,
) {
    FilledTonalButton(
        onClick = { actions.press(key, slot) },
        enabled = actions.isEnabled(slot),
        shape = ButtonShape,
        contentPadding = PaddingValues(4.dp),
        modifier = modifier.unassignedMarker(actions, slot, ButtonShape),
    ) {
        SlotContent(slot, actions, textSize, maxLines)
    }
}

/** A slot's symbol if it has one, else its label. */
@Composable
private fun SlotContent(slot: Slot, actions: SlotActions, textSize: TextUnit, maxLines: Int = 1) {
    if (hasSlotIcon(slot)) SlotIcon(slot, actions.label(slot), textSize.value.dp * 1.8f) else SlotLabel(actions.label(slot), textSize, maxLines)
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
internal fun RockerView(rocker: LayoutComponent.Rocker, rows: Int, actions: SlotActions, textSize: TextUnit, modifier: Modifier = Modifier) {
    Surface(modifier, shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondaryContainer) {
        Column(Modifier.fillMaxSize()) {
            RockerSegment("plus", rocker.plus, actions, Modifier.weight(1f), repeats = true) { Icon(Icons.Filled.Add, "Up") }
            val center = rocker.center
            if (center != null || (actions.editing && rocker.hasRoom(1, rows))) {
                RockerSegment("center", center, actions, Modifier.weight(1f)) {
                    if (center != null) SlotLabel(actions.label(center), textSize) else Icon(Icons.Filled.Add, null)
                }
            }
            RockerSegment("minus", rocker.minus, actions, Modifier.weight(1f), repeats = true) { Icon(Icons.Filled.Remove, "Down") }
        }
    }
}

@Composable
private fun RockerSegment(
    key: String,
    slot: Slot?,
    actions: SlotActions,
    modifier: Modifier,
    repeats: Boolean = false,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .fillMaxWidth()
            .unassignedMarker(actions, slot, RoundedCornerShape(12.dp))
            .repeatingClickable(enabled = actions.isEnabled(slot), repeats = repeats && !actions.editing) { actions.press(key, slot) },
        contentAlignment = Alignment.Center,
    ) {
        if (hasSlotIcon(slot)) SlotIcon(slot, slot?.let(actions::label)) else if (slot != null) content() else if (actions.editing) Box(Modifier.alpha(0.3f)) { content() }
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
                    DpadArrow("up", dpad.up, Icons.Filled.ArrowDropUp, "Up", actions, arrowSize, Modifier.align(Alignment.TopCenter))
                    DpadArrow("down", dpad.down, Icons.Filled.ArrowDropDown, "Down", actions, arrowSize, Modifier.align(Alignment.BottomCenter))
                    DpadArrow("left", dpad.left, Icons.AutoMirrored.Filled.ArrowLeft, "Left", actions, arrowSize, Modifier.align(Alignment.CenterStart))
                    DpadArrow("right", dpad.right, Icons.AutoMirrored.Filled.ArrowRight, "Right", actions, arrowSize, Modifier.align(Alignment.CenterEnd))
                    val select = dpad.select
                    if (select != null || actions.editing) {
                        Surface(
                            onClick = { actions.press("select", select) },
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(side * 0.32f)
                                .unassignedMarker(actions, select, CircleShape),
                            enabled = actions.isEnabled(select),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (select != null) SlotContent(select, actions, textSize) else Icon(Icons.Filled.Add, null, Modifier.alpha(0.5f))
                            }
                        }
                    }
                }
            }
            DpadCorner("top_left", dpad.topLeft, actions, textSize, cornerSize, Modifier.align(Alignment.TopStart))
            DpadCorner("top_right", dpad.topRight, actions, textSize, cornerSize, Modifier.align(Alignment.TopEnd))
            DpadCorner("bottom_left", dpad.bottomLeft, actions, textSize, cornerSize, Modifier.align(Alignment.BottomStart))
            DpadCorner("bottom_right", dpad.bottomRight, actions, textSize, cornerSize, Modifier.align(Alignment.BottomEnd))
        }
    }
}

@Composable
private fun DpadArrow(key: String, slot: Slot?, icon: ImageVector, description: String, actions: SlotActions, size: Dp, modifier: Modifier) {
    if (slot == null && !actions.editing) return
    IconButton(
        onClick = { actions.press(key, slot) },
        enabled = actions.isEnabled(slot),
        modifier = modifier.size(size).unassignedMarker(actions, slot, CircleShape),
    ) {
        SlotIcon(slot, description, size, Modifier.alpha(if (slot == null) 0.3f else 1f), fallback = icon)
    }
}

@Composable
private fun DpadCorner(key: String, slot: Slot?, actions: SlotActions, textSize: TextUnit, size: Dp, modifier: Modifier) {
    when {
        slot != null -> SlotButton(slot, key, actions, textSize, modifier.size(size), maxLines = 1)
        actions.editing -> EmptySlot(key, actions, ButtonShape, modifier.size(size))
    }
}

private val ComponentGap = 6.dp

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
internal fun TransportView(transport: LayoutComponent.Transport, columns: Int, rows: Int, actions: SlotActions, textSize: TextUnit, modifier: Modifier = Modifier) {
    val indices = transport.buttons.indices.toList() + if (actions.editing && transport.hasRoom(columns, rows)) listOf(transport.buttons.size) else emptyList()
    val perRow = (indices.size + rows - 1) / rows
    ButtonGrid(indices, perRow.coerceAtLeast(1), modifier) { index, buttonModifier ->
        val slot = transport.buttons.getOrNull(index)
        if (slot == null) {
            EmptySlot(index.toString(), actions, ButtonShape, buttonModifier)
            return@ButtonGrid
        }
        FilledTonalButton(
            onClick = { actions.press(index.toString(), slot) },
            enabled = actions.isEnabled(slot),
            shape = ButtonShape,
            contentPadding = PaddingValues(0.dp),
            modifier = buttonModifier.unassignedMarker(actions, slot, ButtonShape),
        ) {
            if (hasSlotIcon(slot)) {
                SlotIcon(slot, actions.label(slot), textSize.value.dp * 1.8f)
            } else {
                val icons = if (slot.label == null) transportIcons(actions.button(slot)) else emptyList()
                if (icons.isEmpty()) SlotLabel(actions.label(slot), textSize)
                icons.forEach { Icon(it, actions.label(slot), Modifier.size(textSize.value.dp * 1.8f)) }
            }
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
        Triple("red", colors.red, Color(0xFFE53935)), Triple("green", colors.green, Color(0xFF43A047)),
        Triple("yellow", colors.yellow, Color(0xFFFDD835)), Triple("blue", colors.blue, Color(0xFF1E88E5)),
    )
    ButtonGrid(buttons, columns = buttons.size, modifier) { (key, slot, color), buttonModifier ->
        Surface(
            onClick = { actions.press(key, slot) },
            modifier = buttonModifier.unassignedMarker(actions, slot, ButtonShape),
            enabled = actions.isEnabled(slot),
            shape = ButtonShape,
            color = color.copy(alpha = if (actions.isAssigned(slot)) 1f else 0.2f),
        ) {}
    }
}

@Composable
internal fun NumpadView(numpad: LayoutComponent.Numpad, actions: SlotActions, textSize: TextUnit, modifier: Modifier = Modifier) {
    val keys = (1..9).map { it } + listOf(null, 0, null)
    ButtonGrid(keys, columns = 3, modifier) { digit, buttonModifier ->
        val slot = numpad.digits[digit]
        FilledTonalButton(
            onClick = { actions.press(digit.toString(), slot) },
            enabled = actions.isEnabled(slot),
            shape = ButtonShape,
            contentPadding = PaddingValues(0.dp),
            modifier = buttonModifier.unassignedMarker(actions, slot, ButtonShape),
        ) {
            if (hasSlotIcon(slot)) SlotIcon(slot, actions.label(slot!!), textSize.value.dp * 1.8f)
            else Text(digit.toString(), style = MaterialTheme.typography.titleMedium.copy(fontSize = textSize * 1.4f))
        }
    }
}
