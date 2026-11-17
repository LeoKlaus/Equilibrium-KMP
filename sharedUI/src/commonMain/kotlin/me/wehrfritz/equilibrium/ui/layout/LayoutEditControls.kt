package me.wehrfritz.equilibrium.ui.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.unit.dp
import me.wehrfritz.equilibrium.api.Layout
import me.wehrfritz.equilibrium.api.minColumns
import me.wehrfritz.equilibrium.api.minRows
import me.wehrfritz.equilibrium.hub.LayoutEditor

/** The pencil in a detail screen's toolbar: edit the layout, or the device's or scene's own details. */
@Composable
fun LayoutEditMenu(detailsLabel: String, onEditLayout: () -> Unit, onEditDetails: () -> Unit) {
    var open by remember { mutableStateOf(false) }

    IconButton(onClick = { open = true }) { Icon(Icons.Filled.Edit, contentDescription = "Edit") }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        DropdownMenuItem(text = { Text("Edit layout") }, onClick = { open = false; onEditLayout() })
        DropdownMenuItem(text = { Text(detailsLabel) }, onClick = { open = false; onEditDetails() })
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

/** Grid width for the whole layout and height for the page being looked at. */
@Composable
internal fun LayoutSizeControls(editor: LayoutEditor, layout: Layout, pageIndex: Int, modifier: Modifier = Modifier) {
    val catalog by editor.catalog.collectAsState()
    val page = layout.pages.getOrNull(pageIndex) ?: return

    Row(modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        Stepper("Columns", layout.columns, layout.minColumns, catalog?.maxColumns ?: layout.columns, editor::setColumns)
        Stepper(
            if (layout.pages.size > 1) "Rows (page ${pageIndex + 1})" else "Rows",
            page.rows, page.minRows, catalog?.maxRows ?: page.rows,
        ) { editor.setRows(page.id, it) }
    }
}

@Composable
private fun Stepper(label: String, value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange(value - 1) }, enabled = value > min) { Icon(Icons.Filled.Remove, "Fewer") }
            Text(value.toString(), style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = { onChange(value + 1) }, enabled = value < max) { Icon(Icons.Filled.Add, "More") }
        }
    }
}
