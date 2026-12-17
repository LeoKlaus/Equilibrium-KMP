package me.wehrfritz.equilibrium.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.wehrfritz.equilibrium.api.CustomHeader
import me.wehrfritz.equilibrium.api.HttpMethod
import me.wehrfritz.equilibrium.api.Webhook
import me.wehrfritz.equilibrium.api.WebhookBodyFormat
import me.wehrfritz.equilibrium.api.WebhookPlaceholder
import me.wehrfritz.equilibrium.api.toCustomHeaders
import me.wehrfritz.equilibrium.api.toHeaderMap
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession
import me.wehrfritz.equilibrium.ui.components.Caption
import me.wehrfritz.equilibrium.ui.components.SectionLabel
import me.wehrfritz.equilibrium.ui.devices.ChoiceRow

private val bodyMethods = setOf(HttpMethod.POST, HttpMethod.PATCH, HttpMethod.PUT)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditWebhookScreen(
    existing: Webhook?,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onError: (String) -> Unit,
) {
    val session = LocalEquilibriumSession.current
    val scope = rememberCoroutineScope()
    val scenes by session.scenes.collectAsState()
    var allEvents by remember { mutableStateOf<List<String>?>(null) }
    var placeholders by remember { mutableStateOf<List<WebhookPlaceholder>>(emptyList()) }

    LaunchedEffect(Unit) {
        try {
            allEvents = session.loadWebhookEvents()
            placeholders = session.loadWebhookPlaceholders()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError("Couldn't load webhook options: ${e.message ?: e::class.simpleName}")
            allEvents = emptyList()
        }
    }

    var name by remember { mutableStateOf(existing?.name ?: "") }
    var url by remember { mutableStateOf(existing?.url ?: "") }
    var method by remember { mutableStateOf(existing?.method ?: HttpMethod.POST) }
    val headers = remember { (existing?.headers ?: emptyMap()).toCustomHeaders().toMutableStateList() }
    var bodyFormat by remember { mutableStateOf(existing?.bodyFormat ?: WebhookBodyFormat.JSON) }
    var body by remember { mutableStateOf(TextFieldValue(existing?.bodyTemplate ?: "")) }
    val events = remember { (existing?.events ?: emptyList()).toMutableStateList() }
    var allEventTypes by remember { mutableStateOf(existing?.events.isNullOrEmpty()) }
    val sceneIds = remember { (existing?.sceneIds ?: emptyList()).toMutableStateList() }
    var allScenes by remember { mutableStateOf(existing?.sceneIds.isNullOrEmpty()) }
    var enabled by remember { mutableStateOf(existing?.enabled ?: true) }
    var saving by remember { mutableStateOf(false) }

    val canSave = name.isNotBlank() && url.isNotBlank() && (allEventTypes || events.isNotEmpty()) && (allScenes || sceneIds.isNotEmpty()) && !saving

    fun save() {
        val webhook = Webhook(
            id = existing?.id,
            name = name.trim(),
            url = url.trim(),
            method = method,
            headers = headers.filter { it.header.isNotBlank() }.toHeaderMap().ifEmpty { null },
            bodyTemplate = if (method in bodyMethods) body.text.ifBlank { null } else null,
            bodyFormat = bodyFormat,
            events = if (allEventTypes) emptyList() else events.toList(),
            sceneIds = if (allScenes) emptyList() else sceneIds.toList(),
            enabled = enabled,
        )
        saving = true
        scope.launch {
            try {
                if (existing == null) session.createWebhook(webhook) else session.updateWebhook(webhook)
                onSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError("Couldn't save webhook: ${e.message ?: e::class.simpleName}")
            } finally {
                saving = false
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "New Webhook" else "Edit Webhook") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.Close, "Cancel") } },
                actions = {
                    IconButton(onClick = ::save, enabled = canSave) { Icon(Icons.Filled.Save, "Save") }
                },
            )
        },
    ) { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = name, onValueChange = { name = it }, label = { Text("Name") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = url, onValueChange = { url = it }, label = { Text("URL") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            ChoiceRow("Method", method, HttpMethod.entries, { it.name }) { method = it }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()) {
                Text("Enabled")
                Switch(checked = enabled, onCheckedChange = { enabled = it })
            }

            SectionLabel("When to send")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()) {
                Text("All events")
                Switch(checked = allEventTypes, onCheckedChange = { allEventTypes = it })
            }
            val available = allEvents
            if (!allEventTypes && available == null) {
                CircularProgressIndicator()
            } else if (!allEventTypes && available != null) {
                available.forEach { event ->
                    CheckRow(event, event in events) { checked -> if (checked) events.add(event) else events.remove(event) }
                }
            }
            SectionLabel("Scenes")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()) {
                Text("All scenes")
                Switch(checked = allScenes, onCheckedChange = { allScenes = it })
            }
            if (!allScenes) {
                scenes.forEach { scene ->
                    val id = scene.id ?: return@forEach
                    CheckRow(scene.name ?: "Scene $id", id in sceneIds) { checked ->
                        if (checked) sceneIds.add(id) else sceneIds.remove(id)
                    }
                }
            }

            SectionLabel("Headers")
            headers.forEachIndexed { index, header ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = header.header, onValueChange = { headers[index] = header.copy(header = it) },
                        label = { Text("Header") }, singleLine = true, modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = header.value, onValueChange = { headers[index] = header.copy(value = it) },
                        label = { Text("Value") }, singleLine = true, modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { headers.removeAt(index) }) { Icon(Icons.Filled.Delete, "Remove header") }
                }
            }
            OutlinedButton(onClick = { headers.add(CustomHeader()) }) {
                Icon(Icons.Filled.Add, null, Modifier.padding(end = 8.dp).size(18.dp))
                Text("Add Header")
            }

            if (method in bodyMethods) {
                SectionLabel("Body")
                ChoiceRow("Format", bodyFormat, WebhookBodyFormat.entries, {
                    if (it == WebhookBodyFormat.JSON) "JSON" else "Plain text"
                }) { bodyFormat = it }
                OutlinedTextField(
                    value = body, onValueChange = { body = it }, label = { Text("Body template") },
                    minLines = 4, modifier = Modifier.fillMaxWidth(),
                )
                if (placeholders.isNotEmpty()) {
                    Caption("Insert a placeholder at the cursor:")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        placeholders.forEach { placeholder ->
                            AssistChip(
                                onClick = {
                                    val token = "{{ ${placeholder.name} }}"
                                    val start = body.selection.min
                                    body = TextFieldValue(
                                        text = body.text.replaceRange(start, body.selection.max, token),
                                        selection = TextRange(start + token.length),
                                    )
                                },
                                label = { Text(placeholder.name) },
                            )
                        }
                    }
                }
            }
            if (placeholders.isNotEmpty()) {
                SectionLabel("Placeholders")
                Caption("Use these as {{ NAME }} in the body or in header values.")
                placeholders.forEach { Caption("{{ ${it.name} }}: ${it.description}") }
            }
        }
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChecked)
        Text(label, modifier = Modifier.padding(start = 4.dp))
    }
}
