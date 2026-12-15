package me.wehrfritz.equilibrium.hub

import kotlinx.coroutines.CancellationException
import me.wehrfritz.equilibrium.api.ApiEndpoint
import me.wehrfritz.equilibrium.api.Command
import me.wehrfritz.equilibrium.api.Device
import me.wehrfritz.equilibrium.api.EquilibriumApiHandler
import me.wehrfritz.equilibrium.api.Scene
import me.wehrfritz.equilibrium.api.StatusReport

/**
 * A short-lived client for one specific hub, for platform shortcut integrations (App Intents, Android shortcuts)
 * that pick the hub per invocation instead of using the app's current connection. Call [close] when done.
 */
class HubShortcutsApi internal constructor(private val api: EquilibriumApiHandler) {

    constructor(service: DiscoveredService) : this(EquilibriumApiHandler(service.host, service.port))

    @Throws(CancellationException::class, Exception::class)
    suspend fun scenes(): List<Scene> = api.getAs(ApiEndpoint.Scenes)

    /** The running scene and device states. */
    @Throws(CancellationException::class, Exception::class)
    suspend fun status(): StatusReport = api.getAs(ApiEndpoint.SystemStatus)

    @Throws(CancellationException::class, Exception::class)
    suspend fun devices(): List<Device> = api.getAs(ApiEndpoint.Devices)

    /** Commands that don't belong to any device. */
    @Throws(CancellationException::class, Exception::class)
    suspend fun standaloneCommands(): List<Command> =
        api.getAs<List<Command>>(ApiEndpoint.Commands).filter { it.deviceId == null && it.device == null }

    @Throws(CancellationException::class, Exception::class)
    suspend fun image(id: Int): ByteArray = api.get(ApiEndpoint.Image(id))

    @Throws(CancellationException::class, Exception::class)
    suspend fun startScene(id: Int) = api.post(ApiEndpoint.StartScene(id))

    @Throws(CancellationException::class, Exception::class)
    suspend fun stopCurrentScene() = api.post(ApiEndpoint.StopCurrentScene)

    @Throws(CancellationException::class, Exception::class)
    suspend fun sendCommand(id: Int) = api.post(ApiEndpoint.SendCommand(id))

    fun close() = api.close()
}
