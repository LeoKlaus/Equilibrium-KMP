package me.wehrfritz.equilibrium.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import me.wehrfritz.equilibrium.api.Scene
import me.wehrfritz.equilibrium.hub.DiscoveredService
import me.wehrfritz.equilibrium.hub.HubRepository
import me.wehrfritz.equilibrium.hub.HubShortcutsApi
import me.wehrfritz.equilibrium.storage.AndroidKeyValueStore

/** Shown when a widget is added or reconfigured: choose the hub, then the scenes the widget lists. */
class WidgetConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return finish()

        val hubs = HubRepository(AndroidKeyValueStore(this)).hubs.value
        val store = WidgetConfigStore(this)

        setContent {
            val scope = rememberCoroutineScope()
            var hub by androidx.compose.runtime.remember { mutableStateOf<DiscoveredService?>(null) }
            val selected = androidx.compose.runtime.remember { mutableStateListOf<Int>().apply { addAll(store.sceneIds(widgetId)) } }
            val scenes by produceState<List<Scene>?>(null, hub) {
                val chosen = hub ?: return@produceState
                value = null
                val api = HubShortcutsApi(chosen)
                value = try { api.scenes().filter { it.id != null } } catch (_: Exception) { emptyList() } finally { api.close() }
            }

            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.safeDrawingPadding().padding(24.dp).verticalScroll(rememberScrollState())) {
                        val chosen = hub
                        if (chosen == null) {
                            Text("Choose a hub", style = MaterialTheme.typography.headlineSmall)
                            if (hubs.isEmpty()) {
                                Text("No hubs yet. Connect to a hub in Equilibrium first.", Modifier.padding(top = 16.dp))
                            }
                            hubs.forEach { candidate ->
                                Text(
                                    "${candidate.name} (${candidate.host}:${candidate.port})",
                                    Modifier.fillMaxWidth().clickable {
                                        if (store.hubId(widgetId) != candidate.id) selected.clear()
                                        hub = candidate
                                    }.padding(vertical = 16.dp),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                        } else {
                            Text("Scenes to show", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                "When no scene is selected, all of ${chosen.name}'s scenes are shown while nothing is running.",
                                Modifier.padding(vertical = 8.dp),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            val list = scenes
                            when {
                                list == null -> Text("Loading scenes…", Modifier.padding(vertical = 16.dp))
                                list.isEmpty() -> Text("Couldn't load scenes from this hub.", Modifier.padding(vertical = 16.dp))
                                else -> list.forEach { scene ->
                                    val id = scene.id!!
                                    Row(
                                        Modifier.fillMaxWidth().clickable { if (id in selected) selected.remove(id) else selected.add(id) },
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Checkbox(id in selected, onCheckedChange = { if (it) selected.add(id) else selected.remove(id) })
                                        Text(scene.name ?: "Scene $id")
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    store.save(widgetId, chosen.id, selected.toSet())
                                    setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
                                    scope.launch {
                                        refreshWidgets(this@WidgetConfigActivity)
                                        finish()
                                    }
                                },
                                Modifier.padding(top = 24.dp),
                            ) { Text("Done") }
                        }
                    }
                }
            }
        }
    }
}
