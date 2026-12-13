package me.wehrfritz.equilibrium.api

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SceneSetupStepTest {

    @Test
    fun stepsRunStartThenStopThenDone() {
        assertEquals(SceneSetupStep.STOP_MACRO, SceneSetupStep.START_MACRO.next)
        assertEquals(SceneSetupStep.DONE, SceneSetupStep.STOP_MACRO.next)
        assertEquals(SceneSetupStep.DONE, SceneSetupStep.DONE.next)
    }

    @Test
    fun backStopsAtTheFirstStep() {
        assertNull(SceneSetupStep.START_MACRO.previous)
        assertEquals(SceneSetupStep.START_MACRO, SceneSetupStep.STOP_MACRO.previous)
        assertEquals(SceneSetupStep.STOP_MACRO, SceneSetupStep.DONE.previous)
    }

    @Test
    fun progressCountsTheMacroStepsOnly() {
        assertEquals(1 to 2, SceneSetupStep.START_MACRO.progress)
        assertEquals(2 to 2, SceneSetupStep.STOP_MACRO.progress)
        assertNull(SceneSetupStep.DONE.progress)
    }
}
