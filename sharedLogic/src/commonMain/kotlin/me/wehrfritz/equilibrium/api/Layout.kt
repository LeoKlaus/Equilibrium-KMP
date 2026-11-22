package me.wehrfritz.equilibrium.api

import kotlin.math.abs
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

const val LAYOUT_VERSION = 1

/** A grid of pages the hub stores per device and per scene; see the server's `api/models/layout.py`. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class Layout(
    @EncodeDefault val version: Int = LAYOUT_VERSION,
    val pages: List<LayoutPage>,
)

@Serializable
data class LayoutPage(
    val id: String,
    val columns: Int,
    val rows: Int,
    val cells: List<LayoutCell> = emptyList(),
)

@Serializable(with = LayoutCellSerializer::class)
data class LayoutCell(
    val id: String,
    val x: Int,
    val y: Int,
    val w: Int,
    val h: Int,
    val component: LayoutComponent,
)

/** The smallest column count that still contains every cell of the page. */
val LayoutPage.minColumns: Int
    get() = maxOf(1, cells.maxOfOrNull { it.x + it.w } ?: 0)

/** The smallest row count that still contains every cell of the page. */
val LayoutPage.minRows: Int
    get() = maxOf(1, cells.maxOfOrNull { it.y + it.h } ?: 0)

/** Resizes a page's grid, never cutting off a cell and never beyond [max]. */
fun Layout.withColumns(pageId: String, columns: Int, max: Int): Layout =
    copy(pages = pages.map { if (it.id == pageId) it.copy(columns = columns.coerceIn(it.minColumns, max)) else it })

fun Layout.withRows(pageId: String, rows: Int, max: Int): Layout =
    copy(pages = pages.map { if (it.id == pageId) it.copy(rows = rows.coerceIn(it.minRows, max)) else it })

/** Appends an empty page with the grid size of the last one, or null if the layout already has [max] pages. */
fun Layout.withNewPage(max: Int): Layout? {
    if (pages.size >= max) return null
    val used = pages.map { it.id }.toSet()
    val id = generateSequence(pages.size + 1) { it + 1 }.map { "page-$it" }.first { it !in used }
    val last = pages.last()
    return copy(pages = pages + LayoutPage(id, last.columns, last.rows))
}

/** Drops the page and its cells, or returns null if it is unknown or the only page. */
fun Layout.withoutPage(pageId: String): Layout? =
    if (pages.size < 2 || pages.none { it.id == pageId }) null else copy(pages = pages.filterNot { it.id == pageId })

/** An id for a new cell of [type] that no cell in the layout uses yet. */
fun Layout.newCellId(type: String): String {
    val used = pages.flatMap { page -> page.cells.map { it.id } }.toSet()
    return generateSequence(1) { it + 1 }.map { "$type-$it" }.first { it !in used }
}

/** Whether [cell] lies inside the page, overlaps no other cell and respects the component's size [limits]. */
fun LayoutPage.accepts(cell: LayoutCell, limits: ComponentInfo?): Boolean {
    val sizeOk = limits == null || (
        cell.w >= limits.minW && cell.h >= limits.minH &&
            (limits.maxW == null || cell.w <= limits.maxW) && (limits.maxH == null || cell.h <= limits.maxH)
        )
    return sizeOk && cell.x >= 0 && cell.y >= 0 && cell.w >= 1 && cell.h >= 1 &&
        cell.x + cell.w <= columns && cell.y + cell.h <= rows &&
        cells.none { it.id != cell.id && cell.overlaps(it) }
}

private fun LayoutCell.overlaps(other: LayoutCell) =
    x < other.x + other.w && other.x < x + w && y < other.y + other.h && other.y < y + h

/** Adds [component] sized [w] x [h] at the first free spot on the page (rows first), or null if it doesn't fit. */
fun Layout.withComponent(pageId: String, component: LayoutComponent, w: Int, h: Int): Layout? {
    val page = pages.firstOrNull { it.id == pageId } ?: return null
    val id = newCellId(component.type)
    val cell = (0..page.rows - h).firstNotNullOfOrNull { y ->
        (0..page.columns - w).firstNotNullOfOrNull { x ->
            LayoutCell(id, x, y, w, h, component).takeIf { page.accepts(it, null) }
        }
    } ?: return null

    return copy(pages = pages.map { if (it.id == pageId) it.copy(cells = it.cells + cell) else it })
}

