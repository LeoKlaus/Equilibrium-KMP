package me.wehrfritz.equilibrium.api

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DeviceExtensionsTest {

    private fun cmd(id: Int, button: RemoteButton) = Command(
        id = id, name = "c$id", button = button, type = CommandType.IR, commandGroup = CommandGroupType.POWER,
    )

    @Test
    fun powerCommandsPreferExplicitOverToggle() {
        val d = Device(
            name = "TV", type = DeviceType.DISPLAY,
            commands = listOf(cmd(1, RemoteButton.POWER_TOGGLE), cmd(2, RemoteButton.POWER_ON)),
        )
        assertEquals(2, d.powerOnCommandId)
        assertEquals(1, d.powerOffCommandId)
    }

    @Test
    fun noPowerCommandsYieldsNull() {
        assertNull(Device(name = "x", type = DeviceType.OTHER).powerOnCommandId)
    }

    @Test
    fun subtitleSkipsMissingParts() {
        assertEquals("Samsung", Device(name = "x", type = DeviceType.OTHER, manufacturer = "Samsung").subtitle)
        assertEquals("A B", Device(name = "x", type = DeviceType.OTHER, manufacturer = "A", model = "B").subtitle)
    }
}
