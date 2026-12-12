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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.spin
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap

@Composable
fun OrbitFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val fast by spin(24_000); val slow by spin(70_000, reverse = true)
    Box(Modifier.fillMaxSize(), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            ring(t.line(.16f), 147f)
            rotate(fast) { ring(t.fg, 133f, dash = floatArrayOf(2f, 7f)) }
            rotate(slow) { drawArc(accent, -90f, 19.8f, false, Offset(17 * u, 17 * u), Size(266 * u, 266 * u), style = Stroke(2 * u)) }
            ring(t.line(.3f), 117f)
            crossTicks(t.fg, 136f, 150f)
            rotate(slow - 18f) {
                drawOval(t.line(.35f), Offset(1 * u, 112 * u), Size(298 * u, 76 * u), style = Stroke(u))
                drawCircle(t.fg, 3.5f * u, Offset(8 * u, 150 * u))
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
