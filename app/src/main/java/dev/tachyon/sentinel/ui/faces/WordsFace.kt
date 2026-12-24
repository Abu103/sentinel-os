package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.WordsStyle
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.LocalPt
import dev.tachyon.sentinel.ui.theme.Gap

/**
 * WORDS: PHRASE puts "FIVE TO" small over a huge hour, POSTER stretches "IT'S / FIVE TO / TWELVE" to the full width,
 * EXACT spells the exact time, hour solid and minutes as an outline.
 */
@Composable
fun WordsFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val pt = LocalPt.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
        when (s.words) {
            WordsStyle.PHRASE -> {
                val (top, bottom) = wordLines(c.hour24, c.minute, pt)
                val oclock = bottom in onTheHour
                Caption("CHRONO // WORDS")
                if (!oclock) HudText(top, Modifier.padding(top = Gap.L), size = 20.sp, color = t.dim, spacing = 0.18.em)
                FitText(if (oclock) top else bottom, 96f, Modifier.padding(top = if (oclock) Gap.L else 0.dp))
                if (oclock) HudText(bottom, size = 20.sp, color = t.dim, spacing = 0.18.em)
            }
            WordsStyle.POSTER -> {
                val (top, bottom) = wordLines(c.hour24, c.minute, pt)
                FitText(itsWord(c.hour24, c.minute, pt), 110f, color = t.dim)
                FitText(top, 110f)
                FitText(bottom, 110f)
            }
            WordsStyle.EXACT -> {
                val (hour, minutes) = exactWords(c.hour24, c.minute, s.h24, pt)
                Caption("CHRONO // ${c.ampm.ifEmpty { "24H" }}")
                FitText(hour, 96f, Modifier.padding(top = Gap.M))
                FitText(minutes, 80f, outline = true)
            }
        }
        if (s.words != WordsStyle.EXACT || s.secs || c.date != null) Row(Modifier.fillMaxWidth().padding(top = Gap.L), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                // one dot per minute past the last five
                if (s.words != WordsStyle.EXACT) repeat(4) { i ->
                    Box(Modifier.size(6.dp).then(if (i < c.minute % 5) Modifier.background(LocalAccent.current) else Modifier.border(1.dp, t.line(.3f))))
                }
                if (s.secs) HudText(c.ss, size = 11.sp, color = LocalAccent.current)
            }
            c.date?.let { HudText(it, size = 11.sp, color = t.dim, spacing = 0.2.em) }
        }
    }
}

/** One line of display type sized to fill the 300 dp face, no bigger than [max] sp. */
@Composable
private fun FitText(text: String, max: Float, modifier: Modifier = Modifier, color: Color = LocalTokens.current.fg, outline: Boolean = false) {
    val measurer = rememberTextMeasurer()
    val style = TextStyle(fontFamily = LocalDisplayFont.current, fontSize = 100.sp, lineHeight = 1.05.em, drawStyle = if (outline) Stroke(width = 2f) else null)
    val width = measurer.measure(text, style, softWrap = false, maxLines = 1).size.width.coerceAtLeast(1)
    val size = with(LocalDensity.current) { (100f * 300.dp.toPx() / width).coerceAtMost(max) }
    Text(text, modifier, color = color, style = style.copy(fontSize = size.sp), maxLines = 1, softWrap = false)
}
