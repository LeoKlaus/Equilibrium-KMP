package me.wehrfritz.equilibrium.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> ManagedListScreen(
    title: String,
    noun: String,
    executeLabel: String,
    load: suspend () -> List<T>,
    itemId: (T) -> Int?,
    itemName: (T) -> String,
    itemSubtitle: (T) -> String,
    onExecute: suspend (Int) -> Unit,
    onDelete: suspend (Int) -> Unit,
    onBack: () -> Unit,
    onError: (String) -> Unit,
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

    LaunchedEffect(Unit) { refresh() }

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
                        onExecute = { withId(item, "Couldn't ${executeLabel.lowercase()} $noun", onExecute) },
                        onDelete = { pendingDelete = item },
                    )
                    HorizontalDivider()
                }
            }
        }
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete ${itemName(item)}?") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    withId(item, "Couldn't delete $noun") { id ->
                        onDelete(id)
                        items = items.filterNot { itemId(it) == id }
                    }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ManagedRow(
    name: String,
    subtitle: String,
    executeLabel: String,
    onExecute: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }

    Box {
        Column(
            Modifier.fillMaxWidth().clickable { menuOpen = true }.padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text("$executeLabel $name") },
                leadingIcon = { Icon(Icons.Filled.Send, contentDescription = null) },
                onClick = { menuOpen = false; onExecute() },
            )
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
