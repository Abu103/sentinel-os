package dev.tachyon.sentinel.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.WxUnit
import dev.tachyon.sentinel.system.Atmos
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap

/** Line icons per condition, in the mockup's 24-unit style. */
private fun icon(cond: String) = when (cond) {
    "CLEAR" -> "M12 7a5 5 0 1 0 0 10 5 5 0 0 0 0-10zM12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"
    "RAIN", "DRIZZLE" -> "M7 15a4 4 0 0 1 .4-8A5.5 5.5 0 0 1 18 8.5 3.3 3.3 0 0 1 17.5 15zM8 18l-1 3M12 18l-1 3M16 18l-1 3"
    "SNOW" -> "M7 15a4 4 0 0 1 .4-8A5.5 5.5 0 0 1 18 8.5 3.3 3.3 0 0 1 17.5 15zM8 19h.01M12 20h.01M16 19h.01"
    "STORM" -> "M7 15a4 4 0 0 1 .4-8A5.5 5.5 0 0 1 18 8.5 3.3 3.3 0 0 1 17.5 15zM13 15l-3 4h4l-3 4"
    "FOG" -> "M4 9h16M6 13h12M4 17h16"
    else -> "M7 19a4 4 0 0 1 .4-8A5.5 5.5 0 0 1 18 12.5 3.3 3.3 0 0 1 17.5 19zM15 3v2M20 5l-1.4 1.4M22 10h-2"
}

private fun deg(v: Int) = "$v°"

/** LINE: one row under the clock. */
@Composable
fun WeatherLine(a: Atmos, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val t = LocalTokens.current; val w = a.weather
    HudButton(onClick, modifier, label = "Open weather") {
        Row(Modifier.padding(horizontal = Gap.S, vertical = Gap.S), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
            LineIcon(icon(w.cond), size = 16.dp, stroke = 1.3f)
            HudText("${deg(w.temp)} ${w.cond}", spacing = 0.15.em)
            HudText("H${w.hi} L${w.lo}", color = t.dim, spacing = 0.15.em)
        }
    }
}

/** PANEL: a bracketed card under the readouts. */
@Composable
fun WeatherPanel(a: Atmos, unit: WxUnit, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val t = LocalTokens.current; val w = a.weather
    HudButton(onClick, modifier.fillMaxWidth().padding(top = Gap.L), label = "Open weather") {
    Row(Modifier.fillMaxWidth().brackets(t.line(.35f)).padding(horizontal = Gap.L, vertical = Gap.M), Arrangement.spacedBy(Gap.L), Alignment.CenterVertically) {
        LineIcon(icon(w.cond), size = 34.dp, stroke = 1f)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
            Caption("ATMOS // ${a.place}")
            HudText("${w.cond} · H${w.hi} L${w.lo}", size = 12.sp, spacing = 0.12.em)
            HudText("RAIN ${w.rain}% · WIND ${w.wind} ${if (unit == WxUnit.F) "MPH" else "KM/H"}", size = 10.sp, color = t.dim, spacing = 0.12.em)
            HudText(listOfNotNull(a.source, a.agree?.let { "AGREEMENT $it%" }).joinToString(" · "), size = 10.sp, color = t.dim, spacing = 0.12.em)
        }
        HudText(deg(w.temp), size = 26.sp, display = true, spacing = 0.em)
    }
    }
}
