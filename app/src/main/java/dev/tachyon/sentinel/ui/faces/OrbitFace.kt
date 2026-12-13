package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.spin
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** ORBIT, drawn bold like the app's logo: a thick planet ring round the time, and a band that passes behind it and in front of it. */
@Composable
fun OrbitFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val fast by spin(24_000); val slow by spin(70_000, reverse = true)
    Box(Modifier.fillMaxSize(), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            ring(t.line(.16f), 147f, 2f)
            rotate(fast) { ring(t.fg, 133f, 2.5f, floatArrayOf(3f, 8f)) }
            rotate(slow) { drawArc(accent, -90f, 19.8f, false, Offset(17 * u, 17 * u), Size(266 * u, 266 * u), style = Stroke(5 * u, cap = StrokeCap.Round)) }
            crossTicks(t.fg, 136f, 150f, 2.5f)
            // the band: its far half goes behind the planet, its near half crosses in front, cut out of the ring like the logo
            val planet = Path().apply { addOval(Rect(center, 117f * u)) }
            clipPath(planet, ClipOp.Difference) { rotate(slow - 18f) { band(t.fg, 180f) } }
            ring(t.fg, 110f, 14f)
            val inside = Path().apply { addOval(Rect(center, 96f * u)) }
            clipPath(inside, ClipOp.Difference) {
                rotate(slow - 18f) {
                    band(t.bg, 0f, 17f); band(t.fg, 0f)
                    drawCircle(t.bg, 10f * u, Offset(8 * u, 150 * u)); drawCircle(accent, 7f * u, Offset(8 * u, 150 * u))
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            Caption("LOCAL TIME ${c.ampm}".trim())
            Row(verticalAlignment = Alignment.Bottom) {
                HudText(c.time, size = 40.sp, display = true, spacing = 0.em)
                if (s.secs) HudText(" ${c.ss}", size = 16.sp, color = accent)
            }
            c.date?.let { HudText(it, size = 12.sp, spacing = 0.2.em) }
        }
    }
}

/** Half of the tilted orbit, from [start] degrees, [width] units thick. */
private fun DrawScope.band(color: Color, start: Float, width: Float = 9f) =
    drawArc(color, start, 180f, false, Offset(1 * u, 112 * u), Size(298 * u, 76 * u), style = Stroke(width * u, cap = StrokeCap.Round))
