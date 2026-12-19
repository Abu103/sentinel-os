package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.IsoFields
import kotlin.math.cos
import kotlin.math.sin

/**
 * COORD: the time read as a coordinate fix, 23°24′ with the seconds as ″ in accent, under a crosshair. The ring of
 * ticks fills with the seconds (or the minutes when seconds are off) and its dashed ring turns with them.
 * The corners read like a nav display: day of the year, week, time zone and date.
 */
@Composable
fun CoordFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val fill = if (s.secs) c.second else c.minute
    val day = remember(c.dayOfMonth) { LocalDate.now() }
    val zone = remember(c.hour24) { ZonedDateTime.now().offset.totalSeconds.let { o -> "UTC" + (if (o < 0) "−" else "+") + (kotlin.math.abs(o) / 3600).toString().padStart(2, '0') } }
    Box(Modifier.fillMaxWidth().height(250.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val k = size.width / 320f; val cx = size.width / 2; val cy = size.height / 2
            val line = t.fg.copy(alpha = .5f); val w = 1.dp.toPx()
            // crosshair, with a ruler on the horizontal
            drawLine(line, Offset(0f, cy), Offset(cx - 65 * k, cy), w); drawLine(line, Offset(cx + 65 * k, cy), Offset(size.width, cy), w)
            drawLine(line, Offset(cx, cy - 113 * k), Offset(cx, cy - 57 * k), w); drawLine(line, Offset(cx, cy + 57 * k), Offset(cx, cy + 113 * k), w)
            for (i in 0..16) { val x = i * 20 * k; if (x > cx - 70 * k && x < cx + 70 * k) continue
                val h = (if (i % 2 == 0) 8 else 4) * k; drawLine(line, Offset(x, cy - h), Offset(x, cy + h), w) }
            // the ring of ticks: passed ones lit, the current one in accent
            for (i in 0 until 60) {
                val a = (i / 60f * 360f - 90f) * (Math.PI.toFloat() / 180f); val r1 = (if (i % 5 == 0) 110 else 114) * k; val r2 = 118 * k; val now = i == fill
                drawLine(if (now) accent else t.fg.copy(alpha = if (i < fill) .7f else .18f), Offset(cx + cos(a) * r1, cy + sin(a) * r1), Offset(cx + cos(a) * r2, cy + sin(a) * r2), (if (now) 2.4f else 1.2f).dp.toPx())
            }
            rotate(fill * 6f, Offset(cx, cy)) {
                drawCircle(t.fg.copy(alpha = .28f), 104 * k, Offset(cx, cy), style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2 * k, 6 * k))))
                drawCircle(accent, 3.5f * k, Offset(cx, cy - 104 * k))
            }
            // corner brackets round the readout
            val b = 14 * k; val stroke = Stroke(1.6.dp.toPx())
            for ((sx, sy) in listOf(-1 to -1, 1 to -1, -1 to 1, 1 to 1)) {
                val x = cx + sx * 72 * k; val y = cy + sy * 57 * k
                drawPath(Path().apply { moveTo(x, y - sy * b); lineTo(x, y); lineTo(x - sx * b, y) }, t.fg, style = stroke)
            }
        }
        Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.Top) {
            HudText(c.hh, size = 46.sp, display = true, spacing = (-0.01).em)
            HudText("°", size = 19.sp, display = true, color = t.dim)
            HudText(c.mm, size = 46.sp, display = true, spacing = (-0.01).em)
            HudText("′", size = 19.sp, display = true, color = t.dim)
            if (s.secs) HudText("${c.ss}″", Modifier.align(Alignment.Bottom).padding(bottom = 6.dp, start = 2.dp), size = 16.sp, display = true, color = accent)
            if (c.ampm.isNotEmpty()) HudText(c.ampm, Modifier.align(Alignment.Bottom).padding(bottom = 6.dp, start = 4.dp), size = 11.sp, color = t.dim, spacing = 0.2.em)
        }
        Corner("DAY", "${day.dayOfYear} / ${day.lengthOfYear()}", Modifier.align(Alignment.TopStart))
        Corner("WEEK", "W${day.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR).toString().padStart(2, '0')}", Modifier.align(Alignment.TopEnd), end = true)
        Corner("ZONE", zone, Modifier.align(Alignment.BottomStart))
        if (c.date != null) Corner("DATE", "${c.dayName.take(3)} ${c.dateShort}", Modifier.align(Alignment.BottomEnd), end = true)
    }
}

@Composable
private fun Corner(label: String, value: String, modifier: Modifier, end: Boolean = false) =
    Column(modifier, horizontalAlignment = if (end) Alignment.End else Alignment.Start) {
        HudText(label, size = 8.sp, color = LocalTokens.current.dim, spacing = 0.24.em, style = androidx.compose.ui.text.TextStyle(textAlign = if (end) TextAlign.End else TextAlign.Start))
        HudText(value, size = 9.sp, spacing = 0.2.em)
    }
