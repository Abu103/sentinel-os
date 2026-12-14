package dev.tachyon.sentinel.ui.faces

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** ROLL: four split-flap tiles, hours over minutes, that flap over when they change, with the world times underneath. */
@Composable
fun RollFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        if (c.date != null || c.ampm.isNotEmpty()) Row(Modifier.fillMaxWidth()) {
            HudText(c.date?.let { "${c.dayName} · ${c.month} ${c.dayOfMonth}" } ?: "", Modifier.weight(1f), size = 10.sp, color = t.dim, spacing = 0.25.em)
            HudText(c.ampm, size = 10.sp, color = t.dim, spacing = 0.25.em)
        }
        listOf(c.hh, c.mm).forEach { pair ->
            Row(Modifier.fillMaxWidth().height(104.dp), Arrangement.spacedBy(Gap.S)) { pair.forEach { Flap(it, Modifier.weight(1f)) } }
        }
        if (s.secs) Box(Modifier.fillMaxWidth().height(2.dp).background(t.line(.12f))) {
            Box(Modifier.fillMaxWidth(c.second / 59f).fillMaxHeight().background(LocalAccent.current))
        }
        // other zones only change on the minute
        val zones = remember(c.mm, s.h24, s.worldTimes) {
            val fmt = DateTimeFormatter.ofPattern(if (s.h24) "HH:mm" else "h:mm a")
            s.worldTimes.mapNotNull { city -> runCatching { city.name to ZonedDateTime.now(ZoneId.of(city.zone)).format(fmt) }.getOrNull() }
        }
        Row(Modifier.fillMaxWidth().padding(top = Gap.Xs), Arrangement.spacedBy(Gap.Xs)) {
            zones.forEach { (name, time) ->
                Column(Modifier.weight(1f).background(t.panel).border(1.dp, t.line(.05f)).padding(vertical = Gap.S), horizontalAlignment = Alignment.CenterHorizontally) {
                    HudText(name, size = 8.sp, color = t.mute, spacing = 0.12.em)
                    HudText(time, Modifier.padding(top = 2.dp), size = 11.sp, spacing = 0.04.em)
                }
            }
        }
    }
}

/** One split-flap tile: on a change its top half falls over the hinge, showing the new character underneath. */
@Composable
fun Flap(digit: Char, modifier: Modifier, ink: Color = LocalTokens.current.fg, round: Dp = 14.dp, pins: Boolean = true) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val motion = LocalMotion.current
    val display = typefaceOf(LocalDisplayFont.current)
    var shown by remember { mutableStateOf(digit) }; var prev by remember { mutableStateOf(digit) }
    val flip = remember { Animatable(1f) }
    LaunchedEffect(digit) {
        if (digit == shown) return@LaunchedEffect
        prev = shown; shown = digit
        if (motion) { flip.snapTo(0f); flip.animateTo(1f, tween(360, easing = LinearEasing)) }
    }
    Box(modifier.fillMaxHeight().drawWithCache {
        val mid = size.height / 2; val corner = CornerRadius(round.toPx())
        val shape = { d: Char -> inkPath(d.toString(), display, size.height * .62f, size.width * .8f, Offset(size.width / 2, mid)) }
        val now = shape(shown); val was = shape(prev)
        fun DrawScope.half(glyph: Path, top: Boolean) = clipRect(top = if (top) 0f else mid, bottom = if (top) mid else size.height) {
            drawRoundRect(t.panel, cornerRadius = corner); drawPath(glyph, ink)
        }
        onDrawBehind {
            val k = flip.value
            half(now, true); half(if (k < .5f) was else now, false)
            // the falling flap: the old top half folding down, then the new bottom half opening out
            if (k < 1f) scale(1f, if (k < .5f) 1 - k * 2 else (k - .5f) * 2, Offset(size.width / 2, mid)) { half(if (k < .5f) was else now, k < .5f) }
            val hinge = 3.dp.toPx()
            drawRect(t.bg, Offset(0f, mid - hinge / 2), Size(size.width, hinge))
            if (pins) { drawCircle(accent, hinge, Offset(hinge, mid)); drawCircle(accent, hinge, Offset(size.width - hinge, mid)) }
        }
    })
}
