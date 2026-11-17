package me.wehrfritz.equilibrium.hub

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import me.wehrfritz.equilibrium.api.Layout
import me.wehrfritz.equilibrium.api.LayoutCatalog
import me.wehrfritz.equilibrium.api.LayoutResponse
import me.wehrfritz.equilibrium.api.withColumns
import me.wehrfritz.equilibrium.api.withRows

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

    fun cancel() {
        _draft.value = null
    }

    @Throws(CancellationException::class, Exception::class)
    suspend fun save() {
        val layout = _draft.value ?: return
        _saved.value = persist(layout)
        _draft.value = null
    }

    /** Discards the saved layout and goes back to the hub's generated default. */
    @Throws(CancellationException::class, Exception::class)
    suspend fun reset() {
        _saved.value = discard()
        _draft.value = null
    }

    fun setColumns(columns: Int) {
        val max = _catalog.value?.maxColumns ?: return
        _draft.update { it?.withColumns(columns, max) }
    }

    fun setRows(pageId: String, rows: Int) {
        val max = _catalog.value?.maxRows ?: return
        _draft.update { it?.withRows(pageId, rows, max) }
    }
}
