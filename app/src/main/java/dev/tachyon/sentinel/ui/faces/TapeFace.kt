package dev.tachyon.sentinel.ui.faces

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlin.math.abs
import kotlin.math.floor
import dev.tachyon.sentinel.ui.theme.Gap

/** TAPE: hours and minutes on two tapes that hold still and roll to the next number when it changes. */
@Composable
fun TapeFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.M)) {
        // with seconds on, a third, smaller tape joins and the others narrow to fit
        val w = if (s.secs) 86.dp else 104.dp; val size = if (s.secs) 38.sp else 44.sp
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (s.secs) Gap.M else Gap.L)) {
            // counted through the day so the tapes always roll forward; the label wraps
            Tape("HRS", c.hour24.toFloat(), w, size) { v -> (if (s.h24) Math.floorMod(v, 24) else Math.floorMod(v, 12).takeIf { it != 0 } ?: 12).toString().padStart(2, '0') }
            Box(Modifier.padding(top = 20.dp).size(4.dp).background(LocalAccent.current))
            Tape("MIN", (c.hour24 * 60 + c.minute).toFloat(), w, size) { v -> Math.floorMod(v, 60).toString().padStart(2, '0') }
            if (s.secs) {
                Box(Modifier.padding(top = 20.dp).size(4.dp).background(LocalAccent.current))
                Tape("SEC", ((c.hour24 * 60 + c.minute) * 60 + c.second).toFloat(), 70.dp, 28.sp, LocalAccent.current) { v -> Math.floorMod(v, 60).toString().padStart(2, '0') }
            }
        }
        // no date and no AM/PM: no line at all, so nothing is left blank under the tapes
        if (c.date != null || c.ampm.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(Gap.M)) {
            c.date?.let { HudText(it, size = 12.sp, spacing = 0.25.em) }
            if (c.ampm.isNotEmpty()) HudText(c.ampm, size = 12.sp, color = t.dim, spacing = 0.25.em)
        }
    }
}

@Composable
private fun Tape(title: String, value: Float, width: Dp, fontSize: TextUnit, ink: Color = LocalTokens.current.fg, label: (Int) -> String) {
    val t = LocalTokens.current
    val shown by animateFloatAsState(value, if (LocalMotion.current) tween(500) else tween(0), label = title)
    val measurer = rememberTextMeasurer()
    // the seconds tape is drawn in the accent
    val style = TextStyle(fontFamily = LocalDisplayFont.current, fontSize = fontSize, color = ink)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.M)) {
        Caption(title)
        // tall enough for the rows either side of the window, no more, so nothing blank hangs under the face
        Canvas(Modifier.size(width, 140.dp).graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)) {
            val step = 54.dp.toPx(); val base = floor(shown); val frac = shown - base
            for (k in -1..2) {
                val y = center.y + (k - frac) * step
                val text = measurer.measure(label(base.toInt() + k), style)
                drawText(text, topLeft = Offset(center.x - text.size.width / 2, y - text.size.height / 2), alpha = (1f - abs(y - center.y) / step * .8f).coerceAtLeast(.18f))
                drawLine(t.line(.25f), Offset(size.width - 5.dp.toPx(), y + step / 2), Offset(size.width, y + step / 2), 1.dp.toPx())
            }
            // corner brackets around the reading window
            val l = 10.dp.toPx(); val w = 1.dp.toPx(); val top = center.y - 30.dp.toPx(); val bottom = center.y + 30.dp.toPx()
            val left = 4.dp.toPx(); val right = size.width - 4.dp.toPx(); val ink = t.fg.copy(alpha = .8f)
            for ((x, dx) in listOf(left to l, right to -l)) for ((y, dy) in listOf(top to l, bottom to -l)) {
                drawLine(ink, Offset(x, y), Offset(x + dx, y), w); drawLine(ink, Offset(x, y), Offset(x, y + dy), w)
            }
            drawRect(Brush.verticalGradient(0f to Color.Transparent, .3f to Color.Black, .7f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
        }
    }
}
