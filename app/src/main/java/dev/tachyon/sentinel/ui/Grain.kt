package dev.tachyon.sentinel.ui

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag

/** The grain tile side in px; repeated over the screen, so the bitmap stays small and the draw is one shader fill. */
internal const val GRAIN_TILE = 128
/** Share of pixels that carry a speck. */
internal const val GRAIN_DENSITY = .72f
/** Strongest speck alpha: bright specks read on dark themes, dark specks read on light and paper themes. */
internal const val GRAIN_MAX_ALPHA = .26f
internal const val GRAIN_MIN_ALPHA = .035f

/**
 * The deterministic grain tile: a mix of light and dark specks, so it shows on dark, light and paper themes alike.
 * Skewed toward lower alphas so it reads as film grain rather than noise; a pure function so tests can measure it.
 */
internal fun grainPixels(n: Int = GRAIN_TILE): IntArray {
    val r = Seeded(9)
    return IntArray(n * n) {
        val v = r.next()
        val light = r.next() < .5f
        if (r.next() >= GRAIN_DENSITY) 0
        else {
            val a = (255f * (GRAIN_MIN_ALPHA + (GRAIN_MAX_ALPHA - GRAIN_MIN_ALPHA) * v * v)).toInt().coerceIn(0, 255)
            if (light) (a shl 24) or 0xFFFFFF else a shl 24
        }
    }
}

/**
 * FILM GRAIN: a small deterministic speck tile drawn over the backdrop and home, under the INDEX and settings.
 * Both light and dark specks are mixed in so it reads on every theme; the tile and shader are built once per layer
 * and each frame just fills with the repeating shader, so nothing is allocated while drawing.
 */
@Composable
fun GrainOverlay(modifier: Modifier = Modifier) {
    Spacer(modifier.fillMaxSize().testTag("grain").drawWithCache {
        val n = GRAIN_TILE
        val tile = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        tile.setPixels(grainPixels(n), 0, n, 0, 0, n, n)
        val paint = Paint().apply { shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT) }
        onDrawBehind { drawIntoCanvas { it.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint) } }
    })
}
