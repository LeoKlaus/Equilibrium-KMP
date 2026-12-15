package me.wehrfritz.equilibrium.ui.scenes

import androidx.compose.foundation.ExperimentalFoundationApi
import me.wehrfritz.equilibrium.ui.components.contextMenuClickable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.wehrfritz.equilibrium.api.Scene
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession
import me.wehrfritz.equilibrium.ui.SceneTool
import me.wehrfritz.equilibrium.ui.components.DeleteConfirmDialog

private sealed interface ScenesRoute {
    data object List : ScenesRoute
    data class Detail(val scene: Scene) : ScenesRoute
    data class Edit(val scene: Scene) : ScenesRoute
    data class Tool(val tool: SceneTool, val scene: Scene) : ScenesRoute
    data object Create : ScenesRoute
    data class Setup(val scene: Scene) : ScenesRoute
}

/**
 * Ported from `Scenes/ScenesView.swift` plus its navigation targets. Hosts a small
 * back stack: list → detail / create / edit.
 */
@Composable
fun ScenesScreen(onError: (String) -> Unit) {
    val backStack: SnapshotStateList<ScenesRoute> =
        remember { listOf<ScenesRoute>(ScenesRoute.List).toMutableStateList() }

    fun push(route: ScenesRoute) { backStack.add(route) }
    fun pop() { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }

    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = backStack.size > 1,
        onBackCompleted = ::pop,
    )

    when (val route = backStack.last()) {
        ScenesRoute.List -> ScenesList(
            onOpen = { push(ScenesRoute.Detail(it)) },
            onEdit = { push(ScenesRoute.Edit(it)) },
            onCreate = { push(ScenesRoute.Create) },
            onError = onError,
        )
        is ScenesRoute.Detail -> SceneDetailScreen(
            initial = route.scene,
            onBack = ::pop,
            onEdit = { push(ScenesRoute.Edit(it)) },
            onError = onError,
            onOpenTool = { tool, scene -> push(ScenesRoute.Tool(tool, scene)) },
        )
        is ScenesRoute.Tool -> route.tool.content(route.scene, ::pop)
        is ScenesRoute.Edit -> CreateSceneScreen(
            existing = route.scene,
            onBack = ::pop,
            onSaved = { pop() },
            onError = onError,
        )
        ScenesRoute.Create -> CreateSceneScreen(
            existing = null,
            onBack = ::pop,
            onSaved = { scene -> pop(); push(ScenesRoute.Setup(scene)) },
            onError = onError,
        )
        is ScenesRoute.Setup -> SceneSetupAssistant(route.scene, onDone = ::pop, onError = onError)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun ScenesList(
    onOpen: (Scene) -> Unit,
    onEdit: (Scene) -> Unit,
    onCreate: () -> Unit,
    onError: (String) -> Unit,
) {
    val session = LocalEquilibriumSession.current
    val scope = rememberCoroutineScope()
    val scenes by session.scenes.collectAsState()
    val status by session.currentSceneStatus.collectAsState()
    var loading by remember { mutableStateOf(true) }
    var pendingDelete by remember { mutableStateOf<Scene?>(null) }

    suspend fun refresh() {
        loading = true
        try {
            session.loadScenes()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError("Couldn't load scenes: ${e.message ?: e::class.simpleName}")
        } finally {
            loading = false
        }
    }

    LaunchedEffect(session) { refresh() }

    fun start(scene: Scene) {
        val id = scene.id
        if (id == null) { onError("Scene ${scene.name.orEmpty()} has no ID"); return }
        scope.launch {
            try {
                session.startScene(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError("Couldn't start scene: ${e.message ?: e::class.simpleName}")
            }
        }
    }

    fun stop() {
        scope.launch {
            try {
                session.stopCurrentScene()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError("Couldn't stop scene: ${e.message ?: e::class.simpleName}")
            }
        }
    }

    fun delete(scene: Scene) {
        val id = scene.id
        if (id == null) { onError("Scene ${scene.name.orEmpty()} has no ID"); return }
        scope.launch {
            try {
                session.deleteScene(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError("Couldn't delete scene: ${e.message ?: e::class.simpleName}")
            }
        }
    }

    pendingDelete?.let { scene ->
        DeleteConfirmDialog(
            name = scene.name ?: "Scene",
            onConfirm = { pendingDelete = null; delete(scene) },
            onDismiss = { pendingDelete = null },
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = { TopAppBar(title = { Text("Scenes") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreate,
                text = { Text("Add Scene") },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            )
        },
    ) { insets ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(insets),
            contentPadding = PaddingValues(vertical = 8.dp),
        ) {
            if (scenes.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        if (loading) {
                            CircularProgressIndicator()
                        } else {
                            TextButton(onClick = onCreate) { Text("No scenes found. Create one now?") }
                        }
                    }
                }
            }

            items(scenes, key = { it.id ?: it.hashCode() }) { scene ->
                SceneRow(
                    scene = scene,
                    status = status,
                    onOpen = { onOpen(scene) },
                    onStart = { start(scene) },
                    onStop = ::stop,
                    onEdit = { onEdit(scene) },
                    onDelete = { pendingDelete = scene },
                )
                HorizontalDivider()
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SceneRow(
    scene: Scene,
    status: me.wehrfritz.equilibrium.api.StatusReport?,
    onOpen: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val isCurrent = status?.currentScene == scene

    Box {
        Box(
            Modifier
                .fillMaxWidth()
                .contextMenuClickable(onClick = onOpen, onMenu = { menuOpen = true })
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            SceneListItem(scene = scene, status = status, onStart = onStart, onStop = onStop)
        }

        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            if (isCurrent) {
                DropdownMenuItem(
                    text = { Text("Stop ${scene.name ?: "Scene"}") },
                    leadingIcon = { Icon(Icons.Filled.Stop, contentDescription = null) },
                    onClick = { menuOpen = false; onStop() },
                )
            } else {
                DropdownMenuItem(
                    text = { Text("Start ${scene.name ?: "Scene"}") },
                    leadingIcon = { Icon(Icons.Filled.PlayArrow, contentDescription = null) },
                    onClick = { menuOpen = false; onStart() },
                )
            }
            DropdownMenuItem(
                text = { Text("Edit ${scene.name ?: "Scene"}") },
                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                onClick = { menuOpen = false; onEdit() },
            )
            DropdownMenuItem(
                text = { Text("Delete ${scene.name ?: "Scene"}", color = MaterialTheme.colorScheme.error) },
                leadingIcon = {
                    Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                },
                onClick = { menuOpen = false; onDelete() },
            )
        }
    }
}
