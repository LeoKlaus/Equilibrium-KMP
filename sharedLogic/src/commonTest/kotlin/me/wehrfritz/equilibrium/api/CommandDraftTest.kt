package me.wehrfritz.equilibrium.api

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CommandDraftTest {

    private fun draft() = CommandDraft(deviceId = 7, group = CommandGroupType.VOLUME, button = RemoteButton.VOLUME_UP)
        .apply { type = CommandType.BLUETOOTH }

    @Test
    fun nameFallsBackToTheButton() {
        val d = draft()
        assertEquals("Volume up", d.resolvedName)
        d.name = "  Louder "
        assertEquals("Louder", d.resolvedName)
    }

    @Test
    fun bluetoothKeyUsesItsWireValue() {
        val command = draft().toCommand()

        assertEquals(CommandType.BLUETOOTH, command.type)
        assertEquals("KEY_UP", command.btAction)
        assertNull(command.btMediaAction)
        assertEquals(7, command.deviceId)
        assertEquals(CommandGroupType.VOLUME, command.commandGroup)
        assertEquals(RemoteButton.VOLUME_UP, command.button)
    }

    @Test
    fun bluetoothMediaKeySetsOnlyTheMediaAction() {
        val d = draft().apply { btKeyIsMedia = true; btMediaKey = BluetoothMediaKey.MUTE }
        val command = d.toCommand()

        assertEquals("KEY_MUTE", command.btMediaAction)
        assertNull(command.btAction)
    }

    @Test
    fun customBluetoothKeyNeedsACodeAndIsUppercased() {
        val d = draft().apply { btKey = CommonBluetoothKey.OTHER }
        assertFalse(d.isValid)

        d.btCustomKey = " key_f1 "
        assertTrue(d.isValid)
        assertEquals("KEY_F1", d.toCommand().btAction)
    }

    @Test
    fun aHiddenCustomKeyDoesNotBlockMediaKeys() {
        val d = draft().apply { btKey = CommonBluetoothKey.OTHER; btKeyIsMedia = true }
        assertTrue(d.isValid)
    }

    @Test
    fun networkCommandNeedsAHostAndDropsBlankHeaders() {
        val d = draft().apply { type = CommandType.NETWORK }
        assertFalse(d.isValid)

        d.host = " http://tv.local/volume "
        d.headers = listOf(CustomHeader("X-Key", "1"), CustomHeader("", "orphan"))
        val command = d.toCommand()

        assertEquals("http://tv.local/volume", command.host)
        assertEquals(HttpMethod.GET, command.method)
        assertEquals(mapOf("X-Key" to "1"), command.headers)
    }

    @Test
    fun networkBodyIsOnlySentForMethodsThatHaveOne() {
        val d = draft().apply { type = CommandType.NETWORK; host = "h"; body = "{}" }

        assertNull(d.toCommand().body)
        d.method = HttpMethod.POST
        assertEquals("{}", d.toCommand().body)
        d.method = HttpMethod.DELETE
        assertNull(d.toCommand().body)
    }

    @Test
    fun toggleLightNeedsAnEntityButBrightnessDoesNot() {
        val d = draft().apply { type = CommandType.INTEGRATION }
        assertFalse(d.isValid)

        d.integrationEntity = " light.lamp "
        assertEquals("light.lamp", d.toCommand().integrationEntity)

        d.integrationAction = IntegrationAction.BRIGHTNESS_UP
        d.integrationEntity = ""
        assertTrue(d.isValid)
        assertNull(d.toCommand().integrationEntity)
    }

    @Test
    fun infraredCommandNeedsNoExtraFields() {
        val d = draft().apply { type = CommandType.IR }
        val command = d.toCommand()

        assertTrue(d.isValid)
        assertEquals(CommandType.IR, command.type)
        assertNull(command.btAction)
        assertNull(command.host)
    }

    @Test
    fun scriptCommandsCannotBeBuilt() {
        val d = draft().apply { type = CommandType.SCRIPT }

        assertFalse(d.isValid)
        assertFailsWith<IllegalArgumentException> { d.toCommand() }
    }

    @Test
    fun editingABluetoothCommandRestoresItsKey() {
        val command = Command(
            id = 3, name = "Vol+", button = RemoteButton.VOLUME_UP, type = CommandType.BLUETOOTH,
            commandGroup = CommandGroupType.VOLUME, deviceId = 7, btAction = "KEY_DOWN",
        )

        val d = CommandDraft.from(command)

        assertEquals(CommonBluetoothKey.DOWN, d.btKey)
        assertFalse(d.btKeyIsMedia)
        assertEquals(command, d.toCommand())
    }

    @Test
    fun editingAnUnknownKeyCodeKeepsItAsACustomKey() {
        val command = Command(
            id = 3, name = "F1", button = RemoteButton.OTHER, type = CommandType.BLUETOOTH,
            commandGroup = CommandGroupType.OTHER, deviceId = 7, btAction = "KEY_F1",
        )

        val d = CommandDraft.from(command)

        assertEquals(CommonBluetoothKey.OTHER, d.btKey)
        assertEquals("KEY_F1", d.btCustomKey)
        assertEquals("KEY_F1", d.toCommand().btAction)
    }

    @Test
    fun editingAMediaKeyOrNetworkCommandRoundTrips() {
        val media = Command(
            id = 1, name = "Mute", button = RemoteButton.MUTE, type = CommandType.BLUETOOTH,
            commandGroup = CommandGroupType.VOLUME, deviceId = 7, btMediaAction = "KEY_MUTE",
        )
        val network = Command(
            id = 2, name = "Req", button = RemoteButton.OTHER, type = CommandType.NETWORK,
            commandGroup = CommandGroupType.OTHER, deviceId = 7, host = "http://h", method = HttpMethod.POST,
            body = "{}", headers = mapOf("X" to "1"),
        )
        val integration = Command(
            id = 4, name = "Lamp", button = RemoteButton.OTHER, type = CommandType.INTEGRATION,
            commandGroup = CommandGroupType.OTHER, deviceId = 7, integrationAction = IntegrationAction.TOGGLE_LIGHT,
            integrationEntity = "light.lamp",
        )

        assertEquals(media, CommandDraft.from(media).toCommand())
        assertEquals(network, CommandDraft.from(network).toCommand())
        assertEquals(integration, CommandDraft.from(integration).toCommand())
    }

    @Test
    fun editingKeepsTheDeviceFromTheEmbeddedObjectWhenThereIsNoDeviceId() {
        val command = Command(
            id = 1, name = "x", button = RemoteButton.OTHER, type = CommandType.IR, commandGroup = CommandGroupType.OTHER,
            device = Device(id = 9, name = "TV", type = DeviceType.DISPLAY),
        )

        assertEquals(9, CommandDraft.from(command).deviceId)
    }
}
