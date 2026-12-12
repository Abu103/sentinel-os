package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.blink
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap

/** SEGMENT: an LCD readout, unlit segments faintly visible behind the lit ones. */
@Composable
fun SegmentFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val pulse = blink()
    Box(Modifier.fillMaxSize(), Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.L)) {
            Canvas(Modifier.size(260.dp, 104.dp)) {
                val k = size.width / 260f; val w = 54 * k; val h = 104 * k
                val xs = listOf(0f, 64f, 142f, 206f).map { it * k }
                (c.hh + c.mm).forEachIndexed { i, d -> digit(d, xs[i], w, h, t.fg, t.fg.copy(alpha = .07f)) }
                val dot = 9 * k; val cx = 130 * k - dot / 2
                listOf(h * .3f, h * .62f).forEach { y -> drawRect(accent.copy(alpha = pulse), Offset(cx, y), Size(dot, dot)) }
            }
            if (c.ampm.isNotEmpty() || s.secs || c.date != null) Row(horizontalArrangement = Arrangement.spacedBy(Gap.M), verticalAlignment = Alignment.CenterVertically) {
                if (c.ampm.isNotEmpty()) HudText(c.ampm, size = 12.sp, spacing = 0.2.em)
                if (s.secs) HudText(c.ss, size = 14.sp, color = accent, spacing = 0.1.em)
                c.date?.let { HudText(it, size = 11.sp, color = t.dim, spacing = 0.2.em) }
            }
        }
    }
}

private fun DrawScope.digit(d: Char, x: Float, w: Float, h: Float, on: Color, off: Color) {
    // thick bars, like a real LCD readout
    val th = w * .24f; val half = h / 2; val v = half - th * 1.5f
    val parts = listOf(
        Offset(x + th, 0f) to Size(w - 2 * th, th), Offset(x + w - th, th) to Size(th, v), Offset(x + w - th, half + th / 2) to Size(th, v),
        Offset(x + th, h - th) to Size(w - 2 * th, th), Offset(x, half + th / 2) to Size(th, v), Offset(x, th) to Size(th, v),
        Offset(x + th, half - th / 2) to Size(w - 2 * th, th),
    )
    val lit = segments(d)
    parts.forEachIndexed { i, (at, size) -> drawRect(if (i in lit) on else off, at, size) }
}
