package me.wehrfritz.equilibrium.util

import kotlin.test.Test
import kotlin.test.assertEquals

class SpacedStringTest {

    @Test
    fun joinsNonNullParts() {
        assertEquals("Sony WH-1000XM4", spacedString("Sony", "WH-1000XM4"))
        assertEquals("Sony", spacedString("Sony", null))
        assertEquals("WH-1000XM4", spacedString(null, "WH-1000XM4"))
        assertEquals("", spacedString(null, null))
    }

    @Test
    fun skipsBlankParts() {
        assertEquals("A B", spacedString("A", "", "B"))
        assertEquals("A B", listOf("A", null, "B").spacedString())
    }

    @Test
    fun noStraySpacesRegardlessOfPosition() {
        assertEquals("A", spacedString("A", null)) // Swift original left "A "
        assertEquals("A", spacedString(null, "A"))
        assertEquals("Living Room TV Amp", listOf("Living Room", "TV", "Amp").spacedString())
    }
}
