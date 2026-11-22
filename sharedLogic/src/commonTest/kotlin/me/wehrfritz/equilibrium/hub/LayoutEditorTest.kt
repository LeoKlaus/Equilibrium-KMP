package me.wehrfritz.equilibrium.hub

import kotlinx.coroutines.test.runTest
import me.wehrfritz.equilibrium.api.ComponentInfo
import me.wehrfritz.equilibrium.api.Layout
import me.wehrfritz.equilibrium.api.LayoutCatalog
import me.wehrfritz.equilibrium.api.LayoutCell
import me.wehrfritz.equilibrium.api.LayoutComponent
import me.wehrfritz.equilibrium.api.LayoutPage
import me.wehrfritz.equilibrium.api.LayoutResponse
import me.wehrfritz.equilibrium.api.Slot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class LayoutEditorTest {

    private val button = LayoutCell("b", x = 3, y = 2, w = 2, h = 1, component = LayoutComponent.Button(Slot(1)))
    private val initial = Layout(pages = listOf(LayoutPage("p1", columns = 5, rows = 4, cells = listOf(button)), LayoutPage("p2", columns = 3, rows = 2)))
    private val default = Layout(pages = listOf(LayoutPage("default", columns = 5, rows = 1)))
    private val catalog = LayoutCatalog(
        maxColumns = 8, maxRows = 10, maxPages = 4,
        components = listOf(ComponentInfo("button", 1, 1), ComponentInfo("dpad", 3, 3, 6, 6)),
    )

    private val saves = mutableListOf<Layout>()
    private var resets = 0
    private var failCatalog = false

    private fun editor() = LayoutEditor(
        fetch = { LayoutResponse(isDefault = true, layout = initial) },
        persist = { saves += it; LayoutResponse(isDefault = false, layout = it) },
        discard = { resets++; LayoutResponse(isDefault = true, layout = default) },
        fetchCatalog = { if (failCatalog) error("no catalog") else catalog },
    )

    private suspend fun editing() = editor().also { it.load(); it.startEditing() }

    @Test
    fun loadingExposesTheSavedLayoutAndNoDraft() = runTest {
        val editor = editor()

        editor.load()

        assertEquals(initial, editor.saved.value?.layout)
        assertNull(editor.draft.value)
    }

    @Test
    fun startEditingCopiesTheSavedLayoutIntoADraftAndLoadsTheCatalog() = runTest {
        val editor = editing()

        assertEquals(initial, editor.draft.value)
        assertEquals(catalog, editor.catalog.value)
    }

    @Test
    fun startEditingBeforeLoadingDoesNothing() = runTest {
        val editor = editor()

        editor.startEditing()

        assertNull(editor.draft.value)
    }

    @Test
    fun editingDoesNotStartWhenTheCatalogCantBeLoaded() = runTest {
        failCatalog = true
        val editor = editor().also { it.load() }

        assertFailsWith<IllegalStateException> { editor.startEditing() }

        assertNull(editor.draft.value)
    }

    private fun Layout.columns() = pages.map { it.columns }

    @Test
    fun resizingChangesOnlyTheDraftAndOnlyThatPage() = runTest {
        val editor = editing()

        editor.setColumns("p2", 6)
        editor.setRows("p2", 6)

        assertEquals(listOf(5, 6), editor.draft.value?.columns())
        assertEquals(listOf(4, 6), editor.draft.value?.pages?.map { it.rows })
        assertEquals(listOf(5, 3), editor.saved.value?.layout?.columns())
    }

    @Test
    fun resizingStaysWithinTheCatalogLimitsAndNeverCutsOffCells() = runTest {
        val editor = editing()

        editor.setColumns("p1", 99)
        assertEquals(8, editor.draft.value?.pages?.first()?.columns)
        editor.setColumns("p1", 1)
        assertEquals(5, editor.draft.value?.pages?.first()?.columns)
        editor.setColumns("p2", 0)
        assertEquals(1, editor.draft.value?.pages?.last()?.columns)

        editor.setRows("p1", 99)
        assertEquals(10, editor.draft.value?.pages?.first()?.rows)
        editor.setRows("p1", 0)
        assertEquals(3, editor.draft.value?.pages?.first()?.rows)
        editor.setRows("p2", 0)
        assertEquals(1, editor.draft.value?.pages?.last()?.rows)
    }

    @Test
    fun cancelDiscardsTheDraft() = runTest {
        val editor = editing()
        editor.setColumns("p1", 7)

        editor.cancel()

        assertNull(editor.draft.value)
        assertEquals(listOf(5, 3), editor.saved.value?.layout?.columns())
        assertEquals(emptyList(), saves)
    }

    @Test
    fun savePersistsTheDraftAndLeavesEditMode() = runTest {
        val editor = editing()
        editor.setColumns("p1", 7)

        editor.save()

        assertEquals(listOf(7, 3), saves.single().columns())
        assertEquals(listOf(7, 3), editor.saved.value?.layout?.columns())
        assertEquals(false, editor.saved.value?.isDefault)
        assertNull(editor.draft.value)
    }

    @Test
    fun resetReplacesTheSavedLayoutWithTheDefaultAndLeavesEditMode() = runTest {
        val editor = editing()
        editor.setColumns("p1", 7)

        editor.reset()

        assertEquals(1, resets)
        assertEquals(default, editor.saved.value?.layout)
        assertEquals(true, editor.saved.value?.isDefault)
        assertNull(editor.draft.value)
    }

    @Test
    fun savingWithoutADraftDoesNothing() = runTest {
        val editor = editor().also { it.load() }

        editor.save()

        assertEquals(emptyList(), saves)
    }

    @Test
    fun addingAComponentPlacesItAtMinimumSizeAndSelectsIt() = runTest {
        val editor = editing()

        assertEquals(true, editor.addComponent("p1", "dpad"))

        val cell = editor.draft.value?.pages?.first()?.cells?.last()
        assertEquals(listOf("dpad-1", 3, 3), listOf(cell?.id, cell?.w, cell?.h))
        assertEquals("dpad-1", editor.selected.value)
        assertEquals(initial, editor.saved.value?.layout)
    }

    @Test
    fun componentsThatDontFitOrAreUnknownAreNotAdded() = runTest {
        val editor = editing()

        assertEquals(false, editor.addComponent("p2", "dpad"))
        assertEquals(false, editor.addComponent("p1", "gauge"))

        assertEquals(initial, editor.draft.value)
        assertNull(editor.selected.value)
    }

    @Test
    fun removingDeletesTheSelectedCellOnly() = runTest {
        val editor = editing()

        editor.removeSelected()
        assertEquals(initial, editor.draft.value)

        editor.select("b")
        editor.removeSelected()

        assertEquals(emptyList(), editor.draft.value?.pages?.first()?.cells)
        assertNull(editor.selected.value)
    }

    @Test
    fun leavingEditModeClearsTheSelection() = runTest {
        val editor = editing()
        editor.select("b")

        editor.cancel()

        assertNull(editor.selected.value)
    }

    @Test
    fun theSelectedComponentCanBeMovedWhereItFits() = runTest {
        val editor = editing()
        editor.select("b") // x=3, y=2, 2x1 on a 5x4 page

        assertNotNull(editor.movedSelected(-1, 0))
        assertNull(editor.movedSelected(1, 0)) // would stick out to the right
        assertNull(editor.movedSelected(0, 2)) // would leave the page

        editor.moveSelected(-3, -2)
        editor.moveSelected(-1, 0) // ignored

        assertEquals(listOf(0, 0), editor.draft.value?.pages?.first()?.cells?.single()?.let { listOf(it.x, it.y) })
    }

    @Test
    fun theSelectedComponentCanBeResizedWithinItsLimitsAndTheGrid() = runTest {
        val editor = editing()
        editor.addComponent("p1", "dpad") // lands at 0,0 with its minimum size of 3x3

        assertEquals(false, editor.canResizeSelected(-1, 0)) // below the minimum
        assertEquals(false, editor.canResizeSelected(1, 0)) // would overlap the button at x=3, y=2
        assertEquals(true, editor.canResizeSelected(0, 1))

        editor.resizeSelected(0, 1)

        assertEquals(listOf(3, 4), editor.draft.value?.pages?.first()?.cells?.last()?.let { listOf(it.w, it.h) })

        editor.select("b") // x=3, w=2 already touches the right edge of the 5-column page
        assertEquals(false, editor.canResizeSelected(1, 0))
        assertEquals(true, editor.canResizeSelected(-1, 0))
    }

    @Test
    fun movingOrResizingWithoutASelectionDoesNothing() = runTest {
        val editor = editing()

        editor.moveSelected(-1, 0)
        editor.resizeSelected(1, 0)

        assertEquals(initial, editor.draft.value)
        assertNull(editor.movedSelected(0, 0))
    }

    @Test
    fun pagesCanBeAddedUpToTheHubsLimitAndCopyTheLastGridSize() = runTest {
        val editor = editing() // 2 pages, limit 4

        assertEquals(true, editor.addPage())
        assertEquals(true, editor.addPage())
        assertEquals(false, editor.canAddPage())
        assertEquals(false, editor.addPage())

        val pages = editor.draft.value!!.pages
        assertEquals(4, pages.size)
        assertEquals(listOf(3, 2), pages[2].let { listOf(it.columns, it.rows) })
        assertEquals(4, pages.map { it.id }.toSet().size)
        assertEquals(emptyList(), pages[3].cells)
    }

    @Test
    fun removingAPageDropsItsComponentsAndSelection() = runTest {
        val editor = editing()
        editor.select("b")

        assertEquals(true, editor.removePage("p1"))

        assertEquals(listOf("p2"), editor.draft.value?.pages?.map { it.id })
        assertNull(editor.selected.value)
        assertEquals(false, editor.removePage("p2")) // the last page stays
        assertEquals(false, editor.removePage("nope"))
    }

    @Test
    fun removingAnotherPageKeepsTheSelection() = runTest {
        val editor = editing()
        editor.select("b")

        editor.removePage("p2")

        assertEquals("b", editor.selected.value)
    }

    private val withRows = Layout(
        pages = listOf(
            LayoutPage(
                "p1", columns = 6, rows = 6,
                cells = listOf(
                    LayoutCell("t", 0, 0, 3, 1, LayoutComponent.Transport(listOf(Slot(1), Slot(2), Slot(3)))),
                    LayoutCell("r", 4, 0, 1, 2, LayoutComponent.Rocker(plus = Slot(1), minus = Slot(2))),
                ),
            ),
        ),
    )

    private suspend fun editingRows() = LayoutEditor(
        fetch = { LayoutResponse(isDefault = false, layout = withRows) },
        persist = { LayoutResponse(isDefault = false, layout = it) },
        discard = { LayoutResponse(isDefault = true, layout = default) },
        fetchCatalog = { catalog },
    ).also { it.load(); it.startEditing() }

    @Test
    fun aTransportCannotShrinkBelowItsButtons() = runTest {
        val editor = editingRows()
        editor.select("t")

        assertEquals(false, editor.canResizeSelected(-1, 0)) // 2x1 holds only 2 of 3
        assertEquals(true, editor.canResizeSelected(0, 1))
    }

    @Test
    fun aTransportTakesNoMoreButtonsThanItsSize() = runTest {
        val editor = editingRows()

        editor.setSlot("t", "3", Slot(4)) // 3x1 is full
        assertEquals(3, (editor.draft.value!!.pages[0].cells[0].component as LayoutComponent.Transport).buttons.size)

        editor.select("t")
        editor.resizeSelected(0, 1)
        editor.setSlot("t", "3", Slot(4))
        assertEquals(4, (editor.draft.value!!.pages[0].cells[0].component as LayoutComponent.Transport).buttons.size)

        editor.setSlot("t", "0", Slot(9)) // replacing is always fine
        editor.setSlot("t", "0", null)
        assertEquals(3, (editor.draft.value!!.pages[0].cells[0].component as LayoutComponent.Transport).buttons.size)
    }

    @Test
    fun aRockerNeedsOneRowPerControl() = runTest {
        val editor = editingRows()

        editor.setSlot("r", "center", Slot(3)) // 2 rows hold only plus and minus
        assertNull((editor.draft.value!!.pages[0].cells[1].component as LayoutComponent.Rocker).center)

        editor.select("r")
        editor.resizeSelected(0, 1)
        editor.setSlot("r", "center", Slot(3))
        assertNotNull((editor.draft.value!!.pages[0].cells[1].component as LayoutComponent.Rocker).center)

        assertEquals(false, editor.canResizeSelected(0, -1)) // 3 controls need 3 rows
    }

    @Test
    fun resizingByDraggingStopsAtTheNearestValidSize() = runTest {
        val editor = editing()
        editor.addComponent("p1", "dpad") // 3x3 at 0,0; the button sits at x=3, y=2
        val dpad = editor.selected.value!!

        fun size(layout: Layout?) = layout?.pages?.first()?.cells?.first { it.id == dpad }?.let { it.w to it.h }

        assertEquals(3 to 4, size(editor.resizedSelectedNearest(3, 2))) // width blocked by the button, height stops at the page edge
        assertEquals(3 to 3, size(editor.resizedSelectedNearest(-2, -2))) // at its minimum
        assertEquals(3 to 4, size(editor.resizedSelectedNearest(0, 1)))

        editor.resizeSelectedNearest(1, 1)

        assertEquals(3 to 4, editor.draft.value?.pages?.first()?.cells?.last()?.let { it.w to it.h })
    }
}
