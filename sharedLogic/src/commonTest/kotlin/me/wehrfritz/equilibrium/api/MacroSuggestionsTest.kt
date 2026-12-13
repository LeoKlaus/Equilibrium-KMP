package me.wehrfritz.equilibrium.api

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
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

    @Test
    fun macroKeepsAllCommandsAndOneDelayLess() {
        val tv = device("TV", power(RemoteButton.POWER_ON), input("HDMI 1"))
        val steps = suggestStartMacro(listOf(tv))

        val macro = steps.toMacro("Start")!!

        assertEquals("Start", macro.name)
        assertEquals<List<Int?>?>(steps.map { it.command.id }, macro.commandIds)
        assertEquals(listOf(POWER_DELAY_MS), macro.delays)
    }

    @Test
    fun noStepsMakeNoMacro() {
        assertNull(emptyList<MacroStepSuggestion>().toMacro("Start"))
    }

    @Test
    fun sceneUpdateCarriesOverEverythingTheHubWouldClear() {
        val tv = device("TV")
        val scene = Scene(
            id = 3, name = "Movie", image = UserImage(id = 7, filename = "x.png", path = "/x.png"), symbol = "tv", bluetoothAddress = "AA",
            keymap = "km", devices = listOf(tv), stopMacroId = 9,
        )

        val update = scene.forUpdate(startMacroId = 5)

        assertEquals(
            Scene(
                id = 3, name = "Movie", imageId = 7, symbol = "tv", bluetoothAddress = "AA", keymap = "km",
                deviceIds = listOf(tv.id!!), startMacroId = 5, stopMacroId = 9,
            ),
            update,
        )
    }
}
