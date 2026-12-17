package me.wehrfritz.equilibrium.ui

import androidx.compose.runtime.staticCompositionLocalOf
import me.wehrfritz.equilibrium.api.BleDevice
import me.wehrfritz.equilibrium.api.Command
import me.wehrfritz.equilibrium.api.Device
import me.wehrfritz.equilibrium.api.IrResponse
import me.wehrfritz.equilibrium.api.Macro
import me.wehrfritz.equilibrium.api.Scene
import me.wehrfritz.equilibrium.api.ServerInfo
import me.wehrfritz.equilibrium.api.Webhook
import me.wehrfritz.equilibrium.api.WebhookPlaceholder
import me.wehrfritz.equilibrium.api.UserImage
import me.wehrfritz.equilibrium.api.StatusReport
import me.wehrfritz.equilibrium.hub.DiscoveredService
import me.wehrfritz.equilibrium.hub.HubConnectionHandler
import me.wehrfritz.equilibrium.hub.HubDiscovery
import me.wehrfritz.equilibrium.hub.HubRepository
import me.wehrfritz.equilibrium.hub.NoOpHubDiscovery
import me.wehrfritz.equilibrium.storage.AppSettings
import me.wehrfritz.equilibrium.ui.components.PickedImage

/**
 * Compose-side counterpart of the SwiftUI `HubSession` facade. Owns the
 * [HubConnectionHandler] over a [HubRepository]; screens observe its [kotlinx.coroutines.flow.StateFlow]s
 * with `collectAsState()` and call the `suspend` actions directly.
 */
class EquilibriumSession(
    val repository: HubRepository,
    val settings: AppSettings,
    val discovery: HubDiscovery = NoOpHubDiscovery(),
    val handler: HubConnectionHandler = HubConnectionHandler(repository),
) {
    // region observable state
    val hubs get() = repository.hubs
    val currentHub get() = repository.currentHub
    val scenes get() = handler.scenes
    val devices get() = handler.devices
    val currentSceneStatus get() = handler.currentSceneStatus
    val errors get() = handler.errors
    // endregion

    // region hub inventory
    suspend fun testConnection(service: DiscoveredService): ServerInfo = handler.testConnection(service)

    fun switchToHub(service: DiscoveredService) = handler.switchToHub(service)

    /**
     * Removes [service] from the saved hubs. Like the iOS app, removing the current hub
     * switches to another saved one if there is one; otherwise nothing is selected.
     */
    fun removeHub(service: DiscoveredService) {
        val wasCurrent = currentHub.value?.id == service.id
        val next = hubs.value.firstOrNull { it.id != service.id }
        repository.removeHub(service)
        if (wasCurrent && next != null) switchToHub(next)
    }

    fun forgetCurrentHub() = repository.clearCurrent()
    // endregion

    // region status websocket
    suspend fun connectStatusSocket() = handler.connectToStatusWebsocket()

    suspend fun closeStatusSocket() = handler.closeStatusWebsocket()
    // endregion

    // region scenes
    suspend fun loadScenes(): List<Scene> = handler.getScenes()

    suspend fun scene(id: Int): Scene = handler.getScene(id)

    suspend fun createScene(scene: Scene): Scene = handler.createScene(scene)

    suspend fun updateScene(scene: Scene): Scene = handler.updateScene(scene)

    suspend fun deleteScene(id: Int) = handler.deleteScene(id)

    suspend fun startScene(id: Int) = handler.startScene(id)

    suspend fun stopCurrentScene() = handler.stopCurrentScene()
    // endregion

    // region macros / devices / images
    suspend fun loadMacros(): List<Macro> = handler.getMacros()

    suspend fun createMacro(macro: Macro): Macro = handler.createMacro(macro)

    suspend fun sendMacro(id: Int) = handler.sendMacro(id)

    suspend fun deleteMacro(id: Int) = handler.deleteMacro(id)

    suspend fun webhooksEnabled(): Boolean = handler.webhooksEnabled()

    suspend fun loadWebhooks(): List<Webhook> = handler.getWebhooks()

    suspend fun createWebhook(webhook: Webhook): Webhook = handler.createWebhook(webhook)

    suspend fun updateWebhook(webhook: Webhook): Webhook = handler.updateWebhook(webhook)

    suspend fun deleteWebhook(id: Int) = handler.deleteWebhook(id)

    suspend fun loadWebhookEvents(): List<String> = handler.getWebhookEvents()

    suspend fun loadWebhookPlaceholders(): List<WebhookPlaceholder> = handler.getWebhookPlaceholders()

    suspend fun loadDevices(): List<Device> = handler.getDevices()

    suspend fun loadDevice(id: Int): Device = handler.getDevice(id)

    suspend fun device(id: Int): Device = handler.getDevice(id)

    fun deviceLayoutEditor(id: Int) = handler.deviceLayoutEditor(id)

    fun sceneLayoutEditor(id: Int) = handler.sceneLayoutEditor(id)

    suspend fun createDevice(device: Device): Device = handler.createDevice(device)

    suspend fun updateDevice(device: Device): Device = handler.updateDevice(device)

    suspend fun deleteDevice(id: Int) = handler.deleteDevice(id)

    suspend fun loadCommands(): List<Command> = handler.getCommands()

    suspend fun sendCommand(id: Int) = handler.sendCommand(id)

    suspend fun deleteCommand(id: Int) = handler.deleteCommand(id)

    suspend fun createCommand(command: Command): Command = handler.createCommand(command)

    suspend fun updateCommand(command: Command): Command = handler.updateCommand(command)

    suspend fun recordIrCommand(command: Command, onResponse: (IrResponse) -> Unit) = handler.createIrCommand(command, onResponse)

    fun isPowered(device: Device, status: StatusReport?): Boolean {
        val id = device.id ?: return false
        return status?.devices?.states?.get(id)?.powered ?: false
    }

    suspend fun imageBytes(id: Int): ByteArray = handler.getImage(id)

    suspend fun loadImages(): List<UserImage> = handler.getImages()

    suspend fun uploadImage(image: PickedImage): UserImage =
        handler.uploadImage(image.fileName, image.contentType, image.bytes)

    suspend fun deleteImage(id: Int) = handler.deleteImage(id)

    suspend fun loadBleDevices(): List<BleDevice> = handler.getBleDevices()

    suspend fun advertiseBle() = handler.advertiseBle()

    suspend fun pairBle() = handler.pairBle()

    suspend fun connectBleDevice(address: String) = handler.connectBleDevice(address)

    suspend fun disconnectBleDevices() = handler.disconnectBleDevices()
    // endregion
}

/** Mirrors SwiftUI's `.environment(session)`. */
val LocalEquilibriumSession = staticCompositionLocalOf<EquilibriumSession> {
    error("EquilibriumSession not provided")
}
