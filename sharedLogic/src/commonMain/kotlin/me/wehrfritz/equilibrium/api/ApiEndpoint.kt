package me.wehrfritz.equilibrium.api

/**
 * [path] is the request path relative to the hub base URL.
 *
 * Collection roots keep their trailing slash (`/scenes/`, `/devices/`, …) to match the
 * OpenAPI contract. FastAPI 307-redirects the slash-less form, and Ktor does not follow
 * that redirect for POST — so a `POST /scenes` would fail where `POST /scenes/` succeeds.
 */
sealed class ApiEndpoint(val path: String) {

    data object Commands : ApiEndpoint("/commands/")
    data class Command(val id: Int) : ApiEndpoint("/commands/$id")
    data class SendCommand(val id: Int) : ApiEndpoint("/commands/$id/send")

    data object Devices : ApiEndpoint("/devices/")
    data class Device(val id: Int) : ApiEndpoint("/devices/$id")
    data class DeviceLayout(val id: Int) : ApiEndpoint("/devices/$id/layout")

    data object BluetoothDevices : ApiEndpoint("/bluetooth/devices")
    data object BluetoothStartAdvert : ApiEndpoint("/bluetooth/start_advertisement")
    data object BluetoothStartPairing : ApiEndpoint("/bluetooth/start_pairing")
    data class BluetoothConnect(val address: String) : ApiEndpoint("/bluetooth/connect/$address")
    data object BluetoothDisconnect : ApiEndpoint("/bluetooth/disconnect")

    data object Images : ApiEndpoint("/images/")
    data class Image(val id: Int) : ApiEndpoint("/images/$id")

    data object Macros : ApiEndpoint("/macros/")
    data class Macro(val id: Int) : ApiEndpoint("/macros/$id")
    data class SendMacro(val id: Int) : ApiEndpoint("/macros/$id/execute")

    data object Scenes : ApiEndpoint("/scenes/")
    data class Scene(val id: Int) : ApiEndpoint("/scenes/$id")
    data class SceneLayout(val id: Int) : ApiEndpoint("/scenes/$id/layout")
    data class StartScene(val id: Int) : ApiEndpoint("/scenes/$id/start")
    data class SetCurrentScene(val id: Int) : ApiEndpoint("/scenes/$id/set_current")
    data class GetKeymapSuggestion(val id: Int) : ApiEndpoint("/scenes/$id/keymap_suggestions")
    data object StopCurrentScene : ApiEndpoint("/scenes/stop")

    data object LayoutComponents : ApiEndpoint("/layout/components")

    data object Info : ApiEndpoint("/info")
    data object SystemModules : ApiEndpoint("/system/modules")

    data object Webhooks : ApiEndpoint("/webhooks/")
    data class Webhook(val id: Int) : ApiEndpoint("/webhooks/$id")
    data object WebhookEvents : ApiEndpoint("/webhooks/events")
    data object WebhookPlaceholders : ApiEndpoint("/webhooks/placeholders")
    data object SystemStatus : ApiEndpoint("/system/status")

    data object WsStatus : ApiEndpoint("/ws/status")
    data object WsCommands : ApiEndpoint("/ws/commands")
    data object WsBtPairing : ApiEndpoint("/ws/bt_pairing")
    data object WsKeyboard : ApiEndpoint("/ws/keyboard")
}
