package me.wehrfritz.equilibrium.widget

import kotlinx.serialization.Serializable
import me.wehrfritz.equilibrium.api.Slot

/** The widget sizes that show a button grid, with the fixed grid each one has. */
enum class WidgetSize(val key: String, val columns: Int, val rows: Int) {
    Small("small", 2, 2),
    Medium("medium", 5, 2),
    Large("large", 5, 5),
    ExtraLarge("extra_large", 10, 5),
}

@Serializable
data class WidgetCell(val x: Int, val y: Int, val slot: Slot)

/** The buttons a widget shows for a scene, one cell per filled grid position. */
@Serializable
data class WidgetLayout(val cells: List<WidgetCell> = emptyList()) {

    fun slotAt(x: Int, y: Int): Slot? = cells.firstOrNull { it.x == x && it.y == y }?.slot

    /** Puts [slot] at the position, or clears it with a null [slot]. */
    fun with(x: Int, y: Int, slot: Slot?): WidgetLayout {
        val others = cells.filterNot { it.x == x && it.y == y }
        return WidgetLayout(if (slot == null) others else others + WidgetCell(x, y, slot))
    }

    /** Drops cells outside the grid of [size], e.g. after its dimensions changed. */
    fun fittedTo(size: WidgetSize): WidgetLayout =
        WidgetLayout(cells.filter { it.x in 0 until size.columns && it.y in 0 until size.rows })
}
