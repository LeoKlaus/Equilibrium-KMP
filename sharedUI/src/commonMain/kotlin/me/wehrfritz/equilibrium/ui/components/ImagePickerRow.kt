package me.wehrfritz.equilibrium.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.wehrfritz.equilibrium.api.UserImage
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession

/**
 * A row of the hub's images to choose from, led by a "none" tile and a tile that uploads a new image
 * (where the platform has an image picker). Uploading selects the new image. [noneSelected] says whether
 * the "none" tile is the current choice, for callers where more than [selectedId] decides that.
 */
@Composable
fun ImagePickerRow(
    selectedId: Int?,
    onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    noneSelected: Boolean = selectedId == null,
    noneDescription: String = "No image",
    uploadDescription: String = "Upload image",
) {
    val session = LocalEquilibriumSession.current
    val scope = rememberCoroutineScope()
    var images by remember { mutableStateOf<List<UserImage>>(emptyList()) }
    var uploading by remember { mutableStateOf(false) }
    var uploadError by remember { mutableStateOf<String?>(null) }
    val pickImage = rememberImagePicker { picked ->
        scope.launch {
            uploading = true
            uploadError = null
            try {
                val image = session.uploadImage(picked)
                images = images + image
                onSelect(image.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                uploadError = "Couldn't upload image: ${e.message ?: e::class.simpleName}"
            } finally {
                uploading = false
            }
        }
    }
    LaunchedEffect(Unit) {
        images = try {
            session.loadImages()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    Column(modifier) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                ImageChoice(selected = noneSelected, onClick = { onSelect(null) }) {
                    Icon(Icons.Filled.Block, noneDescription, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (pickImage != null) {
                item {
                    ImageChoice(selected = false, onClick = { if (!uploading) pickImage() }) {
                        if (uploading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Filled.Add, uploadDescription, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            items(images, key = { it.id ?: it.hashCode() }) { image ->
                val id = image.id ?: return@items
                ImageChoice(selected = id == selectedId, onClick = { onSelect(id) }) {
                    HubGlyph(id, image.filename, 40.dp)
                }
            }
        }
        uploadError?.let { message ->
            Text(message, Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ImageChoice(selected: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier
            .size(60.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, shape)
            .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
            .clip(shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}
