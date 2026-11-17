package me.wehrfritz.equilibrium.ui.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.wehrfritz.equilibrium.api.Command
import me.wehrfritz.equilibrium.api.Layout
import me.wehrfritz.equilibrium.api.LayoutCell
import me.wehrfritz.equilibrium.api.LayoutComponent
import me.wehrfritz.equilibrium.api.LayoutPage
import me.wehrfritz.equilibrium.api.LayoutResponse
import me.wehrfritz.equilibrium.api.Slot

private val GridGap = 8.dp
private val GridPadding = 16.dp

/** Loads a layout with [load] and shows it as swipeable pages; [commands] resolves slots to names. */
@Composable
fun RemoteLayout(
    load: suspend () -> LayoutResponse,
    commands: Map<Int, Command>,
    onCommand: (Int) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var layout by remember { mutableStateOf<Layout?>(null) }

    LaunchedEffect(Unit) {
        try {
            layout = load().layout
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError("Couldn't load layout: ${e.message ?: e::class.simpleName}")
        }
    }

    val loaded = layout
    if (loaded == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
    } else {
        LayoutPages(loaded, commands, onCommand, modifier)
    }
}

@Composable
private fun LayoutPages(layout: Layout, commands: Map<Int, Command>, onCommand: (Int) -> Unit, modifier: Modifier) {
    val pagerState = rememberPagerState { layout.pages.size }

    Column(modifier.fillMaxSize()) {
        HorizontalPager(pagerState, Modifier.weight(1f)) { index ->
            PageGrid(layout.columns, layout.pages[index], commands, onCommand)
        }
        if (layout.pages.size > 1) PageDots(pagerState)
    }
}

@Composable
private fun PageGrid(columns: Int, page: LayoutPage, commands: Map<Int, Command>, onCommand: (Int) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        fun Dp.span(count: Int) = this * count + GridGap * (count - 1)

        val available = DpSize(maxWidth - GridPadding * 2, maxHeight - GridPadding * 2)
        val cellSize = minOf(
            (available.width - GridGap * (columns - 1)) / columns,
            (available.height - GridGap * (page.rows - 1)) / page.rows,
        ).coerceAtLeast(0.dp)

        Box(Modifier.align(Alignment.TopCenter).padding(top = GridPadding).size(cellSize.span(columns), cellSize.span(page.rows))) {
            page.cells.forEach { cell ->
                Box(
                    Modifier
                        .offset((cellSize + GridGap) * cell.x, (cellSize + GridGap) * cell.y)
                        .size(cellSize.span(cell.w), cellSize.span(cell.h)),
                ) {
                    CellContent(cell, (cellSize.value * 0.22f).coerceIn(8f, 14f).sp, commands, onCommand)
                }
            }
        }
    }
}

@Composable
private fun CellContent(cell: LayoutCell, textSize: TextUnit, commands: Map<Int, Command>, onCommand: (Int) -> Unit) {
    when (val component = cell.component) {
        is LayoutComponent.Button -> SlotButton(component.slot, textSize, commands, onCommand, Modifier.fillMaxSize())
        else -> OutlinedCard(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(component.type, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun SlotButton(slot: Slot, textSize: TextUnit, commands: Map<Int, Command>, onCommand: (Int) -> Unit, modifier: Modifier) {
    val command = slot.commandId?.let(commands::get)

    FilledTonalButton(
        onClick = { slot.commandId?.let(onCommand) },
        enabled = command != null,
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(4.dp),
        modifier = modifier,
    ) {
        Text(
            slot.label ?: command?.name.orEmpty(),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = textSize),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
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
