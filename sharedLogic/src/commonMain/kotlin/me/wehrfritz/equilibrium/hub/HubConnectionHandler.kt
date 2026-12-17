package me.wehrfritz.equilibrium.hub

import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.serialization.JsonConvertException
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readBytes
import io.ktor.websocket.readText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import me.wehrfritz.equilibrium.api.ApiEndpoint
import me.wehrfritz.equilibrium.api.BleDevice
import me.wehrfritz.equilibrium.api.Command
import me.wehrfritz.equilibrium.api.CommandType
import me.wehrfritz.equilibrium.api.Device
import me.wehrfritz.equilibrium.api.EquilibriumApiException
import me.wehrfritz.equilibrium.api.EquilibriumApiHandler
import me.wehrfritz.equilibrium.api.IrResponse
import me.wehrfritz.equilibrium.api.Layout
import me.wehrfritz.equilibrium.api.LayoutCatalog
import me.wehrfritz.equilibrium.api.LayoutResponse
import me.wehrfritz.equilibrium.api.Macro
import me.wehrfritz.equilibrium.api.Scene
import me.wehrfritz.equilibrium.api.ServerInfo
import me.wehrfritz.equilibrium.api.StatusReport
import me.wehrfritz.equilibrium.api.UserImage
import me.wehrfritz.equilibrium.api.ModulesManifest
import me.wehrfritz.equilibrium.api.Webhook
import me.wehrfritz.equilibrium.api.WebhookPlaceholder
import me.wehrfritz.equilibrium.api.equilibriumJson

/** Ported from `HubConnectionHandler.swift` and its `Convenience Methods/` extensions. */

private val defaultApiHandlerFactory: (DiscoveredService) -> EquilibriumApiHandler =
    { service -> EquilibriumApiHandler(service.host, service.port) }

// Every Swift-facing `suspend fun` below carries `@Throws(CancellationException::class,
// Exception::class)` so its exceptions cross the Kotlin/Native → Swift boundary as a
// catchable `NSError` instead of terminating the process. `CancellationException` is
// listed first so coroutine cancellation still surfaces as Swift cancellation.

private const val STATUS_RETRY_MIN_MS = 1_000L
private const val STATUS_RETRY_MAX_MS = 10_000L

/** Ported from `HubConnectionHandler/HubConnectionError.swift`. */
sealed class HubConnectionException(message: String) : Exception(message) {
    class NoApiHandler : HubConnectionException("Couldn't access ApiHandler")
    class InvalidInput : HubConnectionException("The given input was invalid")
    class InvalidServerResponse : HubConnectionException("The server response was invalid or unexpected")
}

/**
 * Swift's `@Observable` state holder becomes a plain class exposing [StateFlow]s.
 * The primary constructor ([apiHandlerFactory], [scope]) is `internal` for tests;
 * Swift/ObjC callers use `HubConnectionHandler(repository)`.
 */
