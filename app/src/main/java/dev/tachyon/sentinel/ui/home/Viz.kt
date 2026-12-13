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
import dev.tachyon.sentinel.data.calm
import dev.tachyon.sentinel.data.groupLevels
import dev.tachyon.sentinel.data.lift
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.unit.dp
import kotlin.math.max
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
    val heard = remember { longArrayOf(0) }; val groups = remember { FloatArray(10) }
    Canvas(modifier) {
        // live levels only while real sound arrived in the last 1.5 s; silence or no audio yet plays the beat
        val sound = fft.takeIf { reading.value }?.let { fftToBands(it, bands, s.vizGain.k, heardNow) }
        if (sound != null && !isSilent(sound)) heard[0] = time
        val target = sound?.takeIf { time - heard[0] < 1_500_000_000 }
            ?: beatLevels(time / 1e9, bands, playing || preview, beat).also { b -> for (i in b.indices) b[i] = (b[i] * s.vizGain.k).coerceIn(0f, 1f) }
        // the calm styles ease up and settle slowly; the rest follow the beat closely
        if (s.vizStyle.calm) smooth(levels, target, .14f, .06f, levels) else smooth(levels, target, out = levels)
        drawViz(s.vizStyle, levels, base, peak, t.line(.12f), groups)
    }
}

/** Draws one frame of [style] for the levels [l]; [g] is scratch room for the calm styles' groups (10 or more). */
internal fun DrawScope.drawViz(style: VizStyle, l: FloatArray, base: Color, peak: Color, ghost: Color, g: FloatArray = FloatArray(10)) {
    val n = l.size; val w = size.width; val h = size.height
    fun tint(v: Float) = if (v > .72f) peak else base
    // the compact header slot shows fewer, bigger shapes
    val small = w < 120.dp.toPx()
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
        // soft pills that grow from the middle
        VizStyle.CAPSULES -> {
            val k = if (small) 4 else 7; groupLevels(l, k, g); val step = w / k; val bw = min(step * .46f, h * .3f)
            for (i in 0 until k) { val v = g[i]; val bh = max(bw, h * (.14f + .82f * v))
                drawRoundRect(tint(v), Offset(i * step + (step - bw) / 2, (h - bh) / 2), Size(bw, bh), CornerRadius(bw / 2), alpha = .45f + .55f * v) }
        }
        // one smooth hill line with a faint fill under it
        VizStyle.CURVE -> {
            val k = if (small) 5 else 10; groupLevels(l, k, g); val pad = h * .08f
            fun y(i: Int) = h - pad - (h - 2 * pad) * (.08f + .92f * g[i])
            fun Path.hill() = apply {
                moveTo(0f, y(0))
                for (i in 1 until k) { val x0 = w * (i - 1) / (k - 1); val x1 = w * i / (k - 1); val mx = (x0 + x1) / 2; cubicTo(mx, y(i - 1), mx, y(i), x1, y(i)) }
            }
            val line = Path().hill(); val fill = Path().hill().apply { lineTo(w, h); lineTo(0f, h); close() }
            drawPath(fill, Brush.verticalGradient(listOf(base.copy(alpha = .22f * base.alpha), Color.Transparent)))
            drawPath(line, base, style = Stroke(min(w, h) * .02f + 1.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        // three soft lights for bass, mids and highs
        VizStyle.GLOW -> {
            groupLevels(l, 3, g); val r = min(h * .62f, w * .18f)
            for (i in 0 until 3) {
                val v = g[i]; val c = if (i == 0) peak else base; val at = Offset(w * (.2f + .3f * i), h / 2); val big = r * (.55f + .45f * v)
                drawCircle(Brush.radialGradient(0f to c.copy(alpha = .35f + .45f * v), .45f to c.copy(alpha = .12f + .2f * v), 1f to c.copy(alpha = 0f), center = at, radius = big), big, at)
                drawCircle(c.copy(alpha = .9f), max(2.dp.toPx(), r * .09f), at)
            }
        }
        // dots that hop on a line, with a shadow that shrinks as they rise
        VizStyle.HOP -> {
            val k = if (small) 3 else 5; groupLevels(l, k, g); val step = w / k; val r = min(step * .14f, h * .12f); val ground = h * .78f
            drawLine(ghost, Offset(step * .3f, ground + r + 2), Offset(w - step * .3f, ground + r + 2), 1f)
            for (i in 0 until k) {
                val v = g[i]; val cx = i * step + step / 2; val rx = r * (1.2f - .5f * v); val ry = r * .3f
                drawOval(base.copy(alpha = .18f * (1 - v)), Offset(cx - rx, ground + r + 2 - ry), Size(2 * rx, 2 * ry))
                drawCircle(tint(v), r, Offset(cx, ground - (ground - r * 1.5f) * v))
            }
        }
        // one line that stretches out from the centre with the loudness
        VizStyle.LEVEL -> {
            val v = lift(l.average().toFloat()); val th = (h * .07f).coerceIn(3.dp.toPx(), 6.dp.toPx()); val half = w / 2 * (.06f + .9f * v)
            drawRoundRect(ghost, Offset(w * .03f, (h - th) / 2), Size(w * .94f, th), CornerRadius(th / 2))
            drawRoundRect(Brush.horizontalGradient(listOf(base.copy(alpha = .15f), if (v > .72f) peak else base, base.copy(alpha = .15f)), w / 2 - half, w / 2 + half),
                Offset(w / 2 - half, (h - th) / 2), Size(half * 2, th), CornerRadius(th / 2))
        }
    }
}
