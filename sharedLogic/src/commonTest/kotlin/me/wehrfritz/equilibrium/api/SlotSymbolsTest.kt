package me.wehrfritz.equilibrium.api

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SlotSymbolsTest {

    @Test
    fun keysAreUnique() {
        assertEquals(SlotSymbols.all.size, SlotSymbols.all.map { it.key }.toSet().size)
    }

    @Test
    fun findsBySymbolKey() {
        assertEquals("play.fill", SlotSymbols.find("play")?.sfSymbol)
        assertEquals(null, SlotSymbols.find("nope"))
        assertEquals(null, SlotSymbols.find(null))
    }

    @Test
    fun matchesEveryTermAgainstLabelKeyAndKeywords() {
        val volume = assertNotNull(SlotSymbols.find("volume_up"))
        assertTrue(volume.matches("vol"))
        assertTrue(volume.matches("louder up"))
        assertTrue(!volume.matches("louder down"))
        assertTrue(volume.matches("  "))
    }
}
