package me.wehrfritz.equilibrium.api

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CommandAssistantTest {

    private val order = commandGroupDisplayOrder

    @Test
    fun startsWithTheFirstGroupsIntro() {
        assertEquals(AssistantStep.Intro(order.first()), AssistantStep.first)
    }

    @Test
    fun introLeadsToItsCommandsAndThenTheNextGroup() {
        val intro = AssistantStep.Intro(order[0])

        assertEquals(AssistantStep.Commands(order[0]), intro.next)
        assertEquals(AssistantStep.Intro(order[1]), intro.next.next)
    }

    @Test
    fun skippingAGroupGoesStraightToTheNextIntro() {
        assertEquals(AssistantStep.Intro(order[1]), AssistantStep.Intro(order[0]).skipped)
    }

    @Test
    fun theLastGroupIsFollowedByDone() {
        val last = order.last()

        assertEquals(AssistantStep.Done, AssistantStep.Intro(last).skipped)
        assertEquals(AssistantStep.Done, AssistantStep.Commands(last).next)
        assertEquals(AssistantStep.Done, AssistantStep.Done.next)
    }

    @Test
    fun goingBackRetracesTheSteps() {
        assertEquals(AssistantStep.Intro(order[1]), AssistantStep.Commands(order[1]).previous)
        assertEquals(AssistantStep.Intro(order[0]), AssistantStep.Intro(order[1]).previous)
        assertEquals(AssistantStep.Intro(order.last()), AssistantStep.Done.previous)
        assertNull(AssistantStep.first.previous)
    }

    @Test
    fun progressCountsGroupsAndEndsWithDone() {
        assertEquals(1 to order.size, AssistantStep.first.progress)
        assertEquals(2 to order.size, AssistantStep.Commands(order[1]).progress)
        assertNull(AssistantStep.Done.progress)
    }

    @Test
    fun everyGroupIsVisitedOnceFromStartToDone() {
        val visited = mutableListOf<CommandGroupType>()
        var step: AssistantStep = AssistantStep.first
        while (step != AssistantStep.Done) {
            if (step is AssistantStep.Intro) visited += step.group
            step = step.skipped
        }

        assertEquals(order, visited)
    }

    @Test
    fun availableButtonsLeaveOutRecordedOnesButKeepOther() {
        val device = Device(
            name = "TV",
            type = DeviceType.DISPLAY,
            commands = listOf(
                Command(name = "Vol+", button = RemoteButton.VOLUME_UP, type = CommandType.BLUETOOTH, commandGroup = CommandGroupType.VOLUME),
                Command(name = "Other", button = RemoteButton.OTHER, type = CommandType.BLUETOOTH, commandGroup = CommandGroupType.OTHER),
            ),
        )

        assertEquals(listOf(RemoteButton.VOLUME_DOWN, RemoteButton.MUTE), device.availableButtons(CommandGroupType.VOLUME))
        assertEquals(true, RemoteButton.OTHER in device.availableButtons(CommandGroupType.OTHER))
        assertEquals(listOf("Vol+"), device.commandsIn(CommandGroupType.VOLUME).map { it.name })
    }
}
