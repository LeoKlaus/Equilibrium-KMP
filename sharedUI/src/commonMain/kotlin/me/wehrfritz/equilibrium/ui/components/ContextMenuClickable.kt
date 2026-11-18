package me.wehrfritz.equilibrium.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput

/** Click to [onClick]; long press or right click to [onMenu]. */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.contextMenuClickable(onClick: () -> Unit, onMenu: () -> Unit): Modifier =
    this
        .pointerInput(onMenu) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.buttons.isSecondaryPressed && event.changes.any { it.pressed && !it.previousPressed }) {
                        event.changes.forEach { it.consume() }
                        onMenu()
                    }
                }
            }
        }
        .combinedClickable(onClick = onClick, onLongClick = onMenu)
