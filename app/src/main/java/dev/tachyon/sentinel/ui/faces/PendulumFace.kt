package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** PENDULUM: hours over minutes, and a heavy bob that swings across them once a second, flipping the digits it passes over. */
@Composable
fun PendulumFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val motion = LocalMotion.current
    val display = typefaceOf(LocalDisplayFont.current); val text = typefaceOf(LocalTextFont.current)
    val now = frameClock()
    Spacer(Modifier.fillMaxSize().drawWithCache {
        val k = size.width / 300f
        val ink = stackedTime(c, display, size) + listOfNotNull(footnote(c, text, size))
        val pivot = Offset(size.width / 2, -36f * k); val arm = 186f * k; val bob = 51f * k
        val track = Path().apply { addArc(Rect(pivot, arm), 52f, 76f) }
        val dashes = Stroke(k, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f * k, 6f * k)))
        onDrawBehind {
            // at one end of its swing on every whole second
            val beat = if (motion) now() % 2_000 / 1_000f else c.second % 2f
            val a = .62f * cos(PI.toFloat() * beat)
            val at = Offset(pivot.x + sin(a) * arm, pivot.y + cos(a) * arm)
            drawPath(track, t.line(.35f), style = dashes)
            flipUnder(Path().apply { addOval(Rect(at, bob)) }, t.fg, t.bg) { color -> ink.forEach { drawPath(it, color) } }
            drawLine(accent, pivot, Offset(at.x - sin(a) * bob, at.y - cos(a) * bob), 2f * k)
            drawCircle(accent, 3f * k, at)
        }
    })
}
