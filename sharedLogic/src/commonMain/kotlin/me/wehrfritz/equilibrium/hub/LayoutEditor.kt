package me.wehrfritz.equilibrium.hub

import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import me.wehrfritz.equilibrium.api.Layout
import me.wehrfritz.equilibrium.api.LayoutCatalog
import me.wehrfritz.equilibrium.api.LayoutCell
import me.wehrfritz.equilibrium.api.LayoutComponent
import me.wehrfritz.equilibrium.api.LayoutResponse
import me.wehrfritz.equilibrium.api.newCellId
import me.wehrfritz.equilibrium.api.Slot
import me.wehrfritz.equilibrium.api.withCellChanged
import me.wehrfritz.equilibrium.api.withCellMoved
import me.wehrfritz.equilibrium.api.withSlot
import me.wehrfritz.equilibrium.api.withColumns
import me.wehrfritz.equilibrium.api.withComponent
import me.wehrfritz.equilibrium.api.withRows
import me.wehrfritz.equilibrium.api.withNewPage
import me.wehrfritz.equilibrium.api.withoutCell
import me.wehrfritz.equilibrium.api.withoutPage

/**
 * The state behind a device's or scene's layout: the saved layout plus, while editing, a [draft]
 * that is only sent to the hub by [save]. UI-independent so every frontend edits the same way.
 */
class LayoutEditor internal constructor(
    private val fetch: suspend () -> LayoutResponse,
    private val persist: suspend (Layout) -> LayoutResponse,
    private val discard: suspend () -> LayoutResponse,
    private val fetchCatalog: suspend () -> LayoutCatalog,
) {
    private val _saved = MutableStateFlow<LayoutResponse?>(null)
    val saved: StateFlow<LayoutResponse?> = _saved.asStateFlow()

    private val _draft = MutableStateFlow<Layout?>(null)

    /** Non-null exactly while editing. */
    val draft: StateFlow<Layout?> = _draft.asStateFlow()

    private val _selected = MutableStateFlow<String?>(null)

    /** The id of the cell the edit actions apply to, if any. */
    val selected: StateFlow<String?> = _selected.asStateFlow()

    private val _catalog = MutableStateFlow<LayoutCatalog?>(null)
    val catalog: StateFlow<LayoutCatalog?> = _catalog.asStateFlow()

    @Throws(CancellationException::class, Exception::class)
    suspend fun load() {
        _saved.value = fetch()
    }

    @Throws(CancellationException::class, Exception::class)
    suspend fun startEditing() {
        val current = _saved.value ?: return
        if (_catalog.value == null) _catalog.value = fetchCatalog()
        _draft.value = current.layout
    }

    fun cancel() = stopEditing()

    @Throws(CancellationException::class, Exception::class)
    suspend fun save() {
        val layout = _draft.value ?: return
        _saved.value = persist(layout)
        stopEditing()
    }

    /** Discards the saved layout and goes back to the hub's generated default. */
    @Throws(CancellationException::class, Exception::class)
    suspend fun reset() {
        _saved.value = discard()
        stopEditing()
    }

    fun setColumns(pageId: String, columns: Int) {
        val max = _catalog.value?.maxColumns ?: return
        _draft.update { it?.withColumns(pageId, columns, max) }
    }

    fun setRows(pageId: String, rows: Int) {
        val max = _catalog.value?.maxRows ?: return
        _draft.update { it?.withRows(pageId, rows, max) }
    }

    /** Whether another page can be added within the hub's limit. */
    fun canAddPage(): Boolean {
        val max = _catalog.value?.maxPages ?: return false
        return _draft.value?.withNewPage(max) != null
    }

    /** Appends an empty page. False if the hub's page limit is reached. */
    fun addPage(): Boolean {
        val max = _catalog.value?.maxPages ?: return false
        val added = _draft.value?.withNewPage(max) ?: return false
        _draft.value = added
        return true
    }

    /** Removes the page with its components. False if it is the only page. */
    fun removePage(pageId: String): Boolean {
        val layout = _draft.value ?: return false
        val removed = layout.withoutPage(pageId) ?: return false
        _draft.value = removed
        if (removed.pages.none { page -> page.cells.any { it.id == _selected.value } }) _selected.value = null
        return true
    }

    fun select(cellId: String?) {
        _selected.value = cellId
    }

    /** Adds an empty component of [type] to the page and selects it. False if the page has no room for it. */
    fun addComponent(pageId: String, type: String): Boolean {
        val layout = _draft.value ?: return false
        val component = LayoutComponent.default(type) ?: return false
        val size = _catalog.value?.components?.firstOrNull { it.type == type }
        val added = layout.withComponent(pageId, component, size?.minW ?: 1, size?.minH ?: 1) ?: return false
        _draft.value = added
        _selected.value = layout.newCellId(type)
        return true
    }

    /** The draft with the selected component moved by [dx], [dy] (pushing others aside), or null if that doesn't fit. */
    fun movedSelected(dx: Int, dy: Int): Layout? {
        val layout = _draft.value ?: return null
        return layout.withCellMoved(_selected.value ?: return null, dx, dy)
    }

    fun moveSelected(dx: Int, dy: Int) {
        movedSelected(dx, dy)?.let { _draft.value = it }
    }

    /** Whether the selected component can grow (or, with negative values, shrink) while staying valid. */
    fun canResizeSelected(dw: Int, dh: Int): Boolean = resized(dw, dh) != null

    fun resizeSelected(dw: Int, dh: Int) {
        resized(dw, dh)?.let { _draft.value = it }
    }

    /**
     * The draft with the selected component resized by as much of [dw], [dh] as is valid: the combination
     * nearest to the request, so dragging a corner into a neighbour or past a limit stops there. Null without a selection.
     */
    fun resizedSelectedNearest(dw: Int, dh: Int): Layout? {
        val widths = if (dw >= 0) 0..dw else dw..0
        val heights = if (dh >= 0) 0..dh else dh..0
        return widths.flatMap { w -> heights.map { h -> w to h } }
            .sortedBy { (w, h) -> abs(dw - w) + abs(dh - h) }
            .firstNotNullOfOrNull { (w, h) -> resized(w, h) }
    }

    fun resizeSelectedNearest(dw: Int, dh: Int) {
        resizedSelectedNearest(dw, dh)?.let { _draft.value = it }
    }

    private fun resized(dw: Int, dh: Int) = changeSelected { it.copy(w = it.w + dw, h = it.h + dh) }

    private fun changeSelected(change: (LayoutCell) -> LayoutCell): Layout? {
        val layout = _draft.value ?: return null
        val id = _selected.value ?: return null
        val type = layout.pages.flatMap { it.cells }.firstOrNull { it.id == id }?.component?.type ?: return null
        return layout.withCellChanged(id, _catalog.value?.components?.firstOrNull { it.type == type }, change)
    }

    /** Sets (or with null removes) the slot [key] of component [cellId]. */
    fun setSlot(cellId: String, key: String, slot: Slot?) {
        _draft.update { it?.withSlot(cellId, key, slot) }
    }

    fun removeSelected() {
        val id = _selected.value ?: return
        _draft.update { it?.withoutCell(id) }
        _selected.value = null
    }

    private fun stopEditing() {
        _draft.value = null
        _selected.value = null
    }
}
