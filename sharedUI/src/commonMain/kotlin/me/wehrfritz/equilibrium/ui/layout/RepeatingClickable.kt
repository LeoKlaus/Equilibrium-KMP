package me.wehrfritz.equilibrium.ui.layout

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val RepeatDelayMillis = 400L
private const val RepeatIntervalMillis = 120L

/**
 * Like `clickable`, but with [repeats] a press held past a short delay keeps firing [onClick]
 * until it is released, as on a volume rocker. A shorter press fires once, on release.
 */
@Composable
internal fun Modifier.repeatingClickable(enabled: Boolean = true, repeats: Boolean = true, onClick: () -> Unit): Modifier {
    val current by rememberUpdatedState(onClick)
    val interactions = remember { MutableInteractionSource() }

    return this
        .indication(interactions, ripple())
        .semantics(mergeDescendants = true) {
            role = Role.Button
            if (enabled) onClick { current(); true }
        }
        .pointerInput(enabled, repeats) {
            if (!enabled) return@pointerInput
            detectTapGestures(
                onPress = { offset ->
                    val press = PressInteraction.Press(offset)
                    interactions.emit(press)
                    var repeating = false
                    coroutineScope {
                        val job = if (repeats) launch {
                            delay(RepeatDelayMillis)
                            repeating = true
                            while (true) {
                                current()
                                delay(RepeatIntervalMillis)
                            }
                        } else null
                        val released = tryAwaitRelease()
                        job?.cancel()
                        if (released && !repeating) current()
                        interactions.emit(if (released) PressInteraction.Release(press) else PressInteraction.Cancel(press))
                    }
                },
            )
        }
}
