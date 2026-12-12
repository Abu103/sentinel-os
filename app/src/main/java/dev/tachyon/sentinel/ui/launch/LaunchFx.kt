package dev.tachyon.sentinel.ui.launch

import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Fx
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.blink
import dev.tachyon.sentinel.ui.faces.crosshair
import dev.tachyon.sentinel.ui.spin
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap

fun Fx.millis() = when (this) { Fx.FULL -> 1600; Fx.FAST -> 600; Fx.OFF -> 0 }

/** CAUTION // EXECUTING cover shown while the launched app opens. */
@Composable
fun LaunchFx(name: String, pkg: String, fx: Fx, onDone: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val turn by spin(3_000)
    val load = remember { Animatable(0f) }
    LaunchedEffect(Unit) { load.animateTo(1f, tween(fx.millis(), easing = CubicBezierEasing(.6f, 0f, .2f, 1f))); onDone() }
    // home sits underneath: the cover takes every touch so nothing there is pressed by accident
    Box(Modifier.fillMaxSize().background(t.bg).pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } }, Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.Page)) {
            Canvas(Modifier.size(150.dp)) { crosshair(t.fg, turn) }
            Caption("CAUTION // EXECUTING", Modifier.alpha(blink()), color = accent)
            HudText(name, size = 26.sp, display = true, spacing = 0.1.em)
            Box(Modifier.size(200.dp, 2.dp).background(t.line(.15f))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(load.value).background(t.fg))
            }
            HudText(pkg, size = 10.sp, color = t.dim, spacing = 0.15.em)
        }
    }
}
