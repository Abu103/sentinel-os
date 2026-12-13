package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlin.math.sin

/** Each blob: where it sits across the lamp, its size and where it starts in its rise and fall, as fractions. */
private val blobs = listOf(Triple(.22f, .13f, 0f), Triple(.5f, .16f, 1.7f), Triple(.78f, .12f, 3.1f), Triple(.35f, .1f, 4.4f), Triple(.65f, .11f, 5.6f), Triple(.5f, .09f, 2.6f))

/** LAVA: slow wax blobs rise and sink through the time, flipping the digits they pass over. */
@Composable
fun LavaFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val motion = LocalMotion.current
    val display = typefaceOf(LocalDisplayFont.current); val text = typefaceOf(LocalTextFont.current)
    val now = frameClock()
    Spacer(Modifier.fillMaxSize().drawWithCache {
        val k = size.width / 300f; val w = size.width; val h = size.height
        val ink = stackedTime(c, display, size) + listOfNotNull(footnote(c, text, size))
        val glass = Path().apply { addRoundRect(RoundRect(12f * k, 2f * k, 288f * k, 298f * k, CornerRadius(90f * k))) }
        onDrawBehind {
            val time = if (motion) now().toDouble() else 0.0
            val wax = Path().apply {
                addOval(Rect(w * -.1f, h * .9f, w * 1.1f, h * 1.15f))
                blobs.forEachIndexed { i, (across, r, start) ->
                    val p = time / (9_000 + i * 1_700)
                    val x = w * across + (sin(p * 1.3 + start) * w * .08).toFloat(); val y = h * (.5f + .42f * sin(p + start).toFloat())
                    val stretch = 1 + .25f * sin(p * 2 + start).toFloat(); val rx = h * r / stretch; val ry = h * r * stretch
                    addOval(Rect(x - rx, y - ry, x + rx, y + ry))
                }
            }
            drawPath(glass, t.line(.35f), style = Stroke(1.5f * k))
            flipUnder(Path.combine(PathOperation.Intersect, wax, glass), t.fg, t.bg) { color -> ink.forEach { drawPath(it, color) } }
        }
    })
}