/** How many controls the component currently holds, for those that are limited by their size (transports and rockers). */
val LayoutComponent.slotCount: Int
    get() = when (this) {
        is LayoutComponent.Transport -> buttons.size
        is LayoutComponent.Rocker -> 2 + if (center != null) 1 else 0
        else -> 0
    }

/** How many controls a [w] x [h] cell has room for: a transport's buttons fill its grid, a rocker's controls one row each. */
fun LayoutComponent.capacity(w: Int, h: Int): Int = when (this) {
    is LayoutComponent.Transport -> w * h
    is LayoutComponent.Rocker -> h
    else -> Int.MAX_VALUE
}

/** Whether another control can be added to the component in a [w] x [h] cell. */
fun LayoutComponent.hasRoom(w: Int, h: Int): Boolean = slotCount < capacity(w, h)

/** Applies [change] to the cell, or returns null if the changed cell wouldn't be valid or would hold fewer controls than it has. */
fun Layout.withCellChanged(cellId: String, limits: ComponentInfo?, change: (LayoutCell) -> LayoutCell): Layout? {
    val page = pages.firstOrNull { page -> page.cells.any { it.id == cellId } } ?: return null
    val original = page.cells.first { it.id == cellId }
    val changed = change(original)
    if (!page.accepts(changed, limits)) return null
    val capacity = changed.component.capacity(changed.w, changed.h)
    if (changed.component.slotCount > capacity && capacity < original.component.capacity(original.w, original.h)) return null

    return copy(pages = pages.map { p -> if (p === page) p.copy(cells = p.cells.map { if (it.id == cellId) changed else it }) else p })
}

/**
 * Moves the cell by [dx], [dy]. Cells it lands on are moved to the free spot nearest to where it
 * came from (for same-sized cells, exactly there). Null if the cell would leave the page or one
 * of the displaced cells has nowhere to go.
 */
fun Layout.withCellMoved(cellId: String, dx: Int, dy: Int): Layout? {
    val page = pages.firstOrNull { page -> page.cells.any { it.id == cellId } } ?: return null
    val origin = page.cells.first { it.id == cellId }
    val moved = origin.copy(x = origin.x + dx, y = origin.y + dy)
    if (moved.x < 0 || moved.y < 0 || moved.x + moved.w > page.columns || moved.y + moved.h > page.rows) return null

    val displaced = page.cells.filter { it.id != cellId && moved.overlaps(it) }.sortedWith(compareBy({ it.y }, { it.x }))
    var placed = page.cells.filter { it.id != cellId && it !in displaced } + moved
    val relocated = displaced.associate { cell ->
        val spot = (0..page.rows - cell.h).flatMap { y -> (0..page.columns - cell.w).map { x -> cell.copy(x = x, y = y) } }
            .filter { spot -> placed.none { it.overlaps(spot) } }
            .minWithOrNull(compareBy({ abs(it.x - origin.x) + abs(it.y - origin.y) }, { abs(it.x - cell.x) + abs(it.y - cell.y) }))
            ?: return null
        placed += spot
        cell.id to spot
    }
    val cells = page.cells.map { if (it.id == cellId) moved else relocated[it.id] ?: it }

    return copy(pages = pages.map { if (it === page) it.copy(cells = cells) else it })
}

fun Layout.withoutCell(cellId: String): Layout =
    copy(pages = pages.map { page -> page.copy(cells = page.cells.filterNot { it.id == cellId }) })

/** The slot a component keeps under [key] (see [withSlot]). */
fun LayoutComponent.slot(key: String): Slot? = when (this) {
    is LayoutComponent.Button -> slot
    is LayoutComponent.Dpad -> when (key) {
        "up" -> up; "down" -> down; "left" -> left; "right" -> right; "select" -> select
        "top_left" -> topLeft; "top_right" -> topRight; "bottom_left" -> bottomLeft; "bottom_right" -> bottomRight
        else -> null
    }
    is LayoutComponent.Rocker -> when (key) { "plus" -> plus; "minus" -> minus; "center" -> center; else -> null }
    is LayoutComponent.Transport -> key.toIntOrNull()?.let(buttons::getOrNull)
    is LayoutComponent.Numpad -> key.toIntOrNull()?.let(digits::get)
    is LayoutComponent.Colors -> when (key) { "red" -> red; "green" -> green; "yellow" -> yellow; "blue" -> blue; else -> null }
    is LayoutComponent.Unknown -> null
}

