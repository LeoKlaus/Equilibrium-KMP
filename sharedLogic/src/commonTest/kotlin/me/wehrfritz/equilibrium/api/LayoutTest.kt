package me.wehrfritz.equilibrium.api

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LayoutTest {

    private val sample = """
        {
          "version": 1,
          "pages": [
            {"id": "page-1", "columns": 5, "rows": 8, "cells": [
              {"id": "input-1", "type": "button", "x": 0, "y": 0, "w": 2, "h": 1,
               "config": {"command_id": 101, "label": "HDMI 1", "icon_id": 4}},
              {"id": "channel", "type": "rocker", "x": 0, "y": 1, "w": 1, "h": 3,
               "config": {"plus": {"command_id": 5}, "minus": {"command_id": 6}}},
              {"id": "dpad", "type": "dpad", "x": 1, "y": 1, "w": 3, "h": 3,
               "config": {"up": {"command_id": 1}, "select": {"command_id": 2}, "top_left": {"command_id": 3}}},
              {"id": "transport", "type": "transport", "x": 0, "y": 4, "w": 5, "h": 1,
               "config": {"buttons": [{"command_id": 7}, {"command_id": 8}, {"command_id": 9}]}},
              {"id": "colors", "type": "colors", "x": 0, "y": 5, "w": 5, "h": 1,
               "config": {"red": {"command_id": 10}, "blue": {"command_id": 11}}}
            ]},
            {"id": "page-2", "columns": 3, "rows": 4, "cells": [
              {"id": "numpad", "type": "numpad", "x": 0, "y": 0, "w": 3, "h": 4,
               "config": {"digits": {"0": {"command_id": 20}, "9": {"command_id": 29}}}}
            ]}
          ]
        }
    """.trimIndent()

    private fun decode(text: String): Layout = equilibriumJson.decodeFromString(text)

    private fun cell(layout: Layout, id: String) = layout.pages.flatMap { it.cells }.single { it.id == id }

    @Test
    fun decodesEveryComponentType() {
        val layout = decode(sample)

        assertEquals(listOf(5, 3), layout.pages.map { it.columns })
        assertEquals(listOf("page-1", "page-2"), layout.pages.map { it.id })
        assertEquals(
            LayoutComponent.Button(Slot(commandId = 101, label = "HDMI 1", iconId = 4)),
            cell(layout, "input-1").component,
        )
        assertEquals(
            LayoutComponent.Dpad(up = Slot(1), select = Slot(2), topLeft = Slot(3)),
            cell(layout, "dpad").component,
        )
        assertEquals(LayoutComponent.Rocker(plus = Slot(5), minus = Slot(6)), cell(layout, "channel").component)
        assertEquals(
            LayoutComponent.Transport(listOf(Slot(7), Slot(8), Slot(9))),
            cell(layout, "transport").component,
        )
        assertEquals(LayoutComponent.Colors(red = Slot(10), blue = Slot(11)), cell(layout, "colors").component)
        assertEquals(
            LayoutComponent.Numpad(mapOf(0 to Slot(20), 9 to Slot(29))),
            cell(layout, "numpad").component,
        )
    }

    @Test
    fun cellGeometryIsDecoded() {
        val dpad = cell(decode(sample), "dpad")

        assertEquals(listOf(1, 1, 3, 3), listOf(dpad.x, dpad.y, dpad.w, dpad.h))
    }

    @Test
    fun encodingProducesTheServersFormat() {
        val encoded = Json.parseToJsonElement(equilibriumJson.encodeToString(Layout.serializer(), decode(sample)))

        assertEquals(Json.parseToJsonElement(sample), encoded)
    }

    @Test
    fun encodingDropsUnsetSlotsAndConfigKeys() {
        val layout = Layout(
            pages = listOf(LayoutPage("p", columns = 5, rows = 3, cells = listOf(LayoutCell("d", 1, 0, 3, 3, LayoutComponent.Dpad(up = Slot(1)))))),
        )

        val text = equilibriumJson.encodeToString(Layout.serializer(), layout)

        assertTrue("\"config\":{\"up\":{\"command_id\":1}}" in text, text)
    }

    @Test
    fun unknownComponentsSurviveARoundTrip() {
        val config = buildJsonObject {
            put("anything", JsonPrimitive("goes"))
        }
        val text = """{"pages":[{"id":"p","columns":5,"rows":2,"cells":[
            {"id":"w","type":"gauge","x":0,"y":0,"w":2,"h":2,"config":{"anything":"goes"}}]}]}"""

        val layout = decode(text)

        assertEquals(LayoutComponent.Unknown("gauge", config), cell(layout, "w").component)
        val again = decode(equilibriumJson.encodeToString(Layout.serializer(), layout))
        assertEquals(layout, again)
    }

    @Test
    fun malformedConfigOfAKnownTypeFallsBackToUnknown() {
        val text = """{"pages":[{"id":"p","columns":5,"rows":3,"cells":[
            {"id":"d","type":"dpad","x":0,"y":0,"w":3,"h":3,"config":{"up":5}}]}]}"""

        val component = cell(decode(text), "d").component

        assertIs<LayoutComponent.Unknown>(component)
        assertEquals("dpad", component.type)
        assertEquals(JsonObject(mapOf("up" to JsonPrimitive(5))), component.config)
    }

    @Test
    fun missingConfigAndVersionUseDefaults() {
        val layout = decode("""{"pages":[{"id":"p","columns":3,"rows":1,"cells":[
            {"id":"b","type":"button","x":0,"y":0,"w":1,"h":1}]}]}""")

        assertEquals(LAYOUT_VERSION, layout.version)
        assertEquals(LayoutComponent.Button(Slot()), cell(layout, "b").component)
    }

    @Test
    fun decodesLayoutResponseAndCatalog() {
        val response = equilibriumJson.decodeFromString<LayoutResponse>(
            """{"is_default":true,"layout":{"version":1,"pages":[{"id":"page-1","columns":5,"rows":1,"cells":[]}]}}""",
        )
        val catalog = equilibriumJson.decodeFromString<LayoutCatalog>(
            """{"max_columns":12,"max_rows":30,"max_pages":8,"components":[
                {"type":"dpad","min_w":3,"min_h":3,"max_w":6,"max_h":6},
                {"type":"button","min_w":1,"min_h":1,"max_w":null,"max_h":null}]}""",
        )

        assertTrue(response.isDefault)
        assertEquals(listOf(5, 1), response.layout.pages.single().let { listOf(it.columns, it.rows) })
        assertEquals(ComponentInfo("dpad", 3, 3, 6, 6), catalog.components[0])
        assertEquals(ComponentInfo("button", 1, 1), catalog.components[1])
        assertEquals(listOf(12, 30, 8), listOf(catalog.maxColumns, catalog.maxRows, catalog.maxPages))
    }

    private fun button(id: String, x: Int, y: Int, w: Int = 1, h: Int = 1) =
        LayoutCell(id, x, y, w, h, LayoutComponent.Button())

    private fun layoutOf(vararg cells: LayoutCell, columns: Int = 4, rows: Int = 3) =
        Layout(pages = listOf(LayoutPage("p", columns, rows, cells.toList())))

    @Test
    fun newCellIdsAreUniqueAcrossPages() {
        val layout = Layout(pages = listOf(
            LayoutPage("a", 2, 1, listOf(button("button-1", 0, 0))),
            LayoutPage("b", 2, 1, listOf(button("button-2", 0, 0))),
        ))

        assertEquals("button-3", layout.newCellId("button"))
        assertEquals("dpad-1", layout.newCellId("dpad"))
    }

    @Test
    fun componentsGoToTheFirstFreeSpotRowByRow() {
        val layout = layoutOf(button("a", 0, 0, w = 2), button("b", 2, 0))

        val added = layout.withComponent("p", LayoutComponent.Button(), w = 1, h = 1)

        val cell = added?.pages?.single()?.cells?.last()
        assertEquals(listOf(3, 0), listOf(cell?.x, cell?.y))
        assertEquals("button-1", cell?.id)
    }

    @Test
    fun largerComponentsSkipSpotsThatAreTooSmall() {
        val layout = layoutOf(button("a", 1, 0), columns = 3, rows = 3)

        val cell = layout.withComponent("p", LayoutComponent.Dpad(), w = 2, h = 2)?.pages?.single()?.cells?.last()

        assertEquals(listOf(0, 1), listOf(cell?.x, cell?.y))
    }

    @Test
    fun componentsThatDontFitAreRejected() {
        val full = layoutOf(button("a", 0, 0, w = 4, h = 3))

        assertNull(full.withComponent("p", LayoutComponent.Button(), 1, 1))
        assertNull(layoutOf().withComponent("p", LayoutComponent.Dpad(), w = 5, h = 1))
        assertNull(layoutOf().withComponent("missing", LayoutComponent.Button(), 1, 1))
    }

    @Test
    fun removingACellLeavesTheOthers() {
        val layout = layoutOf(button("a", 0, 0), button("b", 1, 0))

        assertEquals(listOf("b"), layout.withoutCell("a").pages.single().cells.map { it.id })
    }

    @Test
    fun defaultComponentsExistForEveryKnownTypeOnly() {
        listOf("button", "dpad", "rocker", "transport", "numpad", "colors").forEach {
            assertEquals(it, LayoutComponent.default(it)?.type)
        }
        assertNull(LayoutComponent.default("gauge"))
    }

    @Test
    fun cellsAreAcceptedOnlyInsideThePageWithoutOverlapAndWithinTheSizeLimits() {
        val page = layoutOf(button("a", 0, 0), button("b", 2, 1, w = 2), columns = 4, rows = 3).pages.single()
        val limits = ComponentInfo("button", minW = 1, minH = 1, maxW = 2, maxH = 2)

        assertEquals(true, page.accepts(button("c", 1, 0), limits))
        assertEquals(true, page.accepts(button("a", 0, 0, w = 2), limits)) // may overlap itself
        assertEquals(false, page.accepts(button("c", 0, 0), limits)) // overlaps a
        assertEquals(false, page.accepts(button("c", 3, 1), limits)) // overlaps b
        assertEquals(false, page.accepts(button("c", 3, 0, w = 2), limits)) // sticks out to the right
        assertEquals(false, page.accepts(button("c", 0, 2, h = 2), limits)) // sticks out at the bottom
        assertEquals(false, page.accepts(button("c", -1, 0), limits))
        assertEquals(false, page.accepts(button("c", 1, 0, w = 3), limits)) // wider than allowed
        assertEquals(true, page.accepts(button("c", 1, 0, w = 3), null))
        assertEquals(false, page.accepts(button("c", 1, 0, w = 0), null))
    }

    @Test
    fun changingACellKeepsTheRestAndRejectsInvalidResults() {
        val layout = layoutOf(button("a", 0, 0), button("b", 1, 0))

        val moved = layout.withCellChanged("a", null) { it.copy(y = 1) }

        assertEquals(listOf(1, 0), moved?.pages?.single()?.cells?.map { it.y })
        assertNull(layout.withCellChanged("a", null) { it.copy(x = 1) })
        assertNull(layout.withCellChanged("missing", null) { it })
    }

    @Test
    fun movingACellOntoOthersSendsThemToWhereItCameFrom() {
        val layout = layoutOf(button("a", 0, 0), button("b", 1, 0), button("c", 2, 0), columns = 3, rows = 1)

        val moved = layout.withCellMoved("a", 1, 0)!!.pages.single().cells.associate { it.id to it.x }

        assertEquals(mapOf("a" to 1, "b" to 0, "c" to 2), moved)
    }

    @Test
    fun displacedCellsOfOtherSizesTakeTheNearestFreeSpot() {
        val layout = layoutOf(button("small", 3, 0), button("big", 0, 0, w = 3, h = 3), columns = 4, rows = 3)

        val bigMoved = layout.withCellMoved("big", 1, 0)!!.pages.single().cells.associate { it.id to (it.x to it.y) }
        val smallMoved = layout.withCellMoved("small", -3, 0)!!.pages.single().cells.associate { it.id to (it.x to it.y) }

        assertEquals(mapOf("small" to (0 to 0), "big" to (1 to 0)), bigMoved)
        assertEquals(mapOf("small" to (0 to 0), "big" to (1 to 0)), smallMoved)
    }

    @Test
    fun movingACellFailsWhenItLeavesThePageOrADisplacedOneHasNowhereToGo() {
        val layout = layoutOf(button("a", 0, 0), button("big", 1, 0, w = 2, h = 2), columns = 3, rows = 2)

        assertNull(layout.withCellMoved("a", 1, 0)) // big has no free 2x2 spot left
        assertNull(layout.withCellMoved("a", -1, 0))
        assertNull(layout.withCellMoved("missing", 0, 0))
    }

    @Test
    fun slotsAreReadAndReplacedByKeyForEveryComponentType() {
        val dpad = LayoutComponent.Dpad(up = Slot(1)).withSlot("top_left", Slot(2)).withSlot("up", null)
        assertEquals(LayoutComponent.Dpad(topLeft = Slot(2)), dpad)
        assertEquals(Slot(2), dpad.slot("top_left"))

        assertEquals(LayoutComponent.Button(Slot()), LayoutComponent.Button(Slot(3)).withSlot("slot", null))
        assertEquals(LayoutComponent.Rocker(center = Slot(4)), LayoutComponent.Rocker().withSlot("center", Slot(4)))
        assertEquals(LayoutComponent.Colors(blue = Slot(5)), LayoutComponent.Colors().withSlot("blue", Slot(5)))
        assertEquals(LayoutComponent.Numpad(mapOf(0 to Slot(6))), LayoutComponent.Numpad().withSlot("0", Slot(6)))
        assertEquals(LayoutComponent.Numpad(), LayoutComponent.Numpad(mapOf(0 to Slot(6))).withSlot("0", null))
    }

    @Test
    fun transportSlotsCanBeAppendedReplacedAndRemoved() {
        val transport = LayoutComponent.Transport(listOf(Slot(1), Slot(2)))

        assertEquals(LayoutComponent.Transport(listOf(Slot(1), Slot(2), Slot(3))), transport.withSlot("2", Slot(3)))
        assertEquals(LayoutComponent.Transport(listOf(Slot(1), Slot(9))), transport.withSlot("1", Slot(9)))
        assertEquals(LayoutComponent.Transport(listOf(Slot(2))), transport.withSlot("0", null))
        assertEquals(transport, transport.withSlot("5", Slot(3)))
        assertNull(transport.slot("2"))
    }

    @Test
    fun aLayoutChangesOnlyTheNamedCellsSlot() {
        val layout = Layout(pages = listOf(LayoutPage("p", 2, 1, listOf(LayoutCell("a", 0, 0, 1, 1, LayoutComponent.Button()), LayoutCell("b", 1, 0, 1, 1, LayoutComponent.Button())))))

        val changed = layout.withSlot("b", "slot", Slot(7, label = "Hi"))

        assertEquals(LayoutComponent.Button(), cell(changed, "a").component)
        assertEquals(LayoutComponent.Button(Slot(7, label = "Hi")), cell(changed, "b").component)
    }
}
