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
    fun stopMacroPowersOffInReverseOrderAndSkipsInputs() {
        val tv = device("TV", power(RemoteButton.POWER_ON), power(RemoteButton.POWER_OFF), input("HDMI 1"))
        val box = device("Box", power(RemoteButton.POWER_TOGGLE))
        val receiver = device("Receiver", power(RemoteButton.POWER_ON))

        val steps = suggestStopMacro(listOf(tv, box, receiver))

        assertEquals(listOf("Box", "TV"), steps.map { it.device.name })
        assertEquals(listOf(RemoteButton.POWER_TOGGLE, RemoteButton.POWER_OFF), steps.map { it.command.button })
        assertEquals(listOf(true, false), steps.map { it.isToggle })
        assertEquals(listOf(POWER_OFF_DELAY_MS, POWER_OFF_DELAY_MS), steps.map { it.delayMs })
    }

    @Test
    fun addedStopStepsWaitBriefly() {
        val off = power(RemoteButton.POWER_OFF)
        val tv = device("TV", off, input("HDMI 1"))

        assertEquals(POWER_OFF_DELAY_MS, suggestStopStep(tv, off).delayMs)
        assertEquals(POWER_DELAY_MS, suggestStep(tv, off).delayMs)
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
                macroIds = emptyList(),
            ),
            update,
        )
    }

    @Test
    fun attachableMacrosLeaveOutStartStopAndAttached() {
        val macros = (1..5).map { Macro(id = it, name = "M$it") } + Macro(name = "Unsaved")
        val scene = Scene(name = "S", startMacroId = 1, stopMacro = macros[1], macros = listOf(macros[2]))

        assertEquals(listOf(4, 5), macros.attachableTo(scene).map { it.id })
    }

    @Test
    fun attachingSendsTheMacroIdsAndKeepsStartAndStop() {
        val scene = Scene(id = 3, name = "S", startMacroId = 1, stopMacroId = 2, deviceIds = listOf(8))

        val update = scene.forAttaching(listOf(4, 5))

        assertEquals(listOf(4, 5), update.macroIds)
        assertEquals(1, update.startMacroId)
        assertEquals(2, update.stopMacroId)
    }

    @Test
    fun devicesWithSeveralInputsNeedAChoice() {
        val tv = device("TV", input("HDMI 1"), input("HDMI 2"))
        val box = device("Box", input("Only"))

        assertEquals(listOf(tv), listOf(tv, box).withInputChoice())
    }

    @Test
    fun choosingAnInputAddsReplacesAndRemovesItsStep() {
        val hdmi1 = input("HDMI 1")
        val hdmi2 = input("HDMI 2")
        val tv = device("TV", power(RemoteButton.POWER_ON), hdmi1, hdmi2)
        val steps = suggestStartMacro(listOf(tv))

        val added = steps.withInput(tv, hdmi1)
        assertEquals(hdmi1, added.inputOf(tv))
        assertEquals(INPUT_DELAY_MS, added.last().delayMs)

        val replaced = added.withInput(tv, hdmi2).also { assertEquals(2, it.size) }
        assertEquals(hdmi2, replaced.inputOf(tv))

        assertNull(replaced.withInput(tv, null).inputOf(tv))
        assertEquals(1, replaced.withInput(tv, null).size)
    }

    @Test
    fun replacingAnInputKeepsItsDelay() {
        val hdmi1 = input("HDMI 1")
        val hdmi2 = input("HDMI 2")
        val tv = device("TV", hdmi1, hdmi2)
        val steps = listOf(suggestStep(tv, hdmi1).copy(delayMs = 2500))

        assertEquals(2500, steps.withInput(tv, hdmi2).single().delayMs)
    }

    @Test
    fun newStepsWaitLongerAfterPower() {
        val tv = device("TV", power(RemoteButton.POWER_TOGGLE))

        val step = suggestStep(tv, tv.commands!!.single())

        assertEquals(POWER_DELAY_MS, step.delayMs)
        assertTrue(step.isToggle)
    }
}
