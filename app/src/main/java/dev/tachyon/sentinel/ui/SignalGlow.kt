package dev.tachyon.sentinel.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.data.Signal
import dev.tachyon.sentinel.data.glowAlpha
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalMotion

/**
 * A brief glow round the screen edge when a new signal arrives on home: up in 120 ms, holding, gone by 1.4 s.
 * The first list seen never glows; motion off or quiet signals skip it, and it never takes a touch.
 */
@Composable
fun SignalGlow(signals: List<Signal>, enabled: Boolean, modifier: Modifier = Modifier) {
    val accent = LocalAccent.current
    val motion = LocalMotion.current
    val stamp = remember(signals) { signals.map { it.key to it.count } }
    var seen by remember { mutableStateOf(stamp) }
    var elapsed by remember { mutableLongStateOf(-1L) }
    LaunchedEffect(stamp, enabled, motion) {
        val previous = seen
        seen = stamp
        elapsed = -1L
        if (!enabled || !motion || stamp.none { it !in previous }) return@LaunchedEffect
        val start = withFrameNanos { it }
        while (true) {
            val ms = (withFrameNanos { it } - start) / 1_000_000L
            if (ms > 1400L) break
            elapsed = ms
        }
        elapsed = -1L
    }
    val a = if (enabled && elapsed >= 0L) glowAlpha(elapsed) else 0f
    if (a <= 0f) return
    Canvas(modifier.fillMaxSize().testTag("signalGlow")) {
        val band = 18.dp.toPx()
        val lit = accent.copy(alpha = a)
        val clear = Color.Transparent
        drawRect(Brush.verticalGradient(listOf(lit, clear), startY = 0f, endY = band), size = Size(size.width, band))
        drawRect(Brush.verticalGradient(listOf(clear, lit), startY = size.height - band, endY = size.height), topLeft = Offset(0f, size.height - band), size = Size(size.width, band))
        drawRect(Brush.horizontalGradient(listOf(lit, clear), startX = 0f, endX = band), size = Size(band, size.height))
        drawRect(Brush.horizontalGradient(listOf(clear, lit), startX = size.width - band, endX = size.width), topLeft = Offset(size.width - band, 0f), size = Size(band, size.height))
    }
}
