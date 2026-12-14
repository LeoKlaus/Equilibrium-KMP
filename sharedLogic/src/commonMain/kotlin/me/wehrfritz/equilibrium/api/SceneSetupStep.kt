package me.wehrfritz.equilibrium.api

/** The steps of the assistant that sets up a new scene after its details are saved. */
enum class SceneSetupStep {
    START_MACRO,
    STOP_MACRO,
    OTHER_MACROS,
    DONE;

    /** The step after this one. */
    val next: SceneSetupStep get() = entries.getOrElse(ordinal + 1) { DONE }

    /** The step before this one, or null at the start. */
    val previous: SceneSetupStep? get() = entries.getOrNull(ordinal - 1)

    /** The 1-based step number out of the total, or null once done. */
    val progress: Pair<Int, Int>? get() = if (this == DONE) null else ordinal + 1 to DONE.ordinal

    companion object {
        val first: SceneSetupStep = START_MACRO
    }
}
