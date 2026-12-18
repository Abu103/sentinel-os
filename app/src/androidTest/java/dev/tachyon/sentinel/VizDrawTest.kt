package dev.tachyon.sentinel

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import dev.tachyon.sentinel.data.VizStyle
import dev.tachyon.sentinel.ui.home.drawViz
import org.junit.Assert.assertTrue
import org.junit.Test

class VizDrawTest {
    // every style draws in the wide media strip and the compact header slot, at silence and at full sound
    @Test fun everyStyleDrawsAtEverySize() {
        for (style in VizStyle.entries) for ((w, h, bands) in listOf(Triple(900, 216, 24), Triple(192, 84, 6))) for (level in listOf(0f, .5f, 1f)) {
            val img = ImageBitmap(w, h)
            CanvasDrawScope().draw(Density(3f), LayoutDirection.Ltr, Canvas(img), Size(w.toFloat(), h.toFloat())) {
                drawViz(style, FloatArray(bands) { level }, Color.White, Color.Red, Color.White.copy(alpha = .12f))
            }
            if (level == 1f) assertTrue("$style drew nothing", img.asAndroidBitmap().let { b -> (0 until b.width step 3).any { x -> (0 until b.height step 3).any { y -> b.getPixel(x, y) != 0 } } })
        }
    }
}
