package me.wehrfritz.equilibrium.api

/**
 * The steps of the setup assistant that teaches the hub a new device's commands, one command group at a time:
 * each group is first asked about ([Intro]), then its commands are recorded ([Commands]), and after the last
 * group the assistant is [Done].
 */
sealed interface AssistantStep {
    data class Intro(val group: CommandGroupType) : AssistantStep
    data class Commands(val group: CommandGroupType) : AssistantStep
    data object Done : AssistantStep

    companion object {
        val first: AssistantStep = Intro(commandGroupDisplayOrder.first())
    }
}

private fun intro(index: Int): AssistantStep =
    if (index in commandGroupDisplayOrder.indices) AssistantStep.Intro(commandGroupDisplayOrder[index]) else AssistantStep.Done

/** The step after this one: skipping a group or finishing its commands both lead to the next group's intro. */
val AssistantStep.next: AssistantStep
    get() = when (this) {
        is AssistantStep.Intro -> AssistantStep.Commands(group)
        is AssistantStep.Commands -> intro(commandGroupDisplayOrder.indexOf(group) + 1)
        AssistantStep.Done -> AssistantStep.Done
    }

/** The step after skipping the current group without adding commands. */
val AssistantStep.skipped: AssistantStep
    get() = when (this) {
        is AssistantStep.Intro -> intro(commandGroupDisplayOrder.indexOf(group) + 1)
        else -> next
    }

/** The step before this one, or null at the very start. */
val AssistantStep.previous: AssistantStep?
    get() = when (this) {
        is AssistantStep.Commands -> AssistantStep.Intro(group)
        is AssistantStep.Intro -> commandGroupDisplayOrder.indexOf(group).takeIf { it > 0 }
            ?.let { AssistantStep.Intro(commandGroupDisplayOrder[it - 1]) }
        AssistantStep.Done -> AssistantStep.Intro(commandGroupDisplayOrder.last())
    }

/** The group this step is about, or null once the assistant is done. */
val AssistantStep.group: CommandGroupType?
    get() = when (this) {
        is AssistantStep.Intro -> group
        is AssistantStep.Commands -> group
        AssistantStep.Done -> null
    }

/** How far along the assistant is, as a 1-based group number out of the total, or null once done. */
val AssistantStep.progress: Pair<Int, Int>?
    get() = group?.let { commandGroupDisplayOrder.indexOf(it) + 1 to commandGroupDisplayOrder.size }

/** The device's commands that belong to [group]. */
fun Device.commandsIn(group: CommandGroupType): List<Command> = commands.orEmpty().filter { it.commandGroup == group }

/** The buttons of [group] the device has no command for yet; the catch-all [RemoteButton.OTHER] can always be added again. */
fun Device.availableButtons(group: CommandGroupType): List<RemoteButton> =
    group.buttons.filter { button -> button == RemoteButton.OTHER || commands.orEmpty().none { it.button == button } }
