package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** VINYL: the time pressed into a spinning record; the tonearm works in from the edge to the label as the hour plays. */
@Composable
fun VinylFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val motion = LocalMotion.current
    val display = typefaceOf(LocalDisplayFont.current); val text = typefaceOf(LocalTextFont.current)
    val now = frameClock()
    Spacer(Modifier.fillMaxSize().drawWithCache {
        val k = size.width / 300f; val mid = size.center
        val ink = stackedTime(c, display, size, 88f * k) + listOfNotNull(footnote(c, text, size))
        val disc = Path().apply { addOval(Rect(mid, 147f * k)) }
        val grooves = generateSequence(44f) { it + 4.5f }.takeWhile { it < 145f }.toList()
        val played = (c.minute + c.second / 60f) / 60f
        val needle = polar(mid, 47f, (140f - 96f * played) * k); val pivot = Offset(288f * k, 16f * k)
        val sheen = Color.White.copy(alpha = .08f)
        onDrawBehind {
            val turn = if (motion) now() % 1_800 / 1_800f * 360f else 0f
            flipUnder(disc, t.fg, t.bg) { color -> ink.forEach { drawPath(it, color) } }
            grooves.forEach { drawCircle(t.bg.copy(alpha = .2f), it * k, mid, style = Stroke(.7f * k)) }
            rotate(turn, mid) {
                for (start in listOf(-90f, 90f)) drawArc(sheen, start, 14f, false, Offset(mid.x - 91f * k, mid.y - 91f * k), Size(182f * k, 182f * k), style = Stroke(59f * k))
            }
            drawCircle(accent, 25f * k, mid); drawCircle(t.bg, 3f * k, mid); drawCircle(t.bg, 2.5f * k, polar(mid, turn, 16f * k))
            drawLine(t.bg, pivot, needle, 7f * k, StrokeCap.Round); drawLine(accent, pivot, needle, 3f * k, StrokeCap.Round)
            drawCircle(t.bg, 9f * k, pivot); drawCircle(accent, 7f * k, pivot, style = Stroke(2f * k)); drawCircle(accent, 4f * k, needle)
        }
    })
}
