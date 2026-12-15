package me.wehrfritz.equilibrium.widget

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import me.wehrfritz.equilibrium.api.Slot
import me.wehrfritz.equilibrium.storage.InMemoryKeyValueStore

class WidgetLayoutStoreTest {

    private val volume = Slot(commandId = 7, symbol = "volume_up")

    @Test
    fun hasNoLayoutUntilOneIsSaved() {
        assertNull(WidgetLayoutStore().layout("hub", 1, WidgetSize.Small))
    }

    @Test
    fun savesLayoutsPerHubSceneAndSize() {
        val backing = InMemoryKeyValueStore()
        WidgetLayoutStore(backing).save("hub", 1, WidgetSize.Small, WidgetLayout().with(1, 0, volume))

        val store = WidgetLayoutStore(backing)
        assertEquals(volume, store.layout("hub", 1, WidgetSize.Small)?.slotAt(1, 0))
        assertNull(store.layout("hub", 2, WidgetSize.Small))
        assertNull(store.layout("hub", 1, WidgetSize.Medium))
        assertNull(store.layout("other", 1, WidgetSize.Small))
    }

    @Test
    fun emptyLayoutCountsAsNotConfigured() {
        val store = WidgetLayoutStore()
        store.save("hub", 1, WidgetSize.Small, WidgetLayout().with(0, 0, volume))

        store.save("hub", 1, WidgetSize.Small, WidgetLayout().with(0, 0, volume).with(0, 0, null))

        assertNull(store.layout("hub", 1, WidgetSize.Small))
    }

    @Test
    fun dropsCellsOutsideTheGrid() {
        val store = WidgetLayoutStore()
        val layout = WidgetLayout().with(0, 0, volume).with(2, 0, volume).with(0, 2, volume)

        store.save("hub", 1, WidgetSize.Small, layout)

        assertEquals(1, store.layout("hub", 1, WidgetSize.Small)?.cells?.size)
        assertEquals(2, layout.fittedTo(WidgetSize.Medium).cells.size)
    }

    @Test
    fun settingAPositionAgainReplacesIt() {
        val layout = WidgetLayout().with(0, 0, volume).with(0, 0, Slot(commandId = 8))

        assertEquals(listOf(8), layout.cells.map { it.slot.commandId })
    }
}
