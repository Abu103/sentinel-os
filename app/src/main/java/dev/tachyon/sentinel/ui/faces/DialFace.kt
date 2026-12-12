package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** DIAL: a watch face with hour markers, hollow hands, a date window at 3 and a seconds dial at 6 (AM/PM when seconds are off). */
@Composable
fun DialFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val measurer = rememberTextMeasurer()
    val display = TextStyle(fontFamily = LocalDisplayFont.current, color = t.fg)
    val text = TextStyle(fontFamily = LocalTextFont.current, color = t.dim, fontSize = 8.sp, letterSpacing = 0.35.em)
    Canvas(Modifier.fillMaxSize()) {
        ring(t.line(.22f), 147f)
        for (i in 0 until 60) if (i % 5 != 0) drawLine(t.fg.copy(alpha = .5f), polar(i * 6f, 136f), polar(i * 6f, 142f), u)
        for (i in 0 until 12) if (i != 3) rotate(i * 30f) {
            // 12 gets a double marker, the quarters a long one
            for (dx in if (i == 0) listOf(-5f, 5f) else listOf(0f))
                drawRect(t.fg, Offset(center.x + (dx - 2.5f) * u, center.y - 140f * u), Size(5f * u, (if (i % 3 == 0) 20f else 14f) * u))
        }
        label(measurer, "SENTINEL", display.copy(fontSize = 9.sp, letterSpacing = 0.3.em), 82f)
        label(measurer, if (c.date != null) "CHRONO · ${c.month}" else "CHRONO", text, 98f)

        // date window at 3, gone with the date
        if (c.date != null) {
            val win = Offset(center.x + 76f * u, center.y - 11f * u); val winSize = Size(30f * u, 22f * u)
            drawRect(t.bg, win, winSize); drawRect(t.fg.copy(alpha = .6f), win, winSize, style = Stroke(u))
            measurer.measure(c.dayOfMonth.toString().padStart(2, '0'), display.copy(fontSize = 12.sp)).let {
                drawText(it, topLeft = Offset(win.x + (winSize.width - it.size.width) / 2, win.y + (winSize.height - it.size.height) / 2))
            }
        }

        // small dial at 6: the seconds, or AM/PM
        val sub = Offset(center.x, center.y + 62f * u)
        drawCircle(t.line(.25f), 31f * u, sub, style = Stroke(u))
        for (i in 0 until 12) {
            val a = Math.toRadians(i * 30.0)
            fun at(r: Float) = Offset(sub.x + (r * u * kotlin.math.sin(a)).toFloat(), sub.y - (r * u * kotlin.math.cos(a)).toFloat())
            drawLine(t.fg.copy(alpha = .6f), at(24f), at(28f), u)
        }
        if (s.secs) {
            val a = Math.toRadians(c.second * 6.0)
            drawLine(accent, sub, Offset(sub.x + (22f * u * kotlin.math.sin(a)).toFloat(), sub.y - (22f * u * kotlin.math.cos(a)).toFloat()), 1.5f * u)
            drawCircle(accent, 2.5f * u, sub)
        } else measurer.measure(if (c.hour24 < 12) "AM" else "PM", display.copy(fontSize = 9.sp)).let {
            drawText(it, topLeft = Offset(sub.x - it.size.width / 2, sub.y - it.size.height / 2))
        }

        hand(c.hourDeg, 72f, 11f, t.fg, t.bg)
        hand(c.minDeg, 118f, 7f, t.fg, t.bg)
        drawCircle(t.bg, 7f * u, center); drawCircle(t.fg, 7f * u, center, style = Stroke(1.6f * u)); drawCircle(accent, 2.5f * u, center)
    }
}

/** A hollow hand with a solid strip down its middle, [len] units long and [w] wide. */
private fun DrawScope.hand(deg: Float, len: Float, w: Float, fg: Color, bg: Color) = rotate(deg) {
    val at = Offset(center.x - w / 2 * u, center.y - len * u); val size = Size(w * u, (len + 12f) * u); val r = CornerRadius(w / 2 * u)
    drawRoundRect(bg, at, size, r)
    drawRoundRect(fg, at, size, r, style = Stroke(1.6f * u))
    drawRect(fg, Offset(center.x - u, center.y - (len - 6f) * u), Size(2f * u, len * .55f * u))
}

private fun DrawScope.label(measurer: TextMeasurer, text: String, style: TextStyle, y: Float) =
    measurer.measure(text, style).let { drawText(it, topLeft = Offset(center.x - it.size.width / 2, y * u)) }
