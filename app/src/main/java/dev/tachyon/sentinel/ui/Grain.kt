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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.core.graphics.ColorUtils
import dev.tachyon.sentinel.ui.theme.LocalTokens

/**
 * FILM GRAIN: a small deterministic speck tile drawn over the backdrop, under the content.
 * The tile and its shader are made once per color, and every frame only draws it.
 */
@Composable
fun GrainOverlay(modifier: Modifier = Modifier) {
    val ink = LocalTokens.current.fg
    Spacer(modifier.fillMaxSize().testTag("grain").drawWithCache {
        val n = 128
        val r = Seeded(9)
        val pixels = IntArray(n * n) {
            val v = r.next()
            if (r.next() < .5f) ColorUtils.setAlphaComponent(ink.toArgb(), (255 * .055f * v * 2).toInt().coerceIn(0, 255)) else 0
        }
        val tile = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        tile.setPixels(pixels, 0, n, 0, 0, n, n)
        val paint = Paint().apply { shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT) }
        onDrawBehind { drawIntoCanvas { it.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint) } }
    })
}
