package me.wehrfritz.equilibrium.ui.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import me.wehrfritz.equilibrium.api.Layout
import me.wehrfritz.equilibrium.api.LayoutComponent
import me.wehrfritz.equilibrium.api.minColumns
import me.wehrfritz.equilibrium.api.minRows
import me.wehrfritz.equilibrium.hub.LayoutEditor

/** The pencil in a detail screen's toolbar: edit the layout, the device's or scene's own details, or (for a device) its commands. */
@Composable
fun LayoutEditMenu(
    detailsLabel: String,
    onEditLayout: () -> Unit,
    onEditDetails: (() -> Unit)?,
    onShowCommands: (() -> Unit)? = null,
    onEditWidgetLayout: (() -> Unit)? = null,
) {
    var open by remember { mutableStateOf(false) }

    IconButton(onClick = { open = true }) { Icon(Icons.Filled.Edit, contentDescription = "Edit") }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        DropdownMenuItem(text = { Text("Edit layout") }, onClick = { open = false; onEditLayout() })
        if (onEditDetails != null) {
            DropdownMenuItem(text = { Text(detailsLabel) }, onClick = { open = false; onEditDetails() })
        }
        if (onEditWidgetLayout != null) {
            DropdownMenuItem(text = { Text("Edit widget layout") }, onClick = { open = false; onEditWidgetLayout() })
        }
        if (onShowCommands != null) {
            DropdownMenuItem(text = { Text("Commands") }, onClick = { open = false; onShowCommands() })
        }
    }
}

/** Toolbar actions while editing a layout. Reset only shows for a layout that was customized. */
@Composable
fun RowScope.LayoutEditActions(isDefault: Boolean, onReset: () -> Unit, onSave: () -> Unit) {
    var confirmReset by remember { mutableStateOf(false) }

    if (!isDefault) {
        IconButton(onClick = { confirmReset = true }) { Icon(Icons.Filled.RestartAlt, contentDescription = "Reset to default") }
    }
    IconButton(onClick = onSave) { Icon(Icons.Filled.Check, contentDescription = "Save") }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset layout?") },
            text = { Text("This discards your layout and goes back to the automatically generated one.") },
            confirmButton = {
                TextButton(onClick = { confirmReset = false; onReset() }) {
                    Text("Reset", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }
}

private val TallButtonPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)

/** Edit-mode controls below the layout: grid size of the visible page, and adding or removing components. */
@Composable
internal fun LayoutEditPanel(editor: LayoutEditor, layout: Layout, pageIndex: Int, selected: String?, onMessage: (String) -> Unit) {
    val catalog by editor.catalog.collectAsState()
    val page = layout.pages.getOrNull(pageIndex) ?: return
    var picking by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            val suffix = if (layout.pages.size > 1) " (page ${pageIndex + 1})" else ""
            val maxColumns = catalog?.maxColumns ?: page.columns
            val maxRows = catalog?.maxRows ?: page.rows
            Stepper("Columns$suffix", page.columns, page.columns > page.minColumns, page.columns < maxColumns) {
                editor.setColumns(page.id, page.columns + it)
            }
            Stepper("Rows$suffix", page.rows, page.rows > page.minRows, page.rows < maxRows) {
                editor.setRows(page.id, page.rows + it)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            TextButton(onClick = { picking = true }, contentPadding = TallButtonPadding) {
                Icon(Icons.Filled.Add, null, Modifier.padding(end = 4.dp))
                Text("Add")
            }
            TextButton(onClick = editor::removeSelected, enabled = selected != null, contentPadding = TallButtonPadding) {
                Icon(Icons.Filled.Delete, null, Modifier.padding(end = 4.dp))
                Text("Remove")
            }
        }
    }

    if (picking) {
        val types = catalog?.components.orEmpty().mapNotNull { LayoutComponent.default(it.type) }
        AlertDialog(
            onDismissRequest = { picking = false },
            title = { Text("Add component") },
            text = {
                Column {
                    types.forEach { component ->
                        TextButton(
                            onClick = {
                                picking = false
                                if (!editor.addComponent(page.id, component.type)) {
                                    onMessage("No room for a ${component.displayName} on this page. Add rows or remove something first.")
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(component.displayName, Modifier.fillMaxWidth()) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { picking = false }) { Text("Cancel") } },
        )
    }
}

/** Edit-mode controls above the layout: adding and removing pages. */
@Composable
internal fun LayoutPageBar(editor: LayoutEditor, layout: Layout, pageIndex: Int, onAddPage: () -> Unit) {
    val page = layout.pages.getOrNull(pageIndex) ?: return
    var removingPage by remember { mutableStateOf(false) }

    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onAddPage, enabled = editor.canAddPage()) {
            Icon(Icons.Filled.Add, null, Modifier.padding(end = 4.dp))
            Text("Add page")
        }
        Text("Page ${pageIndex + 1} of ${layout.pages.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(
            onClick = { if (page.cells.isEmpty()) editor.removePage(page.id) else removingPage = true },
            enabled = layout.pages.size > 1,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) {
            Icon(Icons.Filled.Delete, null, Modifier.padding(end = 4.dp))
            Text("Remove page")
        }
    }

    if (removingPage) {
        AlertDialog(
            onDismissRequest = { removingPage = false },
            title = { Text("Remove page ${pageIndex + 1}?") },
            text = { Text("Its ${page.cells.size} component${if (page.cells.size == 1) "" else "s"} will be removed too.") },
            confirmButton = {
                TextButton(onClick = { removingPage = false; editor.removePage(page.id) }) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { removingPage = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Stepper(label: String, value: Int, canDecrease: Boolean, canIncrease: Boolean, onChange: (Int) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton(Icons.Filled.Remove, "Fewer", canDecrease) { onChange(-1) }
            Text(value.toString(), style = MaterialTheme.typography.titleMedium)
            StepButton(Icons.Filled.Add, "More", canIncrease) { onChange(1) }
        }
    }
}

@Composable
private fun StepButton(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(36.dp)) { Icon(icon, description) }
}
