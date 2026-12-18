package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.blipSpot
import dev.tachyon.sentinel.data.blipGlow
import dev.tachyon.sentinel.ui.spin
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** The apps with unread signals, one blip each on the RADAR face. Home provides them; elsewhere the scope is empty. */
val LocalBlips = compositionLocalOf { emptyList<String>() }

/** RADAR: range rings and a sweep that lights each unread app as a blip, fading until the sweep comes round again; the time in the middle. */
@Composable
fun RadarFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val measurer = rememberTextMeasurer()
    val display = TextStyle(fontFamily = LocalDisplayFont.current, color = t.fg, fontSize = 46.sp, letterSpacing = 0.em)
    val text = TextStyle(fontFamily = LocalTextFont.current, color = t.dim, fontSize = 8.sp, letterSpacing = 0.35.em)
    val blips = LocalBlips.current.map(::blipSpot)
    val turn = spin(4_000)
    Canvas(Modifier.fillMaxSize()) {
        ring(t.line(.3f), 147f); ring(t.line(.16f), 100f, dash = floatArrayOf(2f, 4f)); ring(t.line(.16f), 52f, dash = floatArrayOf(2f, 4f))
        for (i in 0 until 72) drawLine(t.line(if (i % 6 == 0) .5f else .22f), polar(i * 5f, if (i % 6 == 0) 136f else 141f), polar(i * 5f, 147f), u)
        crossTicks(t.line(.25f), 60f, 92f)
        // the sweep: a fading trail of thin lines behind the beam
        val beam = turn.value
        for (k in 0 until 24) drawLine(accent.copy(alpha = .22f * (1 - k / 24f)), center, polar(beam - k * 1.5f, 146f), 2f * u)
        drawLine(accent, center, polar(beam, 146f), 1.4f * u)
        for ((deg, r) in blips) {
            val glow = blipGlow(beam, deg)
            val at = polar(deg, r * 140f)
            drawCircle(accent.copy(alpha = .15f + .85f * glow), 4f * u, at)
            drawCircle(accent.copy(alpha = .35f * glow), 9f * u, at, style = Stroke(u))
        }
        // the time over a dark disc, so the sweep passes under it
        drawCircle(t.bg, 64f * u, center)
        measurer.measure(c.time, display).let { drawText(it, topLeft = Offset(center.x - it.size.width / 2, center.y - it.size.height / 2 - 6f * u)) }
        val under = listOfNotNull(if (s.secs) c.ss else null, c.date?.let { c.dateShort }).joinToString(" · ").ifEmpty { "SWEEP" }
        measurer.measure(under, text).let { drawText(it, topLeft = Offset(center.x - it.size.width / 2, center.y + 24f * u)) }
        measurer.measure("${blips.size.toString().padStart(2, '0')} CONTACTS", text.copy(color = if (blips.isEmpty()) t.mute else accent)).let {
            drawText(it, topLeft = Offset(center.x - it.size.width / 2, center.y + 112f * u))
        }
    }
}

