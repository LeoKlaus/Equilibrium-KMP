package me.wehrfritz.equilibrium.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession
import me.wehrfritz.equilibrium.ui.components.HubImage
import me.wehrfritz.equilibrium.ui.components.rememberImagePicker

@Composable
fun IconListScreen(onBack: () -> Unit, onError: (String) -> Unit) {
    val session = LocalEquilibriumSession.current
    val scope = rememberCoroutineScope()
    var reloadKey by remember { mutableIntStateOf(0) }

    val pickImage = rememberImagePicker { image ->
        scope.launch {
            try {
                session.uploadImage(image)
                reloadKey++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError("Couldn't upload image: ${e.message ?: e::class.simpleName}")
            }
        }
    }

    ManagedListScreen(
        title = "Icons",
        noun = "image",
        load = session::loadImages,
        itemId = { it.id },
        itemName = { it.filename },
        onDelete = session::deleteImage,
        onBack = onBack,
        onError = onError,
        reloadKey = reloadKey,
        leading = { HubImage(it, size = 60) },
        topBarActions = {
            pickImage?.let {
                IconButton(onClick = it) { Icon(Icons.Filled.Add, contentDescription = "Add Image") }
            }
        },
    )
}
