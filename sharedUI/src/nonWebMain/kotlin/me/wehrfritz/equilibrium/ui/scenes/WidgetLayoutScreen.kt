package me.wehrfritz.equilibrium.ui.scenes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.wehrfritz.equilibrium.api.LayoutComponent
import me.wehrfritz.equilibrium.api.Scene
import me.wehrfritz.equilibrium.api.Slot
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession
import me.wehrfritz.equilibrium.ui.layout.CommandGroup
import me.wehrfritz.equilibrium.ui.layout.SlotEditSheet
import me.wehrfritz.equilibrium.ui.layout.SlotIcon
import me.wehrfritz.equilibrium.ui.layout.hasSlotIcon
import me.wehrfritz.equilibrium.widget.WidgetLayout
import me.wehrfritz.equilibrium.widget.WidgetLayoutStore
import me.wehrfritz.equilibrium.widget.WidgetSize

private data class GridPosition(val x: Int, val y: Int)

private val WidgetSize.title: String
    get() = when (this) {
        WidgetSize.Small -> "Small"
        WidgetSize.Medium -> "Medium"
        WidgetSize.Large -> "Large"
        WidgetSize.ExtraLarge -> "XL"
    }

/**
 * Edits the buttons a home screen widget shows while [scene] runs, one grid per widget size.
 * Changes are saved on the device right away. Counterpart of the SwiftUI `WidgetLayoutView`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetLayoutScreen(scene: Scene, store: WidgetLayoutStore, onBack: () -> Unit) {
    val session = LocalEquilibriumSession.current
    val hubId = session.currentHub.value?.id
    val sceneId = scene.id
    var size by remember { mutableStateOf(WidgetSize.Small) }
    var edited by remember { mutableStateOf<GridPosition?>(null) }
    var layout by remember(size, hubId, sceneId) {
        mutableStateOf(
            if (hubId != null && sceneId != null) store.layout(hubId, sceneId, size) ?: WidgetLayout() else WidgetLayout(),
        )
    }

    val groups = scene.devices.orEmpty().map { CommandGroup(it.name, it.commands.orEmpty()) }
    val commandNames = groups.flatMap { it.commands }.mapNotNull { command -> command.id?.let { it to command.name } }.toMap()

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text("Widget layout") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
            )
        },
    ) { insets ->
        if (hubId == null || sceneId == null) {
            Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.Center) { Text("No hub selected") }
            return@Scaffold
        }
        Column(
            Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                WidgetSize.entries.forEachIndexed { index, option ->
                    SegmentedButton(
                        selected = option == size,
                        onClick = { size = option },
                        shape = SegmentedButtonDefaults.itemShape(index, WidgetSize.entries.size),
                    ) { Text(option.title) }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(size.rows) { y ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(size.columns) { x ->
                            Cell(layout.slotAt(x, y), commandNames, Modifier.weight(1f)) { edited = GridPosition(x, y) }
                        }
                    }
                }
            }

            Text(
                "Tap a cell to choose its button. Widgets show these buttons while ${scene.name ?: "this scene"} is running; sizes without buttons show a hint instead.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        edited?.let { position ->
            SlotEditSheet(
                component = LayoutComponent.Button(),
                key = "slot",
                slot = layout.slotAt(position.x, position.y),
                groups = groups,
                onApply = { slot ->
                    layout = layout.with(position.x, position.y, slot?.takeIf { it.commandId != null })
                    store.save(hubId, sceneId, size, layout)
                },
                onDismiss = { edited = null },
                title = "Widget button",
            )
        }
    }
}

@Composable
private fun Cell(slot: Slot?, commandNames: Map<Int, String>, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.aspectRatio(1f).clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Box(contentAlignment = Alignment.Center) {
            when {
                slot == null -> Icon(Icons.Filled.Add, contentDescription = "Add button", tint = MaterialTheme.colorScheme.outline)
                hasSlotIcon(slot) -> SlotIcon(slot, slot.label)
                else -> Text(
                    slot.label ?: slot.commandId?.let { commandNames[it] }.orEmpty(),
                    fontSize = 10.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
