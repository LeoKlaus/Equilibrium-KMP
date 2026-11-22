package me.wehrfritz.equilibrium.ui.layout

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import me.wehrfritz.equilibrium.api.Command
import me.wehrfritz.equilibrium.api.Layout
import me.wehrfritz.equilibrium.api.LayoutCell
import me.wehrfritz.equilibrium.api.LayoutComponent
import me.wehrfritz.equilibrium.api.LayoutPage
import me.wehrfritz.equilibrium.api.slot
import me.wehrfritz.equilibrium.hub.LayoutEditor

private val GridGap = 8.dp

/** The resize grip's touch size, and how far its centre sits outside the component's corner. */
private val ResizeGripSize = 40.dp
private val ResizeGripOutset = 6.dp
private val GridPadding = 16.dp
private val MaxCellSize = 80.dp

/** From this width on, a remote shows two pages side by side (not while editing). */
private val TwoPageWidth = 600.dp

/** The commands one device offers, for assigning to slots. */
class CommandGroup(val title: String, val commands: List<Command>)

/** Shows the editor's layout as swipeable pages, or its draft with grid controls while editing. */
@Composable
fun RemoteLayout(
    editor: LayoutEditor,
    commandGroups: List<CommandGroup>,
    onCommand: (Int) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val saved by editor.saved.collectAsState()
    val draft by editor.draft.collectAsState()
    val selected by editor.selected.collectAsState()

    LaunchedEffect(editor) {
        try {
            editor.load()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError("Couldn't load layout: ${e.message ?: e::class.simpleName}")
        }
    }

    val haptics = LocalHapticFeedback.current
    val commands = remember(commandGroups) { commandGroups.flatMap { it.commands }.associateBy { it.id ?: -1 } }
    var editedSlot by remember { mutableStateOf<Pair<String, String>?>(null) }
    val layout = draft ?: saved?.layout
    if (layout == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    val actions = SlotActions(
        commands,
        onCommand = {
            haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
            onCommand(it)
        },
        editing = draft != null,
        onEditSlot = { cellId, key ->
            if (selected == cellId) editedSlot = cellId to key else editor.select(cellId)
        },
    )
    LayoutPages(layout, editor, draft != null, selected, actions, onError, modifier)

    val (cellId, key) = editedSlot ?: return
    val component = layout.pages.firstNotNullOfOrNull { page -> page.cells.firstOrNull { it.id == cellId } }?.component
    if (draft == null || component == null) {
        editedSlot = null
        return
    }
    SlotEditSheet(
        component = component,
        key = key,
        slot = component.slot(key),
        groups = commandGroups,
        onApply = { editor.setSlot(cellId, key, it) },
        onDismiss = { editedSlot = null },
    )
}

@Composable
private fun LayoutPages(
    layout: Layout,
    editor: LayoutEditor,
    editing: Boolean,
    selected: String?,
    actions: SlotActions,
    onMessage: (String) -> Unit,
    modifier: Modifier,
) {
    var page by remember { mutableStateOf(0) }

    // A remote's left button stays on the left, whatever the language direction.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(modifier.fillMaxSize()) {
            val count = layout.pages.size
            val perScreen = if (!editing && count > 1 && maxWidth >= TwoPageWidth) 2 else 1
            key(perScreen) {
                val spreads = (count + perScreen - 1) / perScreen
                val spreadCount by rememberUpdatedState(spreads)
                val pagerState = rememberPagerState(initialPage = (page / perScreen).coerceAtMost(spreads - 1)) { spreadCount }
                LaunchedEffect(pagerState.currentPage) { page = pagerState.currentPage * perScreen }
                var showNewPage by remember { mutableStateOf(false) }
                LaunchedEffect(count) {
                    if (showNewPage) {
                        showNewPage = false
                        pagerState.animateScrollToPage(spreads - 1)
                    }
                }

                Column(Modifier.fillMaxSize()) {
                    HorizontalPager(pagerState, Modifier.weight(1f)) { index ->
                        // An odd last page keeps its half-width slot, so cells match the other spreads.
                        Row(Modifier.fillMaxSize()) {
                            repeat(perScreen) { slot ->
                                Box(Modifier.weight(1f).fillMaxHeight()) {
                                    layout.pages.getOrNull(index * perScreen + slot)?.let { PageGrid(it, editing, selected, editor, actions) }
                                }
                            }
                        }
                    }
                    if (editing) LayoutEditPanel(
                        editor, layout, page.coerceAtMost(count - 1), selected,
                        onAddPage = { if (editor.addPage()) showNewPage = true },
                        onMessage = onMessage,
                    )
                    if (spreads > 1) PageDots(pagerState)
                }
            }
        }
    }
}

