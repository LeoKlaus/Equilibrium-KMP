package me.wehrfritz.equilibrium.api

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
    val columns: Int,
    val pages: List<LayoutPage>,
)

@Serializable
data class LayoutPage(
    val id: String,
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

/** The smallest column count that still contains every cell. */
val Layout.minColumns: Int
    get() = maxOf(1, pages.maxOf { page -> page.cells.maxOfOrNull { it.x + it.w } ?: 0 })

/** The smallest row count that still contains every cell of the page. */
val LayoutPage.minRows: Int
    get() = maxOf(1, cells.maxOfOrNull { it.y + it.h } ?: 0)

/** Resizes the grid, never cutting off a cell and never beyond [max]. */
fun Layout.withColumns(columns: Int, max: Int): Layout = copy(columns = columns.coerceIn(minColumns, max))

fun Layout.withRows(pageId: String, rows: Int, max: Int): Layout =
    copy(pages = pages.map { if (it.id == pageId) it.copy(rows = rows.coerceIn(it.minRows, max)) else it })

/** What a button-like element triggers, with optional presentation overrides. */
@Serializable
data class Slot(
    @SerialName("command_id") val commandId: Int? = null,
    val label: String? = null,
    @SerialName("icon_id") val iconId: Int? = null,
)

/**
 * The typed form of a cell's `type` + `config`. [Unknown] keeps components this app doesn't know
 * (e.g. widgets added by a newer app) intact, so saving a layout doesn't destroy them.
 */
sealed class LayoutComponent {
    abstract val type: String

    data class Button(val slot: Slot = Slot()) : LayoutComponent() {
        override val type get() = "button"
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
    }

    @Serializable
    data class Rocker(
        val plus: Slot? = null,
        val minus: Slot? = null,
        val center: Slot? = null,
    ) : LayoutComponent() {
        override val type get() = "rocker"
    }

    @Serializable
    data class Transport(val buttons: List<Slot> = emptyList()) : LayoutComponent() {
        override val type get() = "transport"
    }

    @Serializable
    data class Numpad(val digits: Map<Int, Slot> = emptyMap()) : LayoutComponent() {
        override val type get() = "numpad"
    }

    @Serializable
    data class Colors(
        val red: Slot? = null,
        val green: Slot? = null,
        val yellow: Slot? = null,
        val blue: Slot? = null,
    ) : LayoutComponent() {
        override val type get() = "colors"
    }

    data class Unknown(override val type: String, val config: JsonObject = JsonObject(emptyMap())) : LayoutComponent()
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
