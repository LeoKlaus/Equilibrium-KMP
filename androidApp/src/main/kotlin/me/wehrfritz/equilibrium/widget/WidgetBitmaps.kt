package me.wehrfritz.equilibrium.widget

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorNode
import androidx.compose.ui.graphics.vector.VectorPath
import kotlin.math.max

/** Widgets can't draw Compose vectors, so a symbol's Material icon is painted into a bitmap (black; tinted when shown). */
fun ImageVector.toBitmap(sizePx: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.scale(sizePx / viewportWidth, sizePx / viewportHeight)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun draw(node: VectorNode) {
        when (node) {
            is VectorGroup -> node.forEach(::draw)
            is VectorPath -> {
                val path = PathParser().addPathNodes(node.pathData).toPath()
                path.fillType = node.pathFillType
                canvas.drawPath(path.asAndroidPath(), paint)
            }
        }
    }
    draw(root)
    return bitmap
}

/** A hub image decoded and shrunk to fit a widget, optionally inverted for dark mode. */
fun ByteArray.toWidgetBitmap(maxPx: Int = 160, invert: Boolean = false): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(this, 0, size, bounds)
    val sample = max(1, max(bounds.outWidth, bounds.outHeight) / maxPx)
    val decoded = BitmapFactory.decodeByteArray(this, 0, size, BitmapFactory.Options().apply { inSampleSize = sample })
        ?: return null
    if (!invert) return decoded

    val inverted = Bitmap.createBitmap(decoded.width, decoded.height, Bitmap.Config.ARGB_8888)
    val matrix = ColorMatrix(
        floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f,
        ),
    )
    Canvas(inverted).drawBitmap(decoded, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(matrix) })
    return inverted
}