/**
 * Replaces the slot under [key], or removes it with a null [slot]. A button always keeps its one slot,
 * and a transport key one past its last button appends a new one.
 */
fun LayoutComponent.withSlot(key: String, slot: Slot?): LayoutComponent = when (this) {
    is LayoutComponent.Button -> copy(slot = slot ?: Slot())
    is LayoutComponent.Dpad -> when (key) {
        "up" -> copy(up = slot); "down" -> copy(down = slot); "left" -> copy(left = slot); "right" -> copy(right = slot)
        "select" -> copy(select = slot); "top_left" -> copy(topLeft = slot); "top_right" -> copy(topRight = slot)
        "bottom_left" -> copy(bottomLeft = slot); "bottom_right" -> copy(bottomRight = slot)
        else -> this
    }
    is LayoutComponent.Rocker -> when (key) {
        "plus" -> copy(plus = slot); "minus" -> copy(minus = slot); "center" -> copy(center = slot)
        else -> this
    }
    is LayoutComponent.Transport -> key.toIntOrNull()?.takeIf { it in 0..buttons.size }?.let { index ->
        copy(
            buttons = when {
                slot == null -> buttons.filterIndexed { i, _ -> i != index }
                index == buttons.size -> buttons + slot
                else -> buttons.mapIndexed { i, old -> if (i == index) slot else old }
            },
        )
    } ?: this
    is LayoutComponent.Numpad -> key.toIntOrNull()?.takeIf { it in 0..9 }
        ?.let { copy(digits = if (slot == null) digits - it else digits + (it to slot)) } ?: this
    is LayoutComponent.Colors -> when (key) {
        "red" -> copy(red = slot); "green" -> copy(green = slot); "yellow" -> copy(yellow = slot); "blue" -> copy(blue = slot)
        else -> this
    }
    is LayoutComponent.Unknown -> this
}

/** Sets or removes a slot; a change that would give a transport or rocker more controls than its size has room for is ignored. */
fun Layout.withSlot(cellId: String, key: String, slot: Slot?): Layout =
    copy(
        pages = pages.map { page ->
            page.copy(
                cells = page.cells.map { cell ->
                    if (cell.id != cellId) return@map cell
                    val changed = cell.component.withSlot(key, slot)
                    val overflows = changed.slotCount > cell.component.slotCount && !cell.component.hasRoom(cell.w, cell.h)
                    if (overflows) cell else cell.copy(component = changed)
                },
            )
        },
    )

/** What a button-like element triggers, with optional presentation overrides. */
@Serializable
data class Slot(
    @SerialName("command_id") val commandId: Int? = null,
    val label: String? = null,
    @SerialName("icon_id") val iconId: Int? = null,
    /** The key of a [SlotSymbol], drawn when there is no [iconId]. */
    val symbol: String? = null,
)

/**
 * The typed form of a cell's `type` + `config`. [Unknown] keeps components this app doesn't know
 * (e.g. widgets added by a newer app) intact, so saving a layout doesn't destroy them.
 */
sealed class LayoutComponent {
    abstract val type: String
    abstract val displayName: String

    companion object {
        /** An empty component of the given catalog type, or null for types this app doesn't know. */
        fun default(type: String): LayoutComponent? = when (type) {
            "button" -> Button()
            "dpad" -> Dpad()
            "rocker" -> Rocker()
            "transport" -> Transport()
            "numpad" -> Numpad()
            "colors" -> Colors()
            else -> null
        }
    }

    data class Button(val slot: Slot = Slot()) : LayoutComponent() {
        override val type get() = "button"
        override val displayName get() = "Button"
    }

    @Serializable
    data class Dpad(
        val up: Slot? = null,
        val down: Slot? = null,
        val left: Slot? = null,
        val right: Slot? = null,
        val select: Slot? = null,
        @SerialName("top_left") val topLeft: Slot? = null,
        @SerialName("top_right") val topRight: Slot? = null,
        @SerialName("bottom_left") val bottomLeft: Slot? = null,
        @SerialName("bottom_right") val bottomRight: Slot? = null,
    ) : LayoutComponent() {
        override val type get() = "dpad"
        override val displayName get() = "D-pad"
    }

