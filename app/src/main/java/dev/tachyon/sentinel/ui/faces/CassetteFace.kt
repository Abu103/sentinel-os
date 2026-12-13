package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** CASSETTE: the hour winds from one reel to the other, with the time written on the label. */
@Composable
fun CassetteFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val motion = LocalMotion.current
    val display = typefaceOf(LocalDisplayFont.current); val text = typefaceOf(LocalTextFont.current)
    val now = frameClock()
    Spacer(Modifier.fillMaxSize().drawWithCache {
        val k = size.width / 300f
        fun box(x: Float, y: Float, w: Float, h: Float, r: Float) = Path().apply { addRoundRect(RoundRect(x * k, y * k, (x + w) * k, (y + h) * k, CornerRadius(r * k))) }
        val body = box(2f, 30f, 296f, 216f, 18f); val label = box(26f, 50f, 248f, 78f, 8f); val window = box(51f, 134f, 198f, 84f, 42f)
        val notch = Path().apply { moveTo(60f * k, 246f * k); lineTo(78f * k, 232f * k); lineTo(222f * k, 232f * k); lineTo(240f * k, 246f * k); close() }
        val time = inkPath("${c.time} ${c.ampm}".trim(), display, 40f * k, 210f * k, Offset(size.width / 2, 89f * k))
        val side = inkPath("A", text, 8f * k, 20f * k, Offset(42f * k, 62f * k))
        val note = inkPath("SIDE A · ${c.date ?: "${c.mm} OF 60 MIN"}", text, 7f * k, 260f * k, Offset(size.width / 2, 272f * k))
        val screws = listOf(14f to 42f, 286f to 42f, 14f to 234f, 286f to 234f).map { (x, y) -> Offset(x * k, y * k) }
        // the tape runs off the left reel onto the right one over the hour
        val played = (c.minute + c.second / 60f) / 60f
        val reels = listOf(Offset(97f * k, 176f * k) to 15f + 25f * (1 - played), Offset(203f * k, 176f * k) to 15f + 25f * played)
        onDrawBehind {
            val turn = if (motion) now() % 1_400 / 1_400f * 360f else 0f
            drawPath(body, t.fg); screws.forEach { drawCircle(t.bg, 3.5f * k, it) }
            drawPath(label, t.bg); drawPath(time, t.fg); drawPath(side, accent)
            drawPath(window, t.bg)
            clipPath(window) {
                reels.forEach { (at, tape) ->
                    drawCircle(t.line(.45f), tape * k, at); drawCircle(t.bg, 14f * k, at)
                    for (i in 0 until 6) drawLine(t.fg, polar(at, turn + i * 60f, 5f * k), polar(at, turn + i * 60f, 13f * k), 2f * k)
                }
            }
            drawPath(notch, t.bg)
            drawPath(note, t.line(.5f))
        }
    })
}
