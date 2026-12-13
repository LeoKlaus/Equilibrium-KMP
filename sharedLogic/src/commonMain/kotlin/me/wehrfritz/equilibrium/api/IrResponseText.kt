package me.wehrfritz.equilibrium.api

/** What to tell the user while the hub records an infrared command; [name] is the command's name. */
fun IrResponse.message(name: String): String = when (this) {
    IrResponse.PRESS_KEY -> "Press key for $name"
    IrResponse.REPEAT_KEY -> "Press key for $name again"
    IrResponse.SHORT_CODE -> "Received code was too short, press the key again..."
    IrResponse.DONE -> "Done, command $name created!"
    IrResponse.CANCELLED -> "Recording was cancelled by the hub. Please try again."
    IrResponse.TOO_MANY_RETRIES -> "Too many failed attempts, recording was cancelled. Please try again."
}

/** Whether the hub is still waiting for a key press. */
val IrResponse.isRecording: Boolean
    get() = this == IrResponse.PRESS_KEY || this == IrResponse.REPEAT_KEY || this == IrResponse.SHORT_CODE

/** Whether recording ended without a command being created, so it can be started again. */
val IrResponse.isFailure: Boolean
    get() = this == IrResponse.CANCELLED || this == IrResponse.TOO_MANY_RETRIES
