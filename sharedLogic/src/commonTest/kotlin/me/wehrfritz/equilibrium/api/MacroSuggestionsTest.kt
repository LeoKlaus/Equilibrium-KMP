package me.wehrfritz.equilibrium.api

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MacroSuggestionsTest {

    private var nextId = 1

    private fun command(button: RemoteButton, group: CommandGroupType, name: String = button.name) =
        Command(id = nextId++, name = name, button = button, type = CommandType.IR, commandGroup = group)

    private fun device(name: String, vararg commands: Command) =
        Device(id = nextId++, name = name, type = DeviceType.DISPLAY, commands = commands.toList())

    private fun power(button: RemoteButton) = command(button, CommandGroupType.POWER)

    private fun input(name: String) = command(RemoteButton.OTHER, CommandGroupType.INPUT, name)

    @Test
    fun powersOnWithPowerOnAndFallsBackToToggle() {
        val tv = device("TV", power(RemoteButton.POWER_TOGGLE), power(RemoteButton.POWER_ON))
        val box = device("Box", power(RemoteButton.POWER_TOGGLE))

        val steps = suggestStartMacro(listOf(tv, box))

        assertEquals(listOf(RemoteButton.POWER_ON, RemoteButton.POWER_TOGGLE), steps.map { it.command.button })
        assertEquals(listOf(false, true), steps.map { it.isToggle })
    }

    @Test
    fun powersEveryDeviceOnBeforeSwitchingInputs() {
        val tv = device("TV", power(RemoteButton.POWER_ON), input("HDMI 1"))
        val receiver = device("Receiver", power(RemoteButton.POWER_ON))

        val steps = suggestStartMacro(listOf(tv, receiver))

        assertEquals(listOf("TV", "Receiver", "TV"), steps.map { it.device.name })
        assertEquals(listOf(POWER_DELAY_MS, POWER_DELAY_MS, INPUT_DELAY_MS), steps.map { it.delayMs })
    }

    @Test
    fun onlyASingleInputIsSuggested() {
        val tv = device("TV", power(RemoteButton.POWER_ON), input("HDMI 1"), input("HDMI 2"))

        assertEquals(listOf(RemoteButton.POWER_ON), suggestStartMacro(listOf(tv)).map { it.command.button })
    }

    @Test
    fun devicesWithoutCommandsAreLeftOut() {
        assertTrue(suggestStartMacro(listOf(device("Empty"), Device(name = "None", type = DeviceType.DISPLAY))).isEmpty())
        assertFalse(suggestStartMacro(listOf(device("TV", power(RemoteButton.POWER_ON)))).single().isToggle)
    }
}
