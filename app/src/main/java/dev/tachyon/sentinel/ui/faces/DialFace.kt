package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Path
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** DIAL: a timer. A solid slice sweeps round from 12 with the minutes, flipping the huge hour it passes over. */
@Composable
fun DialFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val display = typefaceOf(LocalDisplayFont.current); val text = typefaceOf(LocalTextFont.current)
    Spacer(Modifier.fillMaxSize().drawWithCache {
        val k = size.width / 300f; val mid = size.center
        val ink = listOfNotNull(
            inkPath(c.hh, display, 108f * k, 200f * k, Offset(mid.x, mid.y + 2f * k)),
            c.ampm.ifEmpty { null }?.let { inkPath(it, text, 7f * k, 60f * k, Offset(mid.x, 78f * k)) },
            c.date?.let { inkPath(it, text, 7f * k, 150f * k, Offset(mid.x, 224f * k)) },
        )
        val slice = Path().apply { moveTo(mid.x, mid.y); arcTo(Rect(mid, 133f * k), -90f, c.minDeg, false); close() }
        val minute = inkPath(c.mm, display, 10f * k, 40f * k, polar(mid, c.minDeg + 9f, 116f * k))
        onDrawBehind {
            for (i in 0 until 60) {
                val hour = i % 5 == 0
                drawLine(if (hour) t.fg else t.line(.35f), polar(i * 6f, 147f), polar(i * 6f, if (hour) 136f else 142f), (if (hour) 2f else 1f) * k)
            }
            flipUnder(slice, t.fg, t.bg) { color -> ink.forEach { drawPath(it, color) } }
            drawLine(accent, mid, polar(c.minDeg, 133f), 2f * k)
            drawPath(minute, accent)
            if (s.secs) drawCircle(accent, 3f * k, polar(c.secDeg, 147f))
        }
    })
}
