package me.wehrfritz.equilibrium.api

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class ApiModelsTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun decodesCommandWithSnakeCaseAndNestedDevice() {
        val src = """
            {
              "id": 7,
              "name": "TV Power",
              "button": "power_toggle",
              "type": "ir",
              "command_group": "colored_buttons",
              "device_id": 3,
              "device": { "name": "Living Room TV", "type": "display" },
              "bt_action": "0x10",
              "integration_action": "toggle_light",
              "headers": { "X-Api-Key": "abc" }
            }
        """.trimIndent()

        val command = json.decodeFromString<Command>(src)

        assertEquals(7, command.id)
        assertEquals(RemoteButton.POWER_TOGGLE, command.button)
        assertEquals(CommandType.IR, command.type)
        assertEquals(CommandGroupType.COLORED_BUTTONS, command.commandGroup)
        assertEquals(3, command.deviceId)
        assertEquals("Living Room TV", command.device?.name)
        assertEquals(DeviceType.DISPLAY, command.device?.type)
        assertEquals("0x10", command.btAction)
        assertEquals(IntegrationAction.TOGGLE_LIGHT, command.integrationAction)
        assertEquals(mapOf("X-Api-Key" to "abc"), command.headers)
    }

    @Test
    fun decodesSceneWithMacroReferences() {
        val src = """
            {
              "id": 1,
              "name": "Movie Night",
              "image_id": 5,
              "bluetooth_address": "AA:BB:CC:DD:EE:FF",
              "device_ids": [1, 2, 3],
              "start_macro_id": 10,
              "macro_ids": [10, 11]
            }
        """.trimIndent()

        val scene = json.decodeFromString<Scene>(src)

        assertEquals("Movie Night", scene.name)
        assertEquals(5, scene.imageId)
        assertEquals("AA:BB:CC:DD:EE:FF", scene.bluetoothAddress)
        assertEquals(listOf(1, 2, 3), scene.deviceIds)
        assertEquals(10, scene.startMacroId)
        assertEquals(listOf(10, 11), scene.macroIds)
    }

    @Test
    fun decodesStatusReport() {
        val src = """
            {
              "current_scene": { "id": 2, "name": "Gaming" },
              "scene_status": "active",
              "devices": { "states": { "1": { "powered": true, "input": 2 }, "4": { "powered": false } } }
            }
        """.trimIndent()

        val report = json.decodeFromString<StatusReport>(src)

        assertEquals("Gaming", report.currentScene?.name)
        assertEquals(SceneStatus.ACTIVE, report.sceneStatus)
        assertEquals(DeviceState(powered = true, input = 2), report.devices?.states?.get(1))
        assertEquals(DeviceState(powered = false, input = null), report.devices?.states?.get(4))
    }

    @Test
    fun coercesMixedValidationErrorLoc() {
        val src = """
            { "detail": [ { "type": "missing", "loc": ["body", 0, "name"], "msg": "field required" } ] }
        """.trimIndent()

        val error = json.decodeFromString<HttpValidationError>(src)

        assertEquals(listOf("body", "0", "name"), error.detail.single().loc)
        assertEquals("field required", error.detail.single().msg)
    }

    @Test
    fun macroDelaysDefaultsToEmpty() {
        val macro = json.decodeFromString<Macro>("""{ "id": 1, "command_ids": [3, 4] }""")

        assertEquals(listOf(3, 4), macro.commandIds)
        assertEquals(emptyList(), macro.delays)
    }

    @Test
    fun commandRoundTripsThroughJson() {
        val original = Command(
            id = 12,
            name = "Volume Up",
            button = RemoteButton.VOLUME_UP,
            type = CommandType.BLUETOOTH,
            commandGroup = CommandGroupType.VOLUME,
            btMediaAction = "vol_up",
        )

        val restored = json.decodeFromString<Command>(json.encodeToString(original))

        assertEquals(original, restored)
    }

    @Test
    fun endpointPathsMatchSwift() {
        assertEquals("/commands/5/send", ApiEndpoint.SendCommand(5).path)
        assertEquals("/scenes/2/keymap_suggestions", ApiEndpoint.GetKeymapSuggestion(2).path)
        assertEquals("/bluetooth/connect/AA:BB", ApiEndpoint.BluetoothConnect("AA:BB").path)
        assertEquals("/scenes/stop", ApiEndpoint.StopCurrentScene.path)
    }
}
