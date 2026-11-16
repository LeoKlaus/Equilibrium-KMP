package me.wehrfritz.equilibrium.ui.components

import androidx.compose.runtime.Composable

@Composable
actual fun rememberImagePicker(onPicked: (PickedImage) -> Unit): (() -> Unit)? = null
