package dev.tachyon.sentinel.ui.home

import dev.tachyon.sentinel.ui.theme.LocalAccent2
import dev.tachyon.sentinel.ui.readoutIcon
import dev.tachyon.sentinel.ui.LineIcon
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Box
import kotlin.math.sin
import kotlin.math.cos
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import dev.tachyon.sentinel.data.spanText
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
    heading: State<Float?>? = null, sun: Float? = null, dataUsed: Float? = null, onOpen: ((Readout) -> Unit)? = null, icons: Boolean = false, sky: String? = null,
) {
    val line = LocalTokens.current.line(.3f); val accent = LocalAccent.current
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M)) {
        for (r in slots) Box(
            // a tap opens the readout's details
            Modifier.weight(1f).then(if (onOpen != null) Modifier.clickable(remember { MutableInteractionSource() }, null, onClickLabel = "${r.name} details", role = Role.Button) { onOpen(r) } else Modifier)
                .testTag("readout_${r.name}"),
        ) {
        val bingo = r == Readout.FUEL && power != null && power.level <= BINGO && !power.charging
        val alert = r == Readout.NOTIF && notifAlert || bingo || (r == Readout.PWR || r == Readout.FUEL) && power?.charging == true
        Column(
            // with a badge the line stops short of it, so the gap is real and whatever is behind shows through
            Modifier.fillMaxWidth().drawBehind {
                drawLine(if (r == Readout.NOTIF && notifAlert) accent else line, Offset.Zero, Offset(size.width - if (icons) 24.dp.toPx() else 0f, 0f), 1.dp.toPx())
            }.padding(top = Gap.S),
            verticalArrangement = Arrangement.spacedBy(Gap.Xs),
        ) {
            when {
                (r == Readout.PWR || r == Readout.FUEL) && power?.charging == true -> Caption("CHARGING", color = accent)
                bingo -> Caption("BINGO", color = accent)
                else -> Caption(labels[r] ?: r.name)
            }
            if (r == Readout.HDG && heading != null) HeadingValue(heading)
            else HudText(values[r] ?: "--", size = 16.sp, display = true, spacing = 0.em, color = if (r == Readout.NOTIF && notifAlert || bingo) accent else LocalTokens.current.fg)
            if (r == Readout.FUEL && power != null) FuelGauge(power.level, bingo, power.charging)
            if (r == Readout.PWR && power?.charging == true) ChargeLine(power.level)
            // FUEL also says how long: what's left unplugged, or until full while charging
            if (r == Readout.FUEL) power?.minutes?.let { Caption(if (power.charging) "FULL ~${spanText(it)}" else "~${spanText(it)} LEFT") }
            if (r == Readout.SUN) SunArc(sun)
            if (r == Readout.DATA) dataUsed?.let { Meter(it) }
            if (r == Readout.HDG && heading != null) HeadingTape(heading)
        }
        if (icons) Badge(readoutIcon(r, power?.charging == true, r == Readout.NOTIF && notifAlert, sky), alert, Modifier.align(Alignment.TopEnd).offset(y = (-10).dp).testTag("badge_${r.name}"))
        }
    }
}

/** The readout's icon cut out of a small filled square, sitting at the end of its line. */
@Composable
private fun Badge(path: String, alert: Boolean, modifier: Modifier) {
    val t = LocalTokens.current
    Box(modifier.size(20.dp).background(if (alert) LocalAccent.current else LocalAccent2.current ?: t.fg, RoundedCornerShape(5.dp)), Alignment.Center) {
        LineIcon(path, size = 14.dp, color = t.bg, stroke = 2f, round = true)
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
    val t = LocalTokens.current; val accent = LocalAccent.current; val fill2 = LocalAccent2.current ?: accent
    val sweep = rememberSweep(charging); val lit = fuelLit(level)
    Canvas(Modifier.fillMaxWidth().height(6.dp)) {
        val gap = 2.dp.toPx(); val w = (size.width - gap * 9) / 10
        val fill = sweep?.let { sweepFill(lit, it.value) } ?: lit
        for (i in 0 until 10) drawRect(when {
            i < lit -> if (bingo) accent else if (charging) fill2 else t.fg
            i < fill -> fill2.copy(alpha = .35f)
            else -> t.line(.18f)
        }, Offset(i * (w + gap), 0f), Size(w, size.height))
    }
}

/** Under PWR while charging: a thin line with the charge in the accent and the same sweep running on to full. */
@Composable
private fun ChargeLine(level: Int) {
    val t = LocalTokens.current; val accent = LocalAccent2.current ?: LocalAccent.current
    val sweep = rememberSweep(true); val f = level.coerceIn(0, 100) / 100f
    Canvas(Modifier.fillMaxWidth().height(3.dp)) {
        drawRect(t.line(.18f))
        sweep?.let { drawRect(accent.copy(alpha = .35f), Offset(size.width * f, 0f), Size(size.width * (1 - f) * it.value, size.height)) }
        drawRect(accent, size = Size(size.width * f, size.height))
    }
}

/** Battery level, whether it is charging, and about how many minutes are left (or until full). */
data class Power(val level: Int, val charging: Boolean, val minutes: Long? = null)

/** Under SUN: the day as an arc from sunrise to sunset, with the sun on it; flat and empty at night. */
@Composable
private fun SunArc(day: Float?) {
    val t = LocalTokens.current
    Canvas(Modifier.fillMaxWidth().height(14.dp)) {
        val w = size.width; val h = size.height
        drawArc(t.line(.3f), 180f, 180f, false, Offset(0f, 0f), androidx.compose.ui.geometry.Size(w, h * 2), style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 3.dp.toPx()))))
        day?.let { d -> val a = Math.PI * (1 + d); drawCircle(Color(0xFFF2C14E), 3.dp.toPx(), Offset(w / 2 + (w / 2 * cos(a)).toFloat(), h + (h * sin(a)).toFloat())) }
    }
}

/** A thin bar of [used] (0 to 1), in the accent past 80%. */
@Composable
private fun Meter(used: Float) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Canvas(Modifier.fillMaxWidth().height(4.dp)) {
        drawRect(t.line(.18f)); drawRect(if (used > .8f) accent else t.fg, size = androidx.compose.ui.geometry.Size(size.width * used.coerceIn(0f, 1f), size.height))
    }
}
