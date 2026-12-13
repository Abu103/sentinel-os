package dev.tachyon.sentinel.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

private const val LINK = "POWER LINK ESTABLISHED"

/** Plugging in: a line sweeps up the screen, the level locks into brackets and the words type out; gone after 2.4 s. */
@Composable
fun PowerLink(level: Int, minutes: Long?, onDone: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val p = remember { Animatable(0f) }
    val done by rememberUpdatedState(onDone)
    LaunchedEffect(Unit) { p.animateTo(1f, tween(2400, easing = LinearEasing)); done() }
    fun part(a: Float, b: Float) = ((p.value - a) / (b - a)).coerceIn(0f, 1f)
    Box(Modifier.fillMaxSize().testTag("powerLink").graphicsLayer { alpha = minOf(part(0f, .1f), 1f - part(.85f, 1f)) }.background(t.bg.copy(alpha = .86f)), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val y = size.height * (1f - part(.05f, .55f))
            drawRect(Brush.verticalGradient(listOf(accent.copy(alpha = .22f), Color.Transparent), y, y + 140.dp.toPx()), Offset(0f, y), Size(size.width, 140.dp.toPx()))
            drawLine(accent, Offset(0f, y), Offset(size.width, y), 2.dp.toPx())
            // tick marks along the sweep
            val step = 24.dp.toPx(); var x = 0f
            while (x < size.width) { drawLine(t.fg.copy(alpha = .5f), Offset(x, y - 5.dp.toPx()), Offset(x, y), 1.dp.toPx()); x += step }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.L)) {
            val grow = part(.25f, .5f)
            Box(Modifier.size((84 + 60 * grow).dp).brackets(if (grow < 1f) t.line(.5f) else accent, 16.dp), Alignment.Center) {
                HudText("$level%", size = 30.sp, display = true, spacing = 0.02.em, color = t.fg.copy(alpha = grow))
            }
            HudText(LINK.take((LINK.length * part(.4f, .7f)).toInt()).padEnd(LINK.length), size = 12.sp, spacing = 0.3.em)
            Caption(minutes?.let { "FULL IN ~${dev.tachyon.sentinel.data.spanText(it)}" } ?: "CHARGING", color = t.dim.copy(alpha = part(.6f, .75f)))
        }
    }
}
