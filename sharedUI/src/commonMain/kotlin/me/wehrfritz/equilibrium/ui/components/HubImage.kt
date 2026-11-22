package me.wehrfritz.equilibrium.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import me.wehrfritz.equilibrium.api.UserImage
import me.wehrfritz.equilibrium.ui.LocalEquilibriumSession
import org.jetbrains.compose.resources.decodeToImageBitmap

private val InvertFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
)

/**
 * Ported from `SubViews/ImageView.swift`: fetches the hub-hosted image bytes for
 * [image] and renders them, showing a spinner while loading.
 */
@Composable
fun HubImage(
    image: UserImage,
    modifier: Modifier = Modifier,
    size: Int = 44,
) {
    val session = LocalEquilibriumSession.current
    var bitmap by remember(image.id) { mutableStateOf<ImageBitmap?>(null) }
    val invert = session.settings.invertImagesInDarkMode.collectAsState().value && isSystemInDarkTheme()

    LaunchedEffect(image.id) {
        val id = image.id ?: return@LaunchedEffect
        try {
            bitmap = session.imageBytes(id).decodeToImageBitmap()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            bitmap = null
        }
    }

    Box(
        modifier = modifier.size(size.dp).clip(RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = image.filename,
                contentScale = ContentScale.Fit,
                colorFilter = if (invert) InvertFilter else null,
                modifier = Modifier.size(size.dp),
            )
        } ?: CircularProgressIndicator(Modifier.size((size / 3).dp), strokeWidth = 2.dp)
    }
}

/** A hub image drawn as-is at [size], for slot icons; draws nothing until it has loaded. */
@Composable
fun HubGlyph(id: Int, contentDescription: String?, size: Dp, modifier: Modifier = Modifier) {
    val session = LocalEquilibriumSession.current
    var bitmap by remember(id) { mutableStateOf<ImageBitmap?>(null) }
    val invert = session.settings.invertImagesInDarkMode.collectAsState().value && isSystemInDarkTheme()

    LaunchedEffect(id) {
        try {
            bitmap = session.imageBytes(id).decodeToImageBitmap()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            bitmap = null
        }
    }

    bitmap?.let {
        Image(
            bitmap = it,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            colorFilter = if (invert) InvertFilter else null,
            modifier = modifier.size(size),
        )
    } ?: Box(modifier.size(size))
}
