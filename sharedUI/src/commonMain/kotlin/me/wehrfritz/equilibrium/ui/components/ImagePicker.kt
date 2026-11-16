package me.wehrfritz.equilibrium.ui.components

import androidx.compose.runtime.Composable

class PickedImage(val fileName: String, val contentType: String, val bytes: ByteArray)

/** Returns a function that opens the platform image picker, or null where there is none. */
@Composable
expect fun rememberImagePicker(onPicked: (PickedImage) -> Unit): (() -> Unit)?
