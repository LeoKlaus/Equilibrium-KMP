package me.wehrfritz.equilibrium.api

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IrResponseTextTest {

    @Test
    fun everyResponseMentionsTheCommandWhereItShould() {
        assertEquals("Press key for Mute", IrResponse.PRESS_KEY.message("Mute"))
        assertEquals("Press key for Mute again", IrResponse.REPEAT_KEY.message("Mute"))
        assertEquals("Done, command Mute created!", IrResponse.DONE.message("Mute"))
    }

    @Test
    fun exactlyOneStateIsFinishedSuccessfully() {
        val neither = IrResponse.entries.filter { !it.isRecording && !it.isFailure }

        assertEquals(listOf(IrResponse.DONE), neither)
    }

    @Test
    fun failuresAreNotRecording() {
        assertTrue(IrResponse.CANCELLED.isFailure)
        assertTrue(IrResponse.TOO_MANY_RETRIES.isFailure)
        assertFalse(IrResponse.CANCELLED.isRecording)
    }
}
