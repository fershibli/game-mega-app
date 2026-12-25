package io.github.fershibli.megagames.games.waterrings

import android.graphics.Bitmap
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * A small picture of [cols] by [rows] squares, one color each, drawn [u] pixels per square with
 * no smoothing, so the water stays crisp pixel art. Made once for a tank size and filled every frame.
 */
internal class WaterPixels(val cols: Int, val rows: Int) {
    val pixels = IntArray(cols * rows)
    private val bitmap = Bitmap.createBitmap(cols, rows, Bitmap.Config.ARGB_8888)
    private val image = bitmap.asImageBitmap()

    fun draw(scope: DrawScope, u: Float) {
        bitmap.setPixels(pixels, 0, cols, 0, 0, cols, rows)
        scope.drawImage(
            image,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(cols, rows),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize((cols * u).toInt(), (rows * u).toInt()),
            filterQuality = FilterQuality.None,
        )
    }
}
