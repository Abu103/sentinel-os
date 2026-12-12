package dev.tachyon.sentinel.ui.faces


import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import dev.tachyon.sentinel.ui.theme.Gap


/** ROLL: each digit on its own tile, rolling with a short blur when it changes, with four world times underneath. */
@Composable
fun RollFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current
    val pairs = listOfNotNull(c.hh, c.mm, c.ss.takeIf { s.secs })
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.L)) {
        if (c.date != null) HudText("${c.dayName} · ${c.month} ${c.dayOfMonth}", size = 11.sp, color = t.dim, spacing = 0.25.em)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Gap.S)) {
            pairs.forEachIndexed { i, pair ->
                if (i > 0) Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) { repeat(2) { Box(Modifier.size(4.dp).background(t.dim)) } }
                Row(horizontalArrangement = Arrangement.spacedBy(Gap.Xs)) { pair.forEach { Tile(it) } }
            }
            if (c.ampm.isNotEmpty()) HudText(c.ampm, Modifier.align(Alignment.Top).padding(top = Gap.S), size = 9.sp, color = t.dim, display = true)
        }
        // other zones only change on the minute
        val zones = remember(c.mm, s.h24, s.worldTimes) {
            val fmt = DateTimeFormatter.ofPattern(if (s.h24) "HH:mm" else "h:mm a")
            s.worldTimes.mapNotNull { city -> runCatching { city.name to ZonedDateTime.now(ZoneId.of(city.zone)).format(fmt) }.getOrNull() }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.Xs)) {
            zones.forEach { (name, time) ->
                Column(Modifier.weight(1f).background(t.panel).border(1.dp, t.line(.05f)).padding(vertical = Gap.S), horizontalAlignment = Alignment.CenterHorizontally) {
                    HudText(name, size = 8.sp, color = t.mute, spacing = 0.12.em)
                    HudText(time, Modifier.padding(top = 2.dp), size = 11.sp, spacing = 0.04.em)
                }
            }
        }
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
private fun Tile(digit: Char) {
    val t = LocalTokens.current; val motion = LocalMotion.current
    Box(Modifier.size(44.dp, 62.dp).background(t.panel).border(1.dp, t.line(.06f)), Alignment.Center) {
        AnimatedContent(digit, transitionSpec = {
            if (motion) (slideInVertically(tween(450)) { -it / 2 } + fadeIn(tween(450))) togetherWith (slideOutVertically(tween(450)) { it / 2 } + fadeOut(tween(450)))
            else EnterTransition.None togetherWith ExitTransition.None
        }, label = "roll") { d ->
            // the digit is blurred while it moves
            val blur by transition.animateFloat({ tween(450) }, label = "blur") { if (it == EnterExitState.Visible) 0f else 12f }
            HudText(d.toString(), Modifier.graphicsLayer { renderEffect = if (blur > .5f) BlurEffect(blur, blur) else null }, size = 38.sp, display = true, spacing = 0.em)
        }
    }
}
