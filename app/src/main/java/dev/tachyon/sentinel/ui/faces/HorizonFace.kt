package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Weather
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens
import java.time.Instant
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Today's weather for the faces that show it. Home provides it; elsewhere, and before the first forecast, there is none. */
val LocalWeather = compositionLocalOf<Weather?> { null }

/** HORIZON: the time sits on the horizon, half in the ground; the sun crosses the sky with the real day, and a moon crosses it at night. */
@Composable
fun HorizonFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val wx = LocalWeather.current
    val display = typefaceOf(LocalDisplayFont.current); val text = typefaceOf(LocalTextFont.current)
    // without a forecast yet, a plain six to six
    val rise = wx?.sunrise?.takeIf { it > 0 }?.let(::hourOf) ?: 6f
    val set = wx?.sunset?.takeIf { it > 0 }?.let(::hourOf) ?: 18f
    Spacer(Modifier.fillMaxSize().drawWithCache {
        val k = size.width / 300f; val ground = 186f * k
        val hour = c.hour24 + c.minute / 60f + c.second / 3600f
        val day = hour in rise..set
        val q = if (day) (hour - rise) / (set - rise) else ((hour - set + 24f) % 24f) / (24f - set + rise)
        val a = PI * (1 - q)
        val sun = Offset(size.width / 2 + (cos(a) * 120f * k).toFloat(), ground - (sin(a) * 144f * k).toFloat()); val r = 30f * k
        val land = Path().apply { addRect(Rect(0f, ground, size.width, size.height)); addOval(Rect(sun, r)) }
        val time = inkPath(c.time, display, 64f * k, 260f * k, Offset(size.width / 2, ground - 2f * k))
        val next = if (day) "SUNSET ${hm(set)}" else "SUNRISE ${hm(rise)}"
        val note = inkPath(listOfNotNull(c.date, c.ampm.ifEmpty { null }, next).joinToString(" · "), text, 7f * k, 260f * k, Offset(size.width / 2, 279f * k))
        val track = Path().apply { addArc(Rect(size.width / 2 - 120f * k, ground - 144f * k, size.width / 2 + 120f * k, ground + 144f * k), 180f, 180f) }
        val dashes = Stroke(k, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f * k, 6f * k)))
        onDrawBehind {
            drawPath(track, t.line(.35f), style = dashes)
            flipUnder(land, t.fg, t.bg) { color -> drawPath(time, color) }
            // at night the sun's disc becomes a crescent moon
            if (!day) drawCircle(t.bg, r * .82f, Offset(sun.x + r * .45f, sun.y - r * .25f))
            drawPath(note, t.bg)
        }
    })
}

private fun hourOf(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalTime().let { it.hour + it.minute / 60f }

private fun hm(hour: Float) = "%02d:%02d".format(hour.toInt(), ((hour % 1f) * 60).toInt())
