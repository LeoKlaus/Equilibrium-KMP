package me.wehrfritz.equilibrium.api

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class RemoteButtonSymbolsTest {

    @Test
    fun everySymbolKeyExistsInTheCatalogue() {
        RemoteButton.entries.mapNotNull { it.symbolKey }.forEach { key ->
            assertNotNull(SlotSymbols.find(key), "no catalogue symbol '$key'")
        }
    }

    @Test
    fun everyButtonHasAnIconOneWayOrAnother() {
        val colors = setOf(RemoteButton.GREEN, RemoteButton.RED, RemoteButton.BLUE, RemoteButton.YELLOW)

        RemoteButton.entries.filter { it.symbolKey == null }.forEach { button ->
            assert(button in colors || button.digit != null) { "$button has no icon" }
        }
    }

    @Test
    fun digitsMatchTheirButtons() {
        assertEquals((0..9).toList(), commandGroupDisplayOrder.flatMap { it.buttons }.mapNotNull { it.digit }.sorted())
        assertNull(RemoteButton.PLAY.digit)
    }
}
