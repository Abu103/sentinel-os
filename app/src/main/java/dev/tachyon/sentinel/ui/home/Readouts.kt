package dev.tachyon.sentinel.ui.home

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.shape.CircleShape
import dev.tachyon.sentinel.ui.softEdge
import dev.tachyon.sentinel.ui.softFill
import dev.tachyon.sentinel.data.ringLevel
import dev.tachyon.sentinel.data.ReadoutStyle
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import dev.tachyon.sentinel.ui.readableAccent
import androidx.compose.foundation.layout.heightIn
import dev.tachyon.sentinel.ui.LitIcon
import dev.tachyon.sentinel.ui.onColor
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import dev.tachyon.sentinel.ui.softPanel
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
import dev.tachyon.sentinel.data.Readout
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Readouts(slots: List<Readout>, values: Map<Readout, String>, notifAlert: Boolean, modifier: Modifier = Modifier, labels: Map<Readout, String> = emptyMap(), power: Power? = null,
    heading: State<Float?>? = null, sun: Float? = null, dataUsed: Float? = null, onOpen: ((Readout) -> Unit)? = null, icons: Boolean = false, sky: String? = null,
    soft: Boolean = false, onHold: ((Int) -> Unit)? = null, style: ReadoutStyle = ReadoutStyle.TILES,
) {
    if (style != ReadoutStyle.TILES) return StyledReadouts(slots, values, notifAlert, modifier, labels, power, onOpen, onHold, style, sky)
    if (soft) return SoftReadouts(slots, values, notifAlert, modifier, labels, power, heading, sun, dataUsed, onOpen, icons, sky, onHold)
    val line = LocalTokens.current.line(.3f); val accent = LocalAccent.current
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M)) {
        for ((i, r) in slots.withIndex()) Box(
            // a tap opens the readout's details, a hold changes it
            Modifier.weight(1f).then(if (onOpen != null) Modifier.combinedClickable(remember { MutableInteractionSource() }, null, onClickLabel = "${r.name} details", role = Role.Button,
                onLongClickLabel = "Change ${r.name}", onLongClick = onHold?.let { { it(i) } }) { onOpen(r) } else Modifier)
                .testTag("readout_${r.name}"),
        ) {
        val alert = r == Readout.NOTIF && notifAlert || r == Readout.PWR && power?.charging == true
        Column(
            // with a badge the line stops short of it, so the gap is real and whatever is behind shows through
            Modifier.fillMaxWidth().drawBehind {
                drawLine(if (r == Readout.NOTIF && notifAlert) accent else line, Offset.Zero, Offset(size.width - if (icons) 24.dp.toPx() else 0f, 0f), 1.dp.toPx())
            }.padding(top = Gap.S),
            verticalArrangement = Arrangement.spacedBy(Gap.Xs),
        ) {
            if (r == Readout.PWR && power?.charging == true) Caption("CHARGING", color = accent) else Caption(labels[r] ?: r.name)
            if (r == Readout.HDG && heading != null) HeadingValue(heading)
            else HudText(values[r] ?: "--", size = 16.sp, display = true, spacing = 0.em, color = if (r == Readout.NOTIF && notifAlert) accent else LocalTokens.current.fg)
            if (r == Readout.PWR && power?.charging == true) ChargeLine(power.level)
            if (r == Readout.SUN) SunArc(sun)
            if (r == Readout.DATA) dataUsed?.let { Meter(it) }
            if (r == Readout.HDG && heading != null) HeadingTape(heading)
        }
        if (icons) Badge(readoutIcon(r, power?.charging == true, r == Readout.NOTIF && notifAlert, sky), alert, Modifier.align(Alignment.TopEnd).offset(y = (-10).dp).testTag("badge_${r.name}"))
        }
    }
}

/** The 1.3 look: each readout a soft tile, its icon lit on a tile filled with the accent, the value big and its code under it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SoftReadouts(slots: List<Readout>, values: Map<Readout, String>, notifAlert: Boolean, modifier: Modifier, labels: Map<Readout, String>, power: Power?,
    heading: State<Float?>?, sun: Float?, dataUsed: Float?, onOpen: ((Readout) -> Unit)?, icons: Boolean, sky: String?, onHold: ((Int) -> Unit)?) {
    val t = LocalTokens.current; val accent = readableAccent()
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        for ((i, r) in slots.withIndex()) {
            val alert = r == Readout.NOTIF && notifAlert || r == Readout.PWR && power?.charging == true
            Column(Modifier.weight(1f).heightIn(min = 78.dp).softPanel()
                .then(if (onOpen != null) Modifier.combinedClickable(onClickLabel = "${r.name} details", role = Role.Button,
                    onLongClickLabel = "Change ${r.name}", onLongClick = onHold?.let { { it(i) } }) { onOpen(r) } else Modifier)
                .testTag("readout_${r.name}").padding(11.dp), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                if (icons) LitIcon(readoutIcon(r, power?.charging == true, r == Readout.NOTIF && notifAlert, sky), 26.dp, alert, Modifier.testTag("badge_${r.name}"), second = true)
                if (icons) Box(Modifier.heightIn(min = Gap.Xs))
                if (r == Readout.HDG && heading != null) HeadingValue(heading)
                else HudText(values[r] ?: "--", size = 15.sp, display = true, spacing = 0.em, color = if (r == Readout.NOTIF && notifAlert) accent else t.fg)
                HudText(if (r == Readout.PWR && power?.charging == true) "CHARGING" else labels[r] ?: r.name, size = 7.sp, color = if (alert) accent else t.dim, spacing = 0.18.em)
                if (r == Readout.PWR && power?.charging == true) ChargeLine(power.level)
                if (r == Readout.SUN) SunArc(sun)
                if (r == Readout.DATA) dataUsed?.let { Meter(it) }
                if (r == Readout.HDG && heading != null) HeadingTape(heading)
            }
        }
    }
}

/** A tap opens the readout's details, a hold changes it. */
@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.readoutTap(r: Readout, i: Int, onOpen: ((Readout) -> Unit)?, onHold: ((Int) -> Unit)?) = if (onOpen == null) this else
    combinedClickable(onClickLabel = "${r.name} details", role = Role.Button, onLongClickLabel = "Change ${r.name}", onLongClick = onHold?.let { { it(i) } }) { onOpen(r) }

