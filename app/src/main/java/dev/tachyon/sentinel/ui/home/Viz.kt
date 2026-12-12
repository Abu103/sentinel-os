package dev.tachyon.sentinel.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.VizColor
import dev.tachyon.sentinel.data.VizSource
import dev.tachyon.sentinel.data.VizStyle
import dev.tachyon.sentinel.data.beatLevels
import dev.tachyon.sentinel.data.fftToBands
import dev.tachyon.sentinel.data.isSilent
import dev.tachyon.sentinel.data.smooth
import dev.tachyon.sentinel.system.AudioViz
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The music visualizer, in the style and colors from settings. [preview] always plays the demo beat, so the
 * settings page can show it without music. LIVE falls back to the beat when the audio can't be read.
 */
@Composable
fun Viz(s: Settings, playing: Boolean, modifier: Modifier = Modifier, preview: Boolean = false, bands: Int = s.vizBands) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val ctx = LocalContext.current
    val live = !preview && s.vizSource == VizSource.LIVE
    val reading = remember { mutableStateOf(false) }
    // the audio is read while home is on screen, paused or not, so pressing play doesn't wait for it to warm up;
    // leaving home releases it
    LifecycleResumeEffect(live) {
        reading.value = live && AudioViz.start(ctx)
        onPauseOrDispose { if (reading.value) AudioViz.stop(); reading.value = false }
    }
    val fft by AudioViz.fft.collectAsState()
    val moving = (playing || preview) && LocalMotion.current
    val time by produceState(0L, moving) { if (moving) while (true) withFrameNanos { value = it } }
    val (base, peak) = when (s.vizColor) {
        VizColor.ACCENT -> accent to accent
        VizColor.TEXT -> t.fg to t.fg
        VizColor.DUAL -> t.fg to accent
    }
    // smoothing state lives outside composition; each frame only redraws, it never recomposes the screen
    // one set of arrays for the player's life: a frame writes into them instead of making new ones
    val levels = remember(bands) { FloatArray(bands) }; val heardNow = remember(bands) { FloatArray(bands) }; val beat = remember(bands) { FloatArray(bands) }
    val heard = remember { longArrayOf(0) }
    Canvas(modifier) {
        // live levels only while real sound arrived in the last 1.5 s; silence or no audio yet plays the beat
        val sound = fft.takeIf { reading.value }?.let { fftToBands(it, bands, s.vizGain.k, heardNow) }
        if (sound != null && !isSilent(sound)) heard[0] = time
        val target = sound?.takeIf { time - heard[0] < 1_500_000_000 }
            ?: beatLevels(time / 1e9, bands, playing || preview, beat).also { b -> for (i in b.indices) b[i] = (b[i] * s.vizGain.k).coerceIn(0f, 1f) }
        smooth(levels, target, out = levels)
        draw(s.vizStyle, levels, base, peak, t.line(.12f))
    }
}

private fun DrawScope.draw(style: VizStyle, l: FloatArray, base: Color, peak: Color, ghost: Color) {
    val n = l.size; val w = size.width; val h = size.height
    fun tint(v: Float) = if (v > .72f) peak else base
    when (style) {
        VizStyle.BARS -> { val step = w / n; l.forEachIndexed { i, v -> drawRect(tint(v), Offset(i * step + step * .15f, h * (1 - v)), Size(step * .7f, h * v)) } }
        VizStyle.MIRROR -> { val step = w / n; l.forEachIndexed { i, v -> drawRect(tint(v), Offset(i * step + step * .15f, h / 2 * (1 - v)), Size(step * .7f, h * v)) } }
        VizStyle.WAVE -> {
            // alternate points above and below the midline, joined by curves through their midpoints
            val step = w / (n - 1)
            val pts = l.mapIndexed { i, v -> Offset(i * step, h / 2 + (if (i % 2 == 0) -1 else 1) * v * h * .45f) }
            val path = Path().apply {
                moveTo(pts[0].x, pts[0].y)
                for (i in 1 until n) { val m = (pts[i - 1] + pts[i]) / 2f; quadraticTo(pts[i - 1].x, pts[i - 1].y, m.x, m.y) }
                lineTo(pts.last().x, pts.last().y)
            }
            drawLine(ghost, Offset(0f, h / 2), Offset(w, h / 2), 1f)
            drawPath(path, base, style = Stroke(min(w, h) * .025f + 1.5f))
        }
        VizStyle.RING -> {
            val c = Offset(w / 2, h / 2); val r = min(w, h) * .26f; val reach = min(w, h) * .22f
            drawCircle(ghost, r, c, style = Stroke(1f))
            l.forEachIndexed { i, v ->
                val a = 2 * PI * i / n - PI / 2; val d = Offset(cos(a).toFloat(), sin(a).toFloat())
                drawLine(tint(v), c + d * r, c + d * (r + reach * (.15f + v)), min(w, h) * .022f + 1f)
            }
        }
        VizStyle.PULSE -> {
            val c = Offset(w / 2, h / 2); val m = min(w, h) / 2
            val third = n / 3; val bass = l.take(third).average().toFloat(); val mid = l.drop(third).take(third).average().toFloat(); val high = l.takeLast(third).average().toFloat()
            drawCircle(peak, m * (.18f + .2f * bass), c)
            drawCircle(base, m * (.45f + .25f * mid), c, style = Stroke(2f))
            drawCircle(base.copy(alpha = .5f), m * (.7f + .28f * high), c, style = Stroke(1.5f))
        }
        VizStyle.DOTS -> {
            val rows = 8; val step = w / n; val rh = h / rows; val r = min(step, rh) * .32f
            l.forEachIndexed { i, v -> for (row in 0 until rows) {
                val on = row < v * rows
                drawCircle(if (on) (if (row >= rows - 2) peak else base) else ghost, r, Offset(i * step + step / 2, h - (row + .5f) * rh))
            } }
        }
    }
}
