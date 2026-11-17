package me.wehrfritz.equilibrium.hub

import kotlinx.coroutines.test.runTest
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
import kotlin.test.assertNull

class LayoutEditorTest {

    private val button = LayoutCell("b", x = 3, y = 2, w = 2, h = 1, component = LayoutComponent.Button(Slot(1)))
    private val initial = Layout(columns = 5, pages = listOf(LayoutPage("p1", rows = 4, cells = listOf(button)), LayoutPage("p2", rows = 2)))
    private val default = Layout(columns = 5, pages = listOf(LayoutPage("default", rows = 1)))
    private val catalog = LayoutCatalog(maxColumns = 8, maxRows = 10, maxPages = 4, components = emptyList())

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

    @Test
    fun resizingChangesOnlyTheDraft() = runTest {
        val editor = editing()

        editor.setColumns(8)
        editor.setRows("p2", 6)

        assertEquals(8, editor.draft.value?.columns)
        assertEquals(listOf(4, 6), editor.draft.value?.pages?.map { it.rows })
        assertEquals(5, editor.saved.value?.layout?.columns)
    }

    @Test
    fun resizingStaysWithinTheCatalogLimitsAndNeverCutsOffCells() = runTest {
        val editor = editing()

        editor.setColumns(99)
        assertEquals(8, editor.draft.value?.columns)
        editor.setColumns(1)
        assertEquals(5, editor.draft.value?.columns)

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
        editor.setColumns(7)

        editor.cancel()

        assertNull(editor.draft.value)
        assertEquals(5, editor.saved.value?.layout?.columns)
        assertEquals(emptyList(), saves)
    }

    @Test
    fun savePersistsTheDraftAndLeavesEditMode() = runTest {
        val editor = editing()
        editor.setColumns(7)

        editor.save()

        assertEquals(7, saves.single().columns)
        assertEquals(7, editor.saved.value?.layout?.columns)
        assertEquals(false, editor.saved.value?.isDefault)
        assertNull(editor.draft.value)
    }

    @Test
    fun resetReplacesTheSavedLayoutWithTheDefaultAndLeavesEditMode() = runTest {
        val editor = editing()
        editor.setColumns(7)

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
}
