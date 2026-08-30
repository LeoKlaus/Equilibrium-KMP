package me.wehrfritz.equilibrium.api

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RemoteButtonCategoriesTest {

    @Test
    fun everyRemoteButtonHasADisplayName() {
        RemoteButton.entries.forEach { assertTrue(it.displayName.isNotBlank(), "no name for $it") }
    }

    @Test
    fun groupOrderMatchesSwift() {
        assertEquals(
            listOf(
                CommandGroupType.POWER, CommandGroupType.VOLUME, CommandGroupType.NAVIGATION,
                CommandGroupType.TRANSPORT, CommandGroupType.CHANNEL, CommandGroupType.NUMERIC,
                CommandGroupType.INPUT, CommandGroupType.COLORED_BUTTONS, CommandGroupType.OTHER,
            ),
            commandGroupDisplayOrder,
        )
    }

    @Test
    fun everyGroupHasNameAndButtons() {
        CommandGroupType.entries.forEach {
            assertTrue(it.displayName.isNotBlank(), "no name for $it")
            assertTrue(it.buttons.isNotEmpty(), "no buttons for $it")
        }
    }

    @Test
    fun powerAndNumericGroupsMatchSwift() {
        assertEquals(
            listOf(RemoteButton.POWER_TOGGLE, RemoteButton.POWER_ON, RemoteButton.POWER_OFF),
            CommandGroupType.POWER.buttons,
        )
        assertEquals(10, CommandGroupType.NUMERIC.buttons.size)
        assertEquals(RemoteButton.NUMBER_ZERO, CommandGroupType.NUMERIC.buttons.first())
    }

    @Test
    fun remoteButtonGroupsBundlesEveryGroupInOrder() {
        assertEquals(commandGroupDisplayOrder, remoteButtonGroups.map { it.type })
        assertEquals(CommandGroupType.POWER.buttons, remoteButtonGroups.first().buttons)
    }
}