@Composable
private fun PageGrid(
    page: LayoutPage,
    editing: Boolean,
    selected: String?,
    editor: LayoutEditor,
    actions: SlotActions,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        fun Dp.span(count: Int) = this * count + GridGap * (count - 1)

        val available = DpSize(maxWidth - GridPadding * 2, maxHeight - GridPadding * 2)
        val cellSize = minOf(
            (available.width - GridGap * (page.columns - 1)) / page.columns,
            (available.height - GridGap * (page.rows - 1)) / page.rows,
            MaxCellSize,
        ).coerceAtLeast(0.dp)
        val slotColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
        var dragOffset by remember { mutableStateOf<Offset?>(null) }
        var resizeOffset by remember { mutableStateOf<Offset?>(null) }
        val step = cellSize + GridGap
        val stepPx = with(LocalDensity.current) { step.toPx() }
        val resizeShift = resizeOffset?.let { (it.x / stepPx).roundToInt() to (it.y / stepPx).roundToInt() }
        val resized = resizeShift?.let { (dw, dh) -> editor.resizedSelectedNearest(dw, dh) }
            ?.pages?.firstOrNull { it.id == page.id }?.cells?.firstOrNull { it.id == selected }

        Box(
            Modifier
                .align(Alignment.Center)
                .size(cellSize.span(page.columns), cellSize.span(page.rows))
                .drawBehind { if (editing) drawGridSlots(page.columns, page.rows, cellSize.toPx(), GridGap.toPx(), slotColor) }
                .pointerInput(editing) { if (editing) detectTapGestures { editor.select(null) } },
        ) {
            val shift = dragOffset?.let { (it.x / stepPx).roundToInt() to (it.y / stepPx).roundToInt() }
            val preview = shift?.let { (dx, dy) -> editor.movedSelected(dx, dy) }
                ?.pages?.firstOrNull { it.id == page.id }?.cells?.associateBy { it.id }

            page.cells.forEach { cell ->
                key(cell.id) {
                    val dragged = dragOffset != null && cell.id == selected
                    val shown = if (dragged) cell else if (resized != null && cell.id == selected) resized else preview?.get(cell.id) ?: cell
                    val x by animateDpAsState(step * shown.x)
                    val y by animateDpAsState(step * shown.y)
                    Box(
                        Modifier
                            .offset(x, y)
                            .size(cellSize.span(shown.w), cellSize.span(shown.h))
                            .zIndex(if (dragged) 1f else 0f)
                            .then(if (editing) Modifier.editGestures(
                                onTap = { editor.select(cell.id) },
                                onDragStart = { editor.select(cell.id); dragOffset = Offset.Zero },
                                onDrag = { dragOffset = dragOffset?.plus(it) },
                                onDragEnd = {
                                    shift?.let { (dx, dy) -> editor.moveSelected(dx, dy) }
                                    dragOffset = null
                                },
                                onDragCancel = { dragOffset = null },
                            ) else Modifier)
                            .graphicsLayer {
                                translationX = if (dragged) dragOffset?.x ?: 0f else 0f
                                translationY = if (dragged) dragOffset?.y ?: 0f else 0f
                                alpha = if (dragged) 0.8f else 1f
                            },
                    ) {
                        CellContent(cell, actions.forCell(cell.id), (cellSize.value * 0.22f).coerceIn(8f, 14f).sp)
                        if (editing && cell.id == selected) {
                            val color = if (dragged && preview == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            Box(Modifier.fillMaxSize().border(2.dp, color, RoundedCornerShape(14.dp)))
                        }
                    }
                }
            }
        }
        // A sibling of the grid rather than a child of the cell, so it can sit outside the cell's corner and still get touches.
        val grip = page.cells.firstOrNull { it.id == selected }?.takeIf { editing && dragOffset == null }
        if (grip != null) {
            val shown = resized ?: grip
            val origin = DpOffset((maxWidth - cellSize.span(page.columns)) / 2, (maxHeight - cellSize.span(page.rows)) / 2)
            ResizeHandle(
                Modifier.offset(
                    origin.x + step * shown.x + cellSize.span(shown.w) - ResizeGripSize / 2 + ResizeGripOutset,
                    origin.y + step * shown.y + cellSize.span(shown.h) - ResizeGripSize / 2 + ResizeGripOutset,
                ),
                onStart = { resizeOffset = Offset.Zero },
                onDrag = { resizeOffset = resizeOffset?.plus(it) },
                onEnd = {
                    resizeShift?.let { (dw, dh) -> editor.resizeSelectedNearest(dw, dh) }
                    resizeOffset = null
                },
                onCancel = { resizeOffset = null },
            )
        }
    }
}

