package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** BOARD: a departures board. The time, the day, the date and the weather on split flaps that flap over as they change. */
@Composable
fun BoardFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val wx = LocalWeather.current
    val date = "${c.dayOfMonth.toString().padStart(2, '0')} ${c.month} ${if (s.secs) c.ss else c.ampm}"
    val sky = wx?.let { "${it.temp}° ${it.cond}" } ?: "NO WX"
    val rows = listOf(c.time, c.dayName, date, sky).map { it.take(9) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        HudText("DEPARTURES · LOCAL", size = 8.sp, color = t.dim, spacing = 0.3.em)
        rows.forEachIndexed { i, row ->
            // the seconds and the temperature are lit in the accent
            fun lit(j: Int) = (i == 2 && s.secs && j >= 7) || (i == 3 && wx != null && j <= row.indexOf('°'))
            val cells = if (i == 0) row else row.padEnd(9)
            Row(Modifier.fillMaxWidth().height(if (i == 0) 84.dp else 52.dp), Arrangement.spacedBy(if (i == 0) 5.dp else 4.dp)) {
                cells.forEachIndexed { j, ch -> Flap(ch, Modifier.weight(1f), if (lit(j)) accent else t.fg, if (i == 0) 10.dp else 6.dp, pins = false) }
            }
        }
    }
}