class HubConnectionHandler internal constructor(
    private val repository: HubRepository,
    private val apiHandlerFactory: (DiscoveredService) -> EquilibriumApiHandler,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    constructor(repository: HubRepository) : this(repository, defaultApiHandlerFactory)

    /** The active hub — mirrors [HubRepository.currentHub]. */
    val currentHub: StateFlow<DiscoveredService?> get() = repository.currentHub

    private var activeHubId: String? = repository.currentHub.value?.id

    private val _apiHandler = MutableStateFlow(makeHandler(repository.currentHub.value))
    val apiHandler: StateFlow<EquilibriumApiHandler?> = _apiHandler.asStateFlow()

    private val _currentSceneStatus = MutableStateFlow<StatusReport?>(null)
    val currentSceneStatus: StateFlow<StatusReport?> = _currentSceneStatus.asStateFlow()

    private val _scenes = MutableStateFlow<List<Scene>>(emptyList())
    val scenes: StateFlow<List<Scene>> = _scenes.asStateFlow()

    private val _devices = MutableStateFlow<List<Device>>(emptyList())
    val devices: StateFlow<List<Device>> = _devices.asStateFlow()

    /** Replaces Swift's `ErrorHandler.shared.handle(...)`; the UI layer collects and surfaces these. */
    private val _errors = MutableSharedFlow<Throwable>(extraBufferCapacity = 8)
    val errors: SharedFlow<Throwable> = _errors.asSharedFlow()

    private var statusSession: DefaultClientWebSocketSession? = null
    private var statusJob: Job? = null

    init {
        // React to the current hub being changed elsewhere (e.g. a hub-list screen).
        scope.launch {
            repository.currentHub.collect { service ->
                if (service?.id != activeHubId) applyHub(service)
            }
        }
    }

    /** Selects [service] as the current hub (persisted via the repository) and connects. */
    fun switchToHub(service: DiscoveredService) {
        applyHub(service)
        repository.selectHub(service)
    }

    /** Health-checks a hub (GET `/info`) without selecting it — for the "add hub" flow. */
    @Throws(CancellationException::class, Exception::class)
    suspend fun testConnection(service: DiscoveredService): ServerInfo {
        val probe = apiHandlerFactory(service)
        return try {
            probe.serverInfo()
        } catch (e: JsonConvertException) {
            throw EquilibriumApiException.NoValidServerResponse()
        } catch (e: SerializationException) {
            throw EquilibriumApiException.NoValidServerResponse()
        } finally {
            probe.close()
        }
    }

    private fun applyHub(service: DiscoveredService?) {
        activeHubId = service?.id
        _apiHandler.value = makeHandler(service)
        _scenes.value = emptyList()
        _devices.value = emptyList()
        _currentSceneStatus.value = null
    }

    private fun makeHandler(service: DiscoveredService?): EquilibriumApiHandler? =
        service?.let { runCatching { apiHandlerFactory(it) }.getOrNull() }

    private fun requireApi(): EquilibriumApiHandler =
        _apiHandler.value ?: throw HubConnectionException.NoApiHandler()

    // region Scenes
    @Throws(CancellationException::class, Exception::class)
    suspend fun getScenes(): List<Scene> =
        requireApi().getAs<List<Scene>>(ApiEndpoint.Scenes).also { _scenes.value = it }

    @Throws(CancellationException::class, Exception::class)
    suspend fun getScene(id: Int): Scene = requireApi().getAs(ApiEndpoint.Scene(id))

    @Throws(CancellationException::class, Exception::class)
    suspend fun createScene(scene: Scene): Scene =
        requireApi().post<Scene>(ApiEndpoint.Scenes, scene).also { created ->
            _scenes.value = _scenes.value.filterNot { it.id == created.id } + created
        }

    @Throws(CancellationException::class, Exception::class)
    suspend fun updateScene(scene: Scene): Scene {
        val id = scene.id ?: throw HubConnectionException.InvalidInput()
        return requireApi().patch<Scene>(ApiEndpoint.Scene(id), scene).also { updated ->
            _scenes.value = _scenes.value.map { if (it.id == updated.id) updated else it }
        }
    }

    @Throws(CancellationException::class, Exception::class)
    suspend fun deleteScene(id: Int) {
        requireApi().delete(ApiEndpoint.Scene(id))
        _scenes.value = _scenes.value.filterNot { it.id == id }
    }

    /** One-shot GET; unlike the websocket it does not update [currentSceneStatus] (matches Swift). */
    @Throws(CancellationException::class, Exception::class)
    suspend fun getCurrentStatus(): StatusReport = requireApi().getAs(ApiEndpoint.SystemStatus)

    @Throws(CancellationException::class, Exception::class)
    suspend fun setCurrentScene(id: Int) = requireApi().post(ApiEndpoint.SetCurrentScene(id))

    @Throws(CancellationException::class, Exception::class)
    suspend fun startScene(id: Int) = requireApi().post(ApiEndpoint.StartScene(id))

    @Throws(CancellationException::class, Exception::class)
    suspend fun stopCurrentScene() = requireApi().post(ApiEndpoint.StopCurrentScene)
    // endregion

    // region Commands
    @Throws(CancellationException::class, Exception::class)
    suspend fun getCommands(): List<Command> = requireApi().getAs(ApiEndpoint.Commands)

    @Throws(CancellationException::class, Exception::class)
    suspend fun getCommand(id: Int): Command = requireApi().getAs(ApiEndpoint.Command(id))

    @Throws(CancellationException::class, Exception::class)
    suspend fun createCommand(command: Command): Command = requireApi().post(ApiEndpoint.Commands, command)

    @Throws(CancellationException::class, Exception::class)
    suspend fun updateCommand(command: Command): Command {
        val id = command.id ?: throw HubConnectionException.InvalidInput()
        return requireApi().put<Command, Command>(ApiEndpoint.Command(id), command)
    }

    @Throws(CancellationException::class, Exception::class)
    suspend fun deleteCommand(id: Int) = requireApi().delete(ApiEndpoint.Command(id))

    @Throws(CancellationException::class, Exception::class)
    suspend fun sendCommand(id: Int) = requireApi().post(ApiEndpoint.SendCommand(id))
    // endregion

    // region Devices
    /** Swift returns `Void` and caches into `self.devices`; this also returns the list for convenience. */
    @Throws(CancellationException::class, Exception::class)
    suspend fun getDevices(): List<Device> =
        requireApi().getAs<List<Device>>(ApiEndpoint.Devices).also { _devices.value = it }

    @Throws(CancellationException::class, Exception::class)
    suspend fun getDevice(id: Int): Device = requireApi().getAs(ApiEndpoint.Device(id))

    @Throws(CancellationException::class, Exception::class)
    suspend fun createDevice(device: Device): Device =
        requireApi().post<Device>(ApiEndpoint.Devices, device).also { created ->
            _devices.value = _devices.value.filterNot { it.id == created.id } + created
        }

    @Throws(CancellationException::class, Exception::class)
    suspend fun updateDevice(device: Device): Device {
        val id = device.id ?: throw HubConnectionException.InvalidInput()
        return requireApi().patch<Device>(ApiEndpoint.Device(id), device).also { updated ->
            _devices.value = _devices.value.map { if (it.id == updated.id) updated else it }
        }
    }

    @Throws(CancellationException::class, Exception::class)
    suspend fun deleteDevice(id: Int) {
        requireApi().delete(ApiEndpoint.Device(id))
        _devices.value = _devices.value.filterNot { it.id == id }
    }
    // endregion

    // region Layouts
    @Throws(CancellationException::class, Exception::class)
    suspend fun getDeviceLayout(id: Int): LayoutResponse = requireApi().getAs(ApiEndpoint.DeviceLayout(id))

    @Throws(CancellationException::class, Exception::class)
    suspend fun saveDeviceLayout(id: Int, layout: Layout): LayoutResponse =
        requireApi().put(ApiEndpoint.DeviceLayout(id), layout)

    /** Discards the saved layout; the response is the generated default. */
    @Throws(CancellationException::class, Exception::class)
    suspend fun resetDeviceLayout(id: Int): LayoutResponse = requireApi().deleteAs(ApiEndpoint.DeviceLayout(id))

    @Throws(CancellationException::class, Exception::class)
    suspend fun getSceneLayout(id: Int): LayoutResponse = requireApi().getAs(ApiEndpoint.SceneLayout(id))

    @Throws(CancellationException::class, Exception::class)
    suspend fun saveSceneLayout(id: Int, layout: Layout): LayoutResponse =
        requireApi().put(ApiEndpoint.SceneLayout(id), layout)

    @Throws(CancellationException::class, Exception::class)
    suspend fun resetSceneLayout(id: Int): LayoutResponse = requireApi().deleteAs(ApiEndpoint.SceneLayout(id))

    @Throws(CancellationException::class, Exception::class)
    suspend fun getLayoutCatalog(): LayoutCatalog = requireApi().getAs(ApiEndpoint.LayoutComponents)

    fun deviceLayoutEditor(id: Int) = LayoutEditor(
        fetch = { getDeviceLayout(id) },
        persist = { saveDeviceLayout(id, it) },
        discard = { resetDeviceLayout(id) },
        fetchCatalog = { getLayoutCatalog() },
    )

    fun sceneLayoutEditor(id: Int) = LayoutEditor(
        fetch = { getSceneLayout(id) },
        persist = { saveSceneLayout(id, it) },
        discard = { resetSceneLayout(id) },
        fetchCatalog = { getLayoutCatalog() },
    )
    // endregion

    // region Bluetooth
    @Throws(CancellationException::class, Exception::class)
    suspend fun getBleDevices(): List<BleDevice> = requireApi().getAs(ApiEndpoint.BluetoothDevices)

    @Throws(CancellationException::class, Exception::class)
    suspend fun advertiseBle() = requireApi().post(ApiEndpoint.BluetoothStartAdvert)

    @Throws(CancellationException::class, Exception::class)
    suspend fun pairBle() = requireApi().post(ApiEndpoint.BluetoothStartPairing)

    @Throws(CancellationException::class, Exception::class)
    suspend fun connectBleDevice(address: String) = requireApi().post(ApiEndpoint.BluetoothConnect(address))

    @Throws(CancellationException::class, Exception::class)
    suspend fun disconnectBleDevices() = requireApi().post(ApiEndpoint.BluetoothDisconnect)
    // endregion

    // region Images
    @Throws(CancellationException::class, Exception::class)
    suspend fun getImages(): List<UserImage> = requireApi().getAs(ApiEndpoint.Images)

    @Throws(CancellationException::class, Exception::class)
    suspend fun getImage(id: Int): ByteArray = requireApi().get(ApiEndpoint.Image(id))

    /** Swift takes a `fileURL: URL`; `commonMain` has no filesystem, so the caller supplies bytes + metadata. */
    @Throws(CancellationException::class, Exception::class)
    suspend fun uploadImage(fileName: String, contentType: String, bytes: ByteArray): UserImage =
        requireApi().postMultipartForm(ApiEndpoint.Images, fileName, contentType, bytes)

    @Throws(CancellationException::class, Exception::class)
    suspend fun deleteImage(id: Int) = requireApi().delete(ApiEndpoint.Image(id))
    // endregion

    // region Macros
    @Throws(CancellationException::class, Exception::class)
    suspend fun getMacros(): List<Macro> = requireApi().getAs(ApiEndpoint.Macros)

    @Throws(CancellationException::class, Exception::class)
    suspend fun getMacro(id: Int): Macro = requireApi().getAs(ApiEndpoint.Macro(id))

    @Throws(CancellationException::class, Exception::class)
    suspend fun createMacro(macro: Macro): Macro = requireApi().post(ApiEndpoint.Macros, macro)

    @Throws(CancellationException::class, Exception::class)
    suspend fun updateMacro(macro: Macro): Macro {
        val id = macro.id ?: throw HubConnectionException.InvalidInput()
        return requireApi().patch(ApiEndpoint.Macro(id), macro)
    }

    @Throws(CancellationException::class, Exception::class)
    suspend fun deleteMacro(id: Int) = requireApi().delete(ApiEndpoint.Macro(id))

    @Throws(CancellationException::class, Exception::class)
    suspend fun sendMacro(id: Int) = requireApi().post(ApiEndpoint.SendMacro(id))
    // endregion

    // region Webhooks
    /** Whether the hub has the optional webhook module switched on. */
    @Throws(CancellationException::class, Exception::class)
    suspend fun webhooksEnabled(): Boolean =
        requireApi().getAs<ModulesManifest>(ApiEndpoint.SystemModules).modules.any { it.name == "webhooks" }

    @Throws(CancellationException::class, Exception::class)
    suspend fun getWebhooks(): List<Webhook> = requireApi().getAs(ApiEndpoint.Webhooks)

    @Throws(CancellationException::class, Exception::class)
    suspend fun createWebhook(webhook: Webhook): Webhook = requireApi().post(ApiEndpoint.Webhooks, webhook)

    @Throws(CancellationException::class, Exception::class)
    suspend fun updateWebhook(webhook: Webhook): Webhook {
        val id = webhook.id ?: throw HubConnectionException.InvalidInput()
        return requireApi().patch(ApiEndpoint.Webhook(id), webhook)
    }

    @Throws(CancellationException::class, Exception::class)
    suspend fun deleteWebhook(id: Int) = requireApi().delete(ApiEndpoint.Webhook(id))

    @Throws(CancellationException::class, Exception::class)
    suspend fun getWebhookEvents(): List<String> = requireApi().getAs(ApiEndpoint.WebhookEvents)

    @Throws(CancellationException::class, Exception::class)
    suspend fun getWebhookPlaceholders(): List<WebhookPlaceholder> =
        requireApi().getAs(ApiEndpoint.WebhookPlaceholders)
    // endregion

    // region WebSockets
    /**
     * Keeps `/ws/status` open on [scope], decoding each frame as a [StatusReport] into [currentSceneStatus].
     * Closes any existing status stream first and clears the status until the new one reports. When the connection can't be opened or drops, the status is
     * cleared (it can't be trusted any more) and the connection is retried with a growing delay; the first
     * failure of an outage goes to [errors].
     */
    @Throws(CancellationException::class, Exception::class)
    suspend fun connectToStatusWebsocket() {
        val api = requireApi()
        closeStatusWebsocket()
        _currentSceneStatus.value = null

        statusJob = scope.launch {
            var retryDelay = STATUS_RETRY_MIN_MS
            var reported = false
            while (isActive) {
                try {
                    val session = api.openWebSocket(ApiEndpoint.WsStatus)
                    statusSession = session
                    retryDelay = STATUS_RETRY_MIN_MS
                    reported = false
                    for (frame in session.incoming) {
                        val text = frame.textOrNull() ?: continue
                        _currentSceneStatus.value = equilibriumJson.decodeFromString<StatusReport>(text)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (!reported) _errors.tryEmit(e)
                    reported = true
                } finally {
                    runCatching { statusSession?.close() }
                    statusSession = null
                }
                _currentSceneStatus.value = null
                delay(retryDelay)
                retryDelay = minOf(retryDelay * 2, STATUS_RETRY_MAX_MS)
            }
        }
    }

    @Throws(CancellationException::class, Exception::class)
    suspend fun closeStatusWebsocket() {
        statusJob?.cancelAndJoin()
        statusJob = null
        runCatching { statusSession?.close() }
        statusSession = null
    }

    /**
     * Opens `/ws/commands`, sends [command], then streams [IrResponse]s to [onResponse] until
     * `DONE`/`CANCELLED` or the calling coroutine is cancelled. Mirrors `createIrCommand(command:callback:)`.
     */
    @Throws(CancellationException::class, Exception::class)
    suspend fun createIrCommand(command: Command, onResponse: (IrResponse) -> Unit) {
        val api = requireApi()
        if (command.type != CommandType.IR) throw HubConnectionException.InvalidInput()

        val session = api.openWebSocket(ApiEndpoint.WsCommands)
        try {
            session.send(Frame.Text(equilibriumJson.encodeToString(command)))
            for (frame in session.incoming) {
                val text = frame.textOrNull() ?: throw HubConnectionException.InvalidServerResponse()
                val response = equilibriumJson.decodeFromString<IrResponse>(text)
                onResponse(response)
                if (response == IrResponse.DONE || response == IrResponse.CANCELLED) break
            }
        } finally {
            runCatching { session.close() }
        }
    }
    // endregion

    /** Cancels the internal [scope] and any live status stream. */
    fun dispose() {
        scope.cancel()
    }
}

private fun Frame.textOrNull(): String? = when (this) {
    is Frame.Text -> readText()
    is Frame.Binary -> readBytes().decodeToString()
    else -> null
}
