package me.wehrfritz.equilibrium.ui.layout

import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.Block
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.CancellationException
import me.wehrfritz.equilibrium.api.UserImage
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession
import me.wehrfritz.equilibrium.ui.components.HubGlyph
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import me.wehrfritz.equilibrium.ui.components.rememberImagePicker
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.wehrfritz.equilibrium.api.LayoutComponent
import me.wehrfritz.equilibrium.api.Slot
import me.wehrfritz.equilibrium.api.SlotSymbol
import me.wehrfritz.equilibrium.api.SlotSymbols

/**
 * Picks the command, label and symbol for one slot of [component]; a null result removes the slot.
 * Choosing a command applies everything and closes the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SlotEditSheet(
    component: LayoutComponent,
    key: String,
    slot: Slot?,
    groups: List<CommandGroup>,
    onApply: (Slot?) -> Unit,
    onDismiss: () -> Unit,
) {
    var commandId by remember { mutableStateOf(slot?.commandId) }
    var label by remember { mutableStateOf(slot?.label.orEmpty()) }
    var iconId by remember { mutableStateOf(slot?.iconId) }
    var symbol by remember { mutableStateOf(slot?.symbol) }
    var picking by remember { mutableStateOf(false) }
    val session = LocalEquilibriumSession.current
    val scope = rememberCoroutineScope()
    var images by remember { mutableStateOf<List<UserImage>>(emptyList()) }
    var uploading by remember { mutableStateOf(false) }
    var uploadError by remember { mutableStateOf<String?>(null) }
    val pickImage = rememberImagePicker { picked ->
        scope.launch {
            uploading = true
            try {
                val image = session.uploadImage(picked)
                images = images + image
                iconId = image.id
                symbol = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                uploadError = "Couldn't upload image: ${e.message ?: e::class.simpleName}"
            } finally {
                uploading = false
            }
        }
    }
    LaunchedEffect(Unit) {
        images = try {
            session.loadImages()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }
    val removable = slot != null && (component is LayoutComponent.Dpad || component is LayoutComponent.Rocker || component is LayoutComponent.Transport)

    fun apply(command: Int?) {
        onApply(Slot(command, label.trim().ifEmpty { null }, iconId, symbol))
        onDismiss()
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        if (picking) {
            SymbolPicker(
                selected = symbol,
                onPick = { picked ->
                    symbol = picked
                    if (picked != null) iconId = null
                    picking = false
                },
                onBack = { picking = false },
            )
        } else {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Text(
                        "${component.displayName} – ${slotName(component, key)}",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TextButton(onClick = { apply(commandId) }) { Text("Apply") }
                }
                LazyColumn(
                    Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        OutlinedTextField(
                            value = label,
                            onValueChange = { label = it },
                            label = { Text("Label") },
                            placeholder = { Text("Command name") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    item { SheetHeader("Icon") }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                ImageChoice(selected = iconId == null && symbol == null, onClick = { iconId = null; symbol = null }) {
                                    Icon(Icons.Filled.Block, "No icon", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (pickImage != null) {
                                item {
                                    ImageChoice(selected = false, onClick = { if (!uploading) pickImage() }) {
                                        if (uploading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                                        else Icon(Icons.Filled.Add, "Upload icon", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                            items(images, key = { it.id ?: it.hashCode() }) { image ->
                                val id = image.id ?: return@items
                                ImageChoice(selected = id == iconId, onClick = { iconId = id; symbol = null }) {
                                    HubGlyph(id, image.filename, 40.dp)
                                }
                            }
                        }
                    }
                    uploadError?.let { message ->
                        item { Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    }
                    item {
                        SheetCard {
                            SheetRow("Symbol", onClick = { picking = true }) {
                                SlotSymbols.find(symbol)?.let { chosen ->
                                    symbolIcon(chosen.key)?.let { Icon(it, chosen.label, tint = MaterialTheme.colorScheme.primary) }
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    item {
                        Column {
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider()
                            Spacer(Modifier.height(4.dp))
                            SheetHeader("Command")
                        }
                    }
                    item {
                        SheetCard {
                            SheetRow("No command",onClick = { apply(null) }) { if (commandId == null) SelectedMark() }
                        }
                    }
                    groups.filter { it.commands.isNotEmpty() }.forEach { group ->
                        if (groups.size > 1) item { SheetHeader(group.title) }
                        item {
                            SheetCard {
                                group.commands.forEachIndexed { index, command ->
                                    if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                                    SheetRow(command.name, onClick = { apply(command.id) }) { if (command.id == commandId) SelectedMark() }
                                }
                            }
                        }
                    }
                    if (removable) {
                        item {
                            SheetCard {
                                SheetRow("Remove", color = MaterialTheme.colorScheme.error, onClick = { onApply(null); onDismiss() }) {}
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImageChoice(selected: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier
            .size(60.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, shape)
            .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
            .clip(shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun SheetHeader(text: String) {
    Text(
        text,
        Modifier.padding(start = 16.dp, top = 8.dp),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SheetCard(content: @Composable () -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column { content() }
    }
}

@Composable
private fun SheetRow(
    title: String,
    onClick: () -> Unit,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    trailing: @Composable () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 52.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, Modifier.weight(1f), color = color)
        trailing()
    }
}

@Composable
private fun SelectedMark() {
    Icon(Icons.Filled.Check, "Selected", tint = MaterialTheme.colorScheme.primary)
}

/** Picks a symbol from the shared catalogue, grouped by category and filtered by the search text. */
@Composable
private fun SymbolPicker(selected: String?, onPick: (String?) -> Unit, onBack: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val groups = SlotSymbols.categories
        .map { category -> category to SlotSymbols.all.filter { it.category == category && it.matches(query) && symbolIcon(it.key) != null } }
        .filter { it.second.isNotEmpty() }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text("Symbol", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            if (selected != null) TextButton(onClick = { onPick(null) }) { Text("Clear") }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search symbols") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, "Clear search") } },
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
        LazyVerticalGrid(
            GridCells.Adaptive(76.dp),
            Modifier.weight(1f).navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            groups.forEach { (category, symbols) ->
                item(key = "header-$category", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        category,
                        Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(symbols, key = { it.key }) { symbol -> SymbolTile(symbol, symbol.key == selected) { onPick(symbol.key) } }
            }
            if (groups.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("No symbols match “$query”", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun SymbolTile(symbol: SlotSymbol, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, shape)
            .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        symbolIcon(symbol.key)?.let { Icon(it, null, Modifier.size(26.dp), tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface) }
        Text(symbol.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun slotName(component: LayoutComponent, key: String): String = when {
    component is LayoutComponent.Transport -> "Button ${(key.toIntOrNull() ?: 0) + 1}"
    component is LayoutComponent.Numpad -> "Digit $key"
    key == "slot" -> "Button"
    else -> key.replace('_', ' ').replaceFirstChar { it.uppercase() }
}
