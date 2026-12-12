package dev.tachyon.sentinel.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.BINGO
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.fuelLit
import dev.tachyon.sentinel.data.headingText
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.State
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap

@Composable
fun Readouts(slots: List<Readout>, values: Map<Readout, String>, notifAlert: Boolean, modifier: Modifier = Modifier, labels: Map<Readout, String> = emptyMap(), power: Power? = null,
    heading: State<Float?>? = null,
) {
    val line = LocalTokens.current.line(.3f); val accent = LocalAccent.current
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M)) {
        for (r in slots) Column(
            Modifier.weight(1f).drawBehind { drawLine(if (r == Readout.NOTIF && notifAlert) accent else line, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }.padding(top = Gap.S),
            verticalArrangement = Arrangement.spacedBy(Gap.Xs),
        ) {
            val bingo = r == Readout.FUEL && power != null && power.level <= BINGO && !power.charging
            when {
                (r == Readout.PWR || r == Readout.FUEL) && power?.charging == true -> Caption("CHARGING", color = accent)
                bingo -> Caption("BINGO", color = accent)
                else -> Caption(labels[r] ?: r.name)
            }
            if (r == Readout.HDG && heading != null) HeadingValue(heading)
            else HudText(values[r] ?: "--", size = 16.sp, display = true, spacing = 0.em, color = if (r == Readout.NOTIF && notifAlert || bingo) accent else LocalTokens.current.fg)
            if (r == Readout.FUEL && power != null) FuelGauge(power.level, bingo)
            if (r == Readout.HDG && heading != null) HeadingTape(heading)
        }
    }
}

/** Reads the heading itself, so only this text redraws as the phone turns. */
@Composable
private fun HeadingValue(heading: State<Float?>) =
    HudText(heading.value?.let(::headingText) ?: "--", size = 16.sp, display = true, spacing = 0.em)

/** Ten marks lit by the battery level, like a fuel gauge from E to F; in the accent at BINGO. */
@Composable
private fun FuelGauge(level: Int, bingo: Boolean) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Row(Modifier.fillMaxWidth().height(6.dp), Arrangement.spacedBy(2.dp)) {
        val lit = fuelLit(level)
        repeat(10) { i -> Box(Modifier.weight(1f).fillMaxHeight().background(if (i < lit) (if (bingo) accent else t.fg) else t.line(.18f))) }
    }
}

/** Battery level and whether it is charging, read live from the battery broadcast. */
data class Power(val level: Int, val charging: Boolean)
