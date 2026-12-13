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
import dev.tachyon.sentinel.data.sweepFill
import dev.tachyon.sentinel.ui.theme.LocalMotion
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Size
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import dev.tachyon.sentinel.data.headingText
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
            if (r == Readout.FUEL && power != null) FuelGauge(power.level, bingo, power.charging)
            if (r == Readout.PWR && power?.charging == true) ChargeLine(power.level)
            if (r == Readout.HDG && heading != null) HeadingTape(heading)
        }
    }
}

/** Reads the heading itself, so only this text redraws as the phone turns. */
@Composable
private fun HeadingValue(heading: State<Float?>) =
    HudText(heading.value?.let(::headingText) ?: "--", size = 16.sp, display = true, spacing = 0.em)

/** 0 to 1 over 1.6 s, again and again, while charging with motion on; null otherwise. Read it while drawing, so only the gauge redraws. */
@Composable
private fun rememberSweep(charging: Boolean): State<Float>? =
    if (charging && LocalMotion.current) rememberInfiniteTransition("charge").animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), "sweep") else null

/**
 * Ten marks lit by the battery level, like a fuel gauge from E to F; in the accent at BINGO. While charging the charge
 * shows in the accent and a sweep fills the marks above it up to full, then starts over.
 */
@Composable
private fun FuelGauge(level: Int, bingo: Boolean, charging: Boolean) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val sweep = rememberSweep(charging); val lit = fuelLit(level)
    Canvas(Modifier.fillMaxWidth().height(6.dp)) {
        val gap = 2.dp.toPx(); val w = (size.width - gap * 9) / 10
        val fill = sweep?.let { sweepFill(lit, it.value) } ?: lit
        for (i in 0 until 10) drawRect(when {
            i < lit -> if (bingo || charging) accent else t.fg
            i < fill -> accent.copy(alpha = .35f)
            else -> t.line(.18f)
        }, Offset(i * (w + gap), 0f), Size(w, size.height))
    }
}

/** Under PWR while charging: a thin line with the charge in the accent and the same sweep running on to full. */
@Composable
private fun ChargeLine(level: Int) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val sweep = rememberSweep(true); val f = level.coerceIn(0, 100) / 100f
    Canvas(Modifier.fillMaxWidth().height(3.dp)) {
        drawRect(t.line(.18f))
        sweep?.let { drawRect(accent.copy(alpha = .35f), Offset(size.width * f, 0f), Size(size.width * (1 - f) * it.value, size.height)) }
        drawRect(accent, size = Size(size.width * f, size.height))
    }
}

/** Battery level and whether it is charging, read live from the battery broadcast. */
data class Power(val level: Int, val charging: Boolean)
