package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.spin
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** ECLIPSE: hours over minutes, and a moon that circles them once a minute, flipping the digits it passes over. A dot on its path marks the minute. */
@Composable
fun EclipseFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val motion = LocalMotion.current
    val display = typefaceOf(LocalDisplayFont.current); val text = typefaceOf(LocalTextFont.current)
    // the spin starts where the seconds are, so the moon keeps time
    val start = remember { System.currentTimeMillis() % 60_000 * .006f }
    val turn by spin(60_000)
    Spacer(Modifier.fillMaxSize().drawWithCache {
        val k = size.width / 300f; val mid = size.center
        val ink = listOfNotNull(
            inkPath(c.hh, display, 100f * k, 230f * k, Offset(mid.x, 76f * k)),
            inkPath(c.mm, display, 100f * k, 230f * k, Offset(mid.x, 226f * k)),
            c.ampm.ifEmpty { null }?.let { inkPath(it, text, 7f * k, 60f * k, Offset(mid.x, 10f * k)) },
            c.date?.let { inkPath(it, text, 7f * k, 200f * k, Offset(mid.x, 290f * k)) },
        )
        val path = Stroke(k, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f * k, 6f * k)))
        onDrawBehind {
            drawCircle(t.line(.35f), 120f * k, mid, style = path)
            drawCircle(accent, 4f * k, polar(c.minute * 6f, 120f))
            val moon = Path().apply { addOval(Rect(polar(if (motion) start + turn else c.secDeg, 120f), 60f * k)) }
            flipUnder(moon, t.fg, t.bg) { color -> ink.forEach { drawPath(it, color) } }
        }
    })
}
