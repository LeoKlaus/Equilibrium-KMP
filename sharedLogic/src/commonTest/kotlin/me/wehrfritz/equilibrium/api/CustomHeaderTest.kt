package me.wehrfritz.equilibrium.api

import kotlin.test.Test
import kotlin.test.assertEquals

class CustomHeaderTest {

    @Test
    fun toHeaderMapCollapsesRows() {
        val rows = listOf(
            CustomHeader("Authorization", "Bearer ABC123"),
            CustomHeader("Content-Type", "application/json"),
        )
        assertEquals(
            mapOf("Authorization" to "Bearer ABC123", "Content-Type" to "application/json"),
            rows.toHeaderMap(),
        )
    }

    @Test
    fun duplicateHeaderNamesKeepLast() {
        assertEquals(
            mapOf("X-Test" to "second"),
            listOf(CustomHeader("X-Test", "first"), CustomHeader("X-Test", "second")).toHeaderMap(),
        )
    }

    @Test
    fun roundTripsThroughMap() {
        val map = mapOf("A" to "1", "B" to "2")
        assertEquals(map, map.toCustomHeaders().toHeaderMap())
    }

    @Test
    fun defaultsAreEmptyStrings() {
        assertEquals(CustomHeader("", ""), CustomHeader())
    }
}
