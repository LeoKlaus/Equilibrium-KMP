package me.wehrfritz.equilibrium.ui.layout

import me.wehrfritz.equilibrium.api.SlotSymbols
import kotlin.test.Test
import kotlin.test.assertEquals

class SlotSymbolIconsTest {

    @Test
    fun everyCatalogueSymbolHasAMaterialIcon() {
        assertEquals(emptyList(), SlotSymbols.all.map { it.key }.filter { symbolIcon(it) == null })
    }
}
