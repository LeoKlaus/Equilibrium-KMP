package me.wehrfritz.equilibrium.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.wehrfritz.equilibrium.ui.components.CurrentSceneBar
import me.wehrfritz.equilibrium.ui.devices.DevicesScreen
import me.wehrfritz.equilibrium.ui.scenes.SceneDetailScreen
import me.wehrfritz.equilibrium.ui.scenes.ScenesScreen
import me.wehrfritz.equilibrium.ui.settings.SettingsScreen

private enum class Tab(val label: String, val icon: ImageVector) {
    Scenes("Scenes", Icons.Filled.Tv),
    Devices("Devices", Icons.Filled.DeveloperBoard),
    Settings("Settings", Icons.Filled.Settings),
}

/**
 * Ported from `ContentView.swift`: the Scenes / Devices / Settings tabs, the
 * current-scene bar, and the status-websocket lifecycle.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {
    val session = LocalEquilibriumSession.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var tab by rememberSaveable { mutableStateOf(Tab.Scenes) }
    var sceneSheet by remember { mutableStateOf(false) }

    fun toast(message: String) {
        scope.launch { snackbar.showSnackbar(message) }
    }

    // Post-connection websocket failures surface here (mirrors iOS' ErrorHandler).
    LaunchedEffect(session) {
        session.errors.collect { snackbar.showSnackbar(it.message ?: "Error") }
    }

    val hubId = session.currentHub.collectAsState().value?.id

    // Open the status socket for as long as this screen is composed (reconnecting when
    // the hub changes); close it on exit.
    LaunchedEffect(session, hubId) {
        try {
            session.connectStatusSocket()
            awaitCancellation()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            snackbar.showSnackbar("Status socket: ${e.message ?: e::class.simpleName}")
            awaitCancellation()
        } finally {
            withContext(NonCancellable) { runCatching { session.closeStatusSocket() } }
        }
    }

    // Each tab screen has its own top bar that handles the status-bar inset, so the
    // outer scaffold must not apply it a second time.
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            Column {
                CurrentSceneBar(onOpen = { sceneSheet = true }, onError = ::toast)
                ShortNavigationBar {
                    Tab.entries.forEach { entry ->
                        ShortNavigationBarItem(
                            selected = tab == entry,
                            onClick = { tab = entry },
                            icon = { Icon(entry.icon, contentDescription = entry.label) },
                            label = { Text(entry.label) },
                        )
                    }
                }
            }
        },
    ) { insets ->
        val currentScene = session.currentSceneStatus.collectAsState().value?.currentScene
        if (sceneSheet && currentScene != null) {
            ModalBottomSheet(onDismissRequest = { sceneSheet = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
                SceneDetailScreen(initial = currentScene, onBack = { sceneSheet = false }, onEdit = null, onError = ::toast, allowsEditing = false)
            }
        }
        Box(Modifier.fillMaxSize().padding(insets)) {
            when (tab) {
                Tab.Scenes -> ScenesScreen(onError = ::toast)
                Tab.Devices -> DevicesScreen(onError = ::toast)
                Tab.Settings -> SettingsScreen(onError = ::toast)
            }
        }
    }
}