    @Serializable
    data class Rocker(
        val plus: Slot? = null,
        val minus: Slot? = null,
        val center: Slot? = null,
    ) : LayoutComponent() {
        override val type get() = "rocker"
        override val displayName get() = "Rocker"
    }

    @Serializable
    data class Transport(val buttons: List<Slot> = emptyList()) : LayoutComponent() {
        override val type get() = "transport"
        override val displayName get() = "Transport"
    }

    @Serializable
    data class Numpad(val digits: Map<Int, Slot> = emptyMap()) : LayoutComponent() {
        override val type get() = "numpad"
        override val displayName get() = "Number pad"
    }

    @Serializable
    data class Colors(
        val red: Slot? = null,
        val green: Slot? = null,
        val yellow: Slot? = null,
        val blue: Slot? = null,
    ) : LayoutComponent() {
        override val type get() = "colors"
        override val displayName get() = "Colors"
    }

    data class Unknown(override val type: String, val config: JsonObject = JsonObject(emptyMap())) : LayoutComponent() {
        override val displayName get() = type
    }
}

@Serializable
data class LayoutResponse(
    @SerialName("is_default") val isDefault: Boolean,
    val layout: Layout,
)

@Serializable
data class ComponentInfo(
    val type: String,
    @SerialName("min_w") val minW: Int,
    @SerialName("min_h") val minH: Int,
    @SerialName("max_w") val maxW: Int? = null,
    @SerialName("max_h") val maxH: Int? = null,
)

@Serializable
data class LayoutCatalog(
    @SerialName("max_columns") val maxColumns: Int,
    @SerialName("max_rows") val maxRows: Int,
    @SerialName("max_pages") val maxPages: Int,
    val components: List<ComponentInfo>,
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
private class LayoutCellJson(
    val id: String,
    val type: String,
    val x: Int,
    val y: Int,
    val w: Int,
    val h: Int,
    @EncodeDefault val config: JsonObject = JsonObject(emptyMap()),
)

internal object LayoutCellSerializer : KSerializer<LayoutCell> {
    override val descriptor: SerialDescriptor = LayoutCellJson.serializer().descriptor

    override fun deserialize(decoder: Decoder): LayoutCell {
        val cell = decoder.decodeSerializableValue(LayoutCellJson.serializer())
        return LayoutCell(cell.id, cell.x, cell.y, cell.w, cell.h, decodeComponent(cell.type, cell.config))
    }

    override fun serialize(encoder: Encoder, value: LayoutCell) {
        val component = value.component
        encoder.encodeSerializableValue(
            LayoutCellJson.serializer(),
            LayoutCellJson(value.id, component.type, value.x, value.y, value.w, value.h, encodeConfig(component)),
        )
    }
}

private fun decodeComponent(type: String, config: JsonObject): LayoutComponent = runCatching {
    when (type) {
        "button" -> LayoutComponent.Button(equilibriumJson.decodeFromJsonElement<Slot>(config))
        "dpad" -> equilibriumJson.decodeFromJsonElement<LayoutComponent.Dpad>(config)
        "rocker" -> equilibriumJson.decodeFromJsonElement<LayoutComponent.Rocker>(config)
        "transport" -> equilibriumJson.decodeFromJsonElement<LayoutComponent.Transport>(config)
        "numpad" -> equilibriumJson.decodeFromJsonElement<LayoutComponent.Numpad>(config)
        "colors" -> equilibriumJson.decodeFromJsonElement<LayoutComponent.Colors>(config)
        else -> LayoutComponent.Unknown(type, config)
    }
}.getOrElse { LayoutComponent.Unknown(type, config) }

private fun encodeConfig(component: LayoutComponent): JsonObject = when (component) {
    is LayoutComponent.Button -> equilibriumJson.encodeToJsonElement(component.slot)
    is LayoutComponent.Dpad -> equilibriumJson.encodeToJsonElement(component)
    is LayoutComponent.Rocker -> equilibriumJson.encodeToJsonElement(component)
    is LayoutComponent.Transport -> equilibriumJson.encodeToJsonElement(component)
    is LayoutComponent.Numpad -> equilibriumJson.encodeToJsonElement(component)
    is LayoutComponent.Colors -> equilibriumJson.encodeToJsonElement(component)
    is LayoutComponent.Unknown -> return component.config
}.jsonObject
