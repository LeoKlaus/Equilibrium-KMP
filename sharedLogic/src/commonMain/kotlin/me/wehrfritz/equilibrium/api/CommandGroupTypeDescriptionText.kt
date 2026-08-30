package me.wehrfritz.equilibrium.api

/**
 * Ported from `Extensions/CommandGroupType+DescriptionText.swift` — supports the
 * "add commands from your device's original remote" setup wizard.
 *
 * [descriptionText] is synthesized from [buttons] so it can't drift from the actual
 * group membership. English defaults; a UI layer localizes the two templates and
 * reuses the [RemoteButton.displayName] translations for the list items.
 */

/** The next group in the setup wizard, cycling back to the first. Follows [commandGroupDisplayOrder]. */
val CommandGroupType.nextType: CommandGroupType
    get() {
        val order = commandGroupDisplayOrder
        return order[(order.indexOf(this) + 1) % order.size]
    }

/**
 * Whether the wizard step spells out each button. Skipped where the names add nothing
 * ("Green/Red/…", the ten digits) or would be meaningless (Input's only button is `OTHER`).
 */
private val CommandGroupType.listsButtons: Boolean
    get() = when (this) {
        CommandGroupType.COLORED_BUTTONS,
        CommandGroupType.NUMERIC,
        CommandGroupType.INPUT,
        CommandGroupType.OTHER,
        -> false
        else -> true
    }

/**
 * The noun for [descriptionText]'s sentence. Usually [displayName], but the prose reads
 * better with "Colored" / "Numeric" than the short section headers "Color" / "Numbers".
 */
private val CommandGroupType.descriptionNoun: String
    get() = when (this) {
        CommandGroupType.COLORED_BUTTONS -> "Colored"
        CommandGroupType.NUMERIC -> "Numeric"
        else -> displayName
    }

val CommandGroupType.descriptionText: String
    get() = when (this) {
        CommandGroupType.OTHER -> "Add any remaining buttons here."

        CommandGroupType.POWER -> buildString {
            append("To begin, get the original remote of this device and check if it has any Power buttons:")
            buttons.forEach { append("\n- ${it.displayName}") }
        }

        else -> buildString {
            append("Does the original remote of your device have any $descriptionNoun buttons")
            if (listsButtons) {
                append(":")
                buttons.forEach { append("\n- ${it.displayName}") }
            } else {
                append("?")
            }
        }
    }
