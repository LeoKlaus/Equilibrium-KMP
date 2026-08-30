package me.wehrfritz.equilibrium.api

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CommandGroupTypeDescriptionTextTest {

    @Test
    fun nextTypeWalksDisplayOrderAndCyclesBack() {
        var cur = CommandGroupType.POWER
        val visited = buildList {
            add(cur)
            repeat(CommandGroupType.entries.size) { cur = cur.nextType; add(cur) }
        }
        assertEquals(commandGroupDisplayOrder + CommandGroupType.POWER, visited)
    }

    @Test
    fun nextTypeMatchesSwiftChain() {
        assertEquals(CommandGroupType.VOLUME, CommandGroupType.POWER.nextType)
        assertEquals(CommandGroupType.NUMERIC, CommandGroupType.CHANNEL.nextType)
        assertEquals(CommandGroupType.COLORED_BUTTONS, CommandGroupType.INPUT.nextType)
        assertEquals(CommandGroupType.POWER, CommandGroupType.OTHER.nextType)
    }

    @Test
    fun everyGroupHasNonBlankTrimmedDescription() {
        CommandGroupType.entries.forEach {
            val text = it.descriptionText
            assertTrue(text.isNotBlank(), "no description for $it")
            assertEquals(text.trim(), text, "not trimmed for $it")
        }
    }

    @Test
    fun listedGroupsSpellOutEveryButton() {
        listOf(
            CommandGroupType.POWER, CommandGroupType.VOLUME, CommandGroupType.NAVIGATION,
            CommandGroupType.TRANSPORT, CommandGroupType.CHANNEL,
        ).forEach { group ->
            val lines = group.descriptionText.lines()
            assertEquals(
                group.buttons.map { "- ${it.displayName}" },
                lines.drop(1),
                "description list out of sync for $group",
            )
        }
    }

    @Test
    fun transportListsAllNineButtonsAndNavigationHasHome() {
        val transport = CommandGroupType.TRANSPORT.descriptionText
        assertTrue("- Play/Pause" in transport)
        assertTrue("- Next Track" in transport)
        assertTrue("- Record" in transport)
        assertTrue("- Home" in CommandGroupType.NAVIGATION.descriptionText)
    }

    @Test
    fun unlistedGroupsAreAPlainQuestion() {
        listOf(CommandGroupType.COLORED_BUTTONS, CommandGroupType.NUMERIC, CommandGroupType.INPUT).forEach {
            val text = it.descriptionText
            assertTrue(text.endsWith("?"), "$it should be a question")
            assertFalse("\n- " in text, "$it should not list buttons")
        }
    }

    @Test
    fun descriptionNounReadsGrammatically() {
        assertTrue("any Colored buttons?" in CommandGroupType.COLORED_BUTTONS.descriptionText)
        assertTrue("any Numeric buttons?" in CommandGroupType.NUMERIC.descriptionText)
        assertTrue("any Input buttons?" in CommandGroupType.INPUT.descriptionText)
        assertTrue("any Volume buttons:" in CommandGroupType.VOLUME.descriptionText)
    }
}
