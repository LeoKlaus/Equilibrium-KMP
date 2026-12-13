package me.wehrfritz.equilibrium.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.wehrfritz.equilibrium.ui.components.DeleteConfirmDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> ManagedListScreen(
    title: String,
    noun: String,
    load: suspend () -> List<T>,
    itemId: (T) -> Int?,
    itemName: (T) -> String,
    onDelete: suspend (Int) -> Unit,
    onBack: () -> Unit,
    onError: (String) -> Unit,
    itemSubtitle: (T) -> String? = { null },
    executeLabel: String = "",
    onExecute: (suspend (Int) -> Unit)? = null,
    onEdit: ((T) -> Unit)? = null,
    reloadKey: Int = 0,
    leading: @Composable (T) -> Unit = {},
    topBarActions: @Composable RowScope.() -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<T>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<T?>(null) }

    fun run(failure: String, block: suspend () -> Unit) {
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError("$failure: ${e.message ?: e::class.simpleName}")
            }
        }
    }

    fun withId(item: T, failure: String, block: suspend (Int) -> Unit) {
        val id = itemId(item) ?: return onError("${itemName(item)} has no id")
        run(failure) { block(id) }
    }

    suspend fun refresh() {
        try {
            items = load()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError("Couldn't load ${noun}s: ${e.message ?: e::class.simpleName}")
        } finally {
            loading = false
        }
    }

    LaunchedEffect(reloadKey) { refresh() }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = topBarActions,
            )
        },
    ) { insets ->
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                scope.launch {
                    refreshing = true
                    refresh()
                    refreshing = false
                }
            },
            modifier = Modifier.fillMaxSize().padding(insets),
        ) {
            LazyColumn(Modifier.fillMaxSize()) {
                if (items.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            if (loading) CircularProgressIndicator() else Text("No ${noun}s found")
                        }
                    }
                }
                items(items, key = { itemId(it) ?: it.hashCode() }) { item ->
                    ManagedRow(
                        name = itemName(item),
                        subtitle = itemSubtitle(item),
                        executeLabel = executeLabel,
                        onExecute = onExecute?.let { execute ->
                            { withId(item, "Couldn't ${executeLabel.lowercase()} $noun", execute) }
                        },
                        onEdit = onEdit?.let { edit -> { edit(item) } },
                        onDelete = { pendingDelete = item },
                        leading = { leading(item) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }

    pendingDelete?.let { item ->
        DeleteConfirmDialog(
            name = itemName(item),
            onConfirm = {
                pendingDelete = null
                withId(item, "Couldn't delete $noun") { id ->
                    onDelete(id)
                    items = items.filterNot { itemId(it) == id }
                }
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun ManagedRow(
    name: String,
    subtitle: String?,
    executeLabel: String,
    onExecute: (() -> Unit)?,
    onEdit: (() -> Unit)?,
    onDelete: () -> Unit,
    leading: @Composable () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }

    Box {
        Row(
            Modifier.fillMaxWidth().clickable { menuOpen = true }.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading()
            Column {
                Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            if (onExecute != null) {
                DropdownMenuItem(
                    text = { Text("$executeLabel $name") },
                    leadingIcon = { Icon(Icons.Filled.Send, contentDescription = null) },
                    onClick = { menuOpen = false; onExecute() },
                )
            }
            if (onEdit != null) {
                DropdownMenuItem(
                    text = { Text("Edit $name") },
                    leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                    onClick = { menuOpen = false; onEdit() },
                )
            }
            DropdownMenuItem(
                text = { Text("Delete $name", color = MaterialTheme.colorScheme.error) },
                leadingIcon = {
                    Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                },
                onClick = { menuOpen = false; onDelete() },
            )
        }
    }
}