/** The corner grip of the selected component: dragging it resizes the component. */
@Composable
private fun ResizeHandle(modifier: Modifier, onStart: () -> Unit, onDrag: (Offset) -> Unit, onEnd: () -> Unit, onCancel: () -> Unit) {
    val start by rememberUpdatedState(onStart)
    val drag by rememberUpdatedState(onDrag)
    val end by rememberUpdatedState(onEnd)
    val cancel by rememberUpdatedState(onCancel)

    Box(
        modifier
            .size(ResizeGripSize)
            .pointerInput(Unit) {
                detectDragGestures(onDragStart = { start() }, onDragEnd = { end() }, onDragCancel = { cancel() }) { change, amount ->
                    change.consume()
                    drag(amount)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(22.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.OpenInFull, "Resize", Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onPrimary)
        }
    }
}

/** Tap to select and drag to move; slots inside the component handle their own taps. */
@Composable
private fun Modifier.editGestures(
    onTap: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
): Modifier {
    val tap by rememberUpdatedState(onTap)
    val start by rememberUpdatedState(onDragStart)
    val drag by rememberUpdatedState(onDrag)
    val end by rememberUpdatedState(onDragEnd)
    val cancel by rememberUpdatedState(onDragCancel)

    return pointerInput(Unit) { detectTapGestures { tap() } }
        .pointerInput(Unit) {
            detectDragGestures(onDragStart = { start() }, onDragEnd = { end() }, onDragCancel = { cancel() }) { change, amount ->
                change.consume()
                drag(amount)
            }
        }
}

private fun DrawScope.drawGridSlots(columns: Int, rows: Int, cell: Float, gap: Float, color: Color) {
    repeat(columns) { x ->
        repeat(rows) { y ->
            drawRoundRect(color, Offset(x * (cell + gap), y * (cell + gap)), Size(cell, cell), CornerRadius(cell * 0.15f))
        }
    }
}

@Composable
private fun CellContent(cell: LayoutCell, actions: SlotActions, textSize: TextUnit) {
    val modifier = Modifier.fillMaxSize()
    when (val component = cell.component) {
        is LayoutComponent.Button -> SlotButton(component.slot, "slot", actions, textSize, modifier)
        is LayoutComponent.Rocker -> RockerView(component, cell.h, actions, textSize, modifier)
        is LayoutComponent.Dpad -> DpadView(component, actions, textSize, modifier)
        is LayoutComponent.Transport -> TransportView(component, cell.w, cell.h, actions, textSize, modifier)
        is LayoutComponent.Colors -> ColorsView(component, actions, modifier)
        is LayoutComponent.Numpad -> NumpadView(component, actions, textSize, modifier)
        else -> OutlinedCard(modifier) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(component.type, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun PageDots(state: PagerState) {
    val scope = rememberCoroutineScope()

    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.Center) {
        repeat(state.pageCount) { index ->
            val color = if (index == state.currentPage) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant
            Box(
                Modifier
                    .size(32.dp)
                    .clickable(onClickLabel = "Go to page ${index + 1}") { scope.launch { state.animateScrollToPage(index) } },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(8.dp).background(color, CircleShape))
            }
        }
    }
}