/** READOUTS › STYLE's other three looks: quiet LINES, compact PILLS, and RINGS that fill as the value grows. */
@Composable
private fun StyledReadouts(slots: List<Readout>, values: Map<Readout, String>, notifAlert: Boolean, modifier: Modifier, labels: Map<Readout, String>, power: Power?,
    onOpen: ((Readout) -> Unit)?, onHold: ((Int) -> Unit)?, style: ReadoutStyle, sky: String?) {
    val t = LocalTokens.current; val accent = readableAccent()
    val label = { r: Readout -> if (r == Readout.PWR && power?.charging == true) "CHARGING" else labels[r] ?: r.name }
    val ink = { r: Readout -> if (r == Readout.NOTIF && notifAlert) accent else t.fg }
    when (style) {
        ReadoutStyle.LINES -> Column(modifier.fillMaxWidth()) {
            slots.forEachIndexed { i, r ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(softEdge()))
                Row(Modifier.fillMaxWidth().readoutTap(r, i, onOpen, onHold).testTag("readout_${r.name}").padding(horizontal = 2.dp, vertical = 11.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    HudText(label(r), size = 8.sp, color = t.dim, spacing = 0.2.em)
                    HudText(values[r] ?: "--", size = 15.sp, display = true, spacing = 0.em, color = ink(r), raw = true)
                }
            }
        }
        ReadoutStyle.PILLS -> Row(modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
            slots.forEachIndexed { i, r ->
                Row(Modifier.weight(1f, fill = false).clip(CircleShape).background(softFill()).readoutTap(r, i, onOpen, onHold).testTag("readout_${r.name}")
                    .padding(start = 9.dp, end = 12.dp, top = 8.dp, bottom = 8.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                    LineIcon(readoutIcon(r, power?.charging == true, r == Readout.NOTIF && notifAlert, sky), size = 13.dp, color = accent, stroke = 2f)
                    HudText(values[r] ?: "--", size = 12.sp, display = true, spacing = 0.em, color = ink(r), raw = true)
                    HudText(label(r), size = 7.sp, color = t.dim, spacing = 0.16.em, scroll = false)
                }
            }
        }
        else -> Row(modifier.fillMaxWidth(), Arrangement.SpaceAround) {
            val track = t.fg.copy(alpha = .1f); val fill = LocalAccent.current
            slots.forEachIndexed { i, r ->
                val v = values[r] ?: "--"; val k = if (r == Readout.PWR) (power?.level ?: 0) / 100f else ringLevel(r, v)
                Column(Modifier.readoutTap(r, i, onOpen, onHold).testTag("readout_${r.name}"), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(74.dp), Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            val w = 5.dp.toPx(); val at = Offset(w / 2, w / 2); val sz = Size(size.width - w, size.height - w)
                            drawArc(track, 0f, 360f, false, at, sz, style = Stroke(w))
                            drawArc(fill, -90f, 360f * k, false, at, sz, style = Stroke(w, cap = StrokeCap.Round))
                        }
                        HudText(v, Modifier.padding(horizontal = 8.dp), size = 13.sp, display = true, spacing = 0.em, color = ink(r), raw = true, scroll = false)
                    }
                    HudText(label(r), Modifier.padding(top = 8.dp), size = 7.sp, color = t.dim, spacing = 0.18.em)
                }
            }
        }
    }
}

/** The readout's icon cut out of a small filled square, sitting at the end of its line. */
@Composable
private fun Badge(path: String, alert: Boolean, modifier: Modifier) {
    val t = LocalTokens.current
    // the accent here too, like the 1.3 tiles; a second accent, when set, takes the ones that don't need you
    val fill = if (alert) LocalAccent.current else LocalAccent2.current ?: LocalAccent.current
    Box(modifier.size(20.dp).background(fill, RoundedCornerShape(5.dp)), Alignment.Center) {
        LineIcon(path, size = 14.dp, color = onColor(fill), stroke = 2f)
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
