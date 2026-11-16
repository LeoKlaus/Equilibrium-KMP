package me.wehrfritz.equilibrium.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import java.awt.FileDialog
import java.awt.Frame
import java.nio.file.Files

@Composable
actual fun rememberImagePicker(onPicked: (PickedImage) -> Unit): (() -> Unit)? {
    val currentOnPicked by rememberUpdatedState(onPicked)
    return {
        val dialog = FileDialog(null as Frame?, "Select image", FileDialog.LOAD).apply { isVisible = true }
        val file = dialog.files.firstOrNull()?.toPath()
        if (file != null) {
            val type = Files.probeContentType(file) ?: "application/octet-stream"
            currentOnPicked(PickedImage(file.fileName.toString(), type, Files.readAllBytes(file)))
        }
    }
}
