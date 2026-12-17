package me.wehrfritz.equilibrium.api

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class UserImage(
    val id: Int? = null,
    val filename: String,
    val path: String,
)

@Serializable
data class ServerInfo(
    val version: String,
)

@Serializable
data class Command(
    val id: Int? = null,
    val name: String,
    val button: RemoteButton,
    val type: CommandType,
    @SerialName("command_group") val commandGroup: CommandGroupType,
    @SerialName("device_id") val deviceId: Int? = null,
    val device: Device? = null,
    val host: String? = null,
    val method: HttpMethod? = null,
    val body: String? = null,
    val headers: Map<String, String>? = null,
    @SerialName("bt_action") val btAction: String? = null,
    @SerialName("bt_media_action") val btMediaAction: String? = null,
    val macros: List<Macro>? = null,
    @SerialName("integration_action") val integrationAction: IntegrationAction? = null,
    @SerialName("integration_entity") val integrationEntity: String? = null,
)

@Serializable
data class Device(
    val id: Int? = null,
    val name: String,
    val manufacturer: String? = null,
    val model: String? = null,
    val type: DeviceType,
    @SerialName("bluetooth_address") val bluetoothAddress: String? = null,
    val image: UserImage? = null,
    @SerialName("image_id") val imageId: Int? = null,
    val symbol: String? = null,
    val commands: List<Command>? = null,
    val scenes: List<Scene>? = null,
    val macros: List<Macro>? = null,
)

@Serializable
data class Scene(
    val id: Int? = null,
    val name: String? = null,
    val image: UserImage? = null,
    @SerialName("image_id") val imageId: Int? = null,
    val symbol: String? = null,
    @SerialName("bluetooth_address") val bluetoothAddress: String? = null,
    val keymap: String? = null,
    val devices: List<Device>? = null,
    @SerialName("device_ids") val deviceIds: List<Int>? = null,
    @SerialName("start_macro") val startMacro: Macro? = null,
    @SerialName("start_macro_id") val startMacroId: Int? = null,
    @SerialName("stop_macro") val stopMacro: Macro? = null,
    @SerialName("stop_macro_id") val stopMacroId: Int? = null,
    val macros: List<Macro>? = null,
    @SerialName("macro_ids") val macroIds: List<Int>? = null,
)

@Serializable
data class Macro(
    val id: Int? = null,
    val name: String? = null,
    val commands: List<Command>? = null,
    @SerialName("command_ids") val commandIds: List<Int>? = null,
    val delays: List<Int> = emptyList(),
    val scenes: List<Scene>? = null,
    val devices: List<Device>? = null,
)

@Serializable
data class BleDevice(
    val name: String,
    val address: String,
    val connected: Boolean,
    val paired: Boolean,
) {
    val id: String get() = address
}

@Serializable
data class BleDeviceResponse(
    val devices: List<BleDevice>,
)

@Serializable
data class BleSuccessResponse(
    val success: Boolean,
)

@Serializable
data class DeviceState(
    val powered: Boolean,
    val input: Int? = null,
)

@Serializable
data class DeviceStates(
    val states: Map<Int, DeviceState> = emptyMap(),
)

@Serializable
data class StatusReport(
    @SerialName("current_scene") val currentScene: Scene? = null,
    @SerialName("scene_status") val sceneStatus: SceneStatus? = null,
    val devices: DeviceStates? = null,
)

@Serializable
data class HttpValidationError(
    val detail: List<ValidationError>,
)

@Serializable
data class ValidationError(
    val type: String,
    @Serializable(with = StringListFromScalarsSerializer::class)
    val loc: List<String>,
    val msg: String,
)

internal object StringListFromScalarsSerializer : KSerializer<List<String>> {
    private val delegate = ListSerializer(String.serializer())
    override val descriptor: SerialDescriptor = delegate.descriptor

    override fun serialize(encoder: Encoder, value: List<String>) =
        encoder.encodeSerializableValue(delegate, value)

    override fun deserialize(decoder: Decoder): List<String> {
        val json = decoder as? JsonDecoder
            ?: error("StringListFromScalarsSerializer supports JSON input only")
        return json.decodeJsonElement().jsonArray.map { it.jsonPrimitive.content }
    }
}


@Serializable
data class ModuleInfo(
    val name: String,
    val capabilities: List<String> = emptyList(),
    val endpoints: Map<String, String> = emptyMap(),
)

@Serializable
data class ModulesManifest(val modules: List<ModuleInfo> = emptyList())

@Serializable
enum class WebhookBodyFormat {
    @SerialName("json") JSON,
    @SerialName("text") TEXT,
}

@Serializable
data class Webhook(
    val id: Int? = null,
    val name: String,
    val url: String,
    val method: HttpMethod = HttpMethod.POST,
    val headers: Map<String, String>? = null,
    @SerialName("body_template") val bodyTemplate: String? = null,
    @SerialName("body_format") val bodyFormat: WebhookBodyFormat = WebhookBodyFormat.JSON,
    val events: List<String> = emptyList(),
    @SerialName("scene_ids") val sceneIds: List<Int> = emptyList(),
    val enabled: Boolean = true,
)

@Serializable
data class WebhookPlaceholder(val name: String, val description: String)
