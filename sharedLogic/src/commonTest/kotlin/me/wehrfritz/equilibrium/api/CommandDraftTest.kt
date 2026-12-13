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
}
