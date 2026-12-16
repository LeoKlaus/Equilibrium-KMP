package me.wehrfritz.equilibrium.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import me.wehrfritz.equilibrium.api.Webhook
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession

@Composable
fun WebhookListScreen(onBack: () -> Unit, onError: (String) -> Unit) {
    val session = LocalEquilibriumSession.current
    var editing by remember { mutableStateOf<Webhook?>(null) }
    var creating by remember { mutableStateOf(false) }
    var reloads by remember { mutableStateOf(0) }

    if (creating || editing != null) {
        EditWebhookScreen(
            existing = editing,
            onBack = { creating = false; editing = null },
            onSaved = { creating = false; editing = null; reloads++ },
            onError = onError,
        )
        return
    }

    ManagedListScreen(
        title = "Webhooks",
        noun = "webhook",
        load = session::loadWebhooks,
        itemId = { it.id },
        itemName = { it.name },
        itemSubtitle = { webhook ->
            val events = if (webhook.events.isEmpty()) "All events" else webhook.events.joinToString { it.removePrefix("scene.") }
            val state = if (webhook.enabled) "" else " · Disabled"
            "${webhook.method.name} ${webhook.url}\n$events$state"
        },
        onEdit = { editing = it },
        onDelete = session::deleteWebhook,
        reloadKey = reloads,
        topBarActions = {
            IconButton(onClick = { creating = true }) { Icon(Icons.Filled.Add, contentDescription = "New webhook") }
        },
        onBack = onBack,
        onError = onError,
    )
}
