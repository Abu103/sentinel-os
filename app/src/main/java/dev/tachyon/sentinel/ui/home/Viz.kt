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
fun Viz(s: Settings, playing: Boolean, modifier: Modifier = Modifier, preview: Boolean = false, bands: Int = s.vizBands,
        draw: (DrawScope.(levels: FloatArray, base: Color, peak: Color) -> Unit)? = null) {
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
    val heard = remember { longArrayOf(0) }; val groups = remember { FloatArray(10) }; val memo = remember(bands) { VizMemo() }
    Canvas(modifier) {
        // live levels only while real sound arrived in the last 1.5 s; silence or no audio yet plays the beat
        val sound = fft.takeIf { reading.value }?.let { fftToBands(it, bands, s.vizGain.k, heardNow) }
        if (sound != null && !isSilent(sound)) heard[0] = time
        val target = sound?.takeIf { time - heard[0] < 1_500_000_000 }
            ?: beatLevels(time / 1e9, bands, playing || preview, beat).also { b -> for (i in b.indices) b[i] = (b[i] * s.vizGain.k).coerceIn(0f, 1f) }
        // the calm styles ease up and settle slowly; the rest follow the beat closely
        if (s.vizStyle.calm) smooth(levels, target, .14f, .06f, levels) else smooth(levels, target, out = levels)
        // a player look can draw the levels its own way, like the ticks round ORBIT
        if (draw != null) draw(levels, base, peak) else drawViz(s.vizStyle, levels, base, peak, t.line(.12f), groups, memo)
    }
}

/** What a style remembers between frames: PEAKS' falling caps, CASCADE's last rows, SCOPE's drift. */
class VizMemo {
    var caps = FloatArray(0)
    val rows = ArrayDeque<FloatArray>()
    var frame = 0
    var phase = 0f
}

/**
 * Draws one frame of [style] for the levels [l]; [g] is scratch room for the calm styles' groups (10 or more),
 * [memo] what a style carries from frame to frame (a fresh one draws a still first frame).
 */
internal fun DrawScope.drawViz(style: VizStyle, l: FloatArray, base: Color, peak: Color, ghost: Color, g: FloatArray = FloatArray(10), memo: VizMemo = VizMemo()) {
    val n = l.size; val w = size.width; val h = size.height
    // in a wide, low strip the round shapes stretch sideways instead of shrinking to a dot
    val wide = if (w > h * 2.2f) min(w / 2, h * 1.8f) / (min(w, h) / 2) else 1f
    fun oval(color: Color, c: Offset, r: Float, stroke: Float? = null) =
        drawOval(color, Offset(c.x - r * wide, c.y - r), Size(2 * r * wide, 2 * r), style = stroke?.let { Stroke(it) } ?: androidx.compose.ui.graphics.drawscope.Fill)
    fun tint(v: Float) = if (v > .72f) peak else base
    // the compact header slot shows fewer, bigger shapes
    val small = w < 120.dp.toPx()
    when (style) {
        VizStyle.BARS -> { val step = w / n; l.forEachIndexed { i, v -> drawRect(tint(v), Offset(i * step + step * .15f, h * (1 - v)), Size(step * .7f, h * v)) } }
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
            oval(peak, c, m * (.18f + .2f * bass))
            oval(base, c, m * (.45f + .25f * mid), 2f)
            oval(base.copy(alpha = .5f), c, m * (.7f + .28f * high), 1.5f)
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
        // bars with a cap that floats back down after each hit
        VizStyle.PEAKS -> {
            if (memo.caps.size != n) memo.caps = FloatArray(n)
            val step = w / n; val bw = step * .62f; val cap = max(2f, h * .035f)
            l.forEachIndexed { i, v ->
                memo.caps[i] = max(v, memo.caps[i] - .012f)
                val x = i * step + (step - bw) / 2; val bh = (h - cap * 2) * v
                drawRect(tint(v), Offset(x, h - bh), Size(bw, bh), alpha = .55f)
                drawRect(tint(memo.caps[i]), Offset(x, (h - cap) * (1 - memo.caps[i])), Size(bw, cap))
            }
        }
        // bars up from a line, a faded reflection under it
        VizStyle.MIRROR -> {
            val step = w / n; val bw = step * .62f; val line = h * .6f; val gap = 2.dp.toPx()
            l.forEachIndexed { i, v ->
                val x = i * step + (step - bw) / 2; val r = CornerRadius(bw / 2)
                drawRoundRect(tint(v), Offset(x, line - line * v), Size(bw, line * v), r)
                drawRoundRect(tint(v), Offset(x, line + gap), Size(bw, (h - line - gap) * v), r, alpha = .28f)
            }
        }
        // lit segments like a hardware meter, the top quarter in the peak color
        VizStyle.LED -> {
            val rows = (h / 5.dp.toPx()).toInt().coerceIn(5, 12); val rh = h / rows; val step = w / n; val bw = step * .7f
            l.forEachIndexed { i, v -> val lit = (v * rows).toInt()
                for (row in 0 until rows) drawRect(if (row < lit) (if (row >= rows * .75f) peak else base) else ghost,
                    Offset(i * step + (step - bw) / 2, h - (row + 1) * rh + 1f), Size(bw, rh - 2f))
            }
        }
        // the wave itself on a faint grid, its height from the loudness
        VizStyle.SCOPE -> {
            for (k in 0..6) drawLine(ghost, Offset(w * k / 6, 0f), Offset(w * k / 6, h), 1f)
            drawLine(ghost, Offset(0f, h / 2), Offset(w, h / 2), 1f)
            val amp = l.average().toFloat(); memo.phase += .12f + amp * .25f; val ph = memo.phase
            val wave = Path(); var x = 0f
            while (x <= w) { val f = x / w
                val y = h / 2 + sin(f * 22 + ph) * amp * h * .32f * sin(f * PI.toFloat()) + sin(f * 61 - ph * 1.4f) * amp * h * .1f
                if (x == 0f) wave.moveTo(x, y) else wave.lineTo(x, y); x += 2f }
            drawPath(wave, Brush.horizontalGradient(listOf(base, peak)), style = Stroke(min(w, h) * .02f + 1.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        // one soft shape that swells, the same on both sides
        VizStyle.BLOOM -> {
            val k = if (small) 6 else 10; groupLevels(l, k, g); val c = Offset(w / 2, h / 2); val r = min(w, h) / 2; val m = k * 2
            fun at(i: Int): Offset { val v = g[if (i < k) i else m - 1 - i]; val a = 2 * PI * i / m - PI / 2; val d = r * (.42f + .55f * v)
                return Offset(c.x + cos(a).toFloat() * d * wide, c.y + sin(a).toFloat() * d) }
            val shape = Path()
            for (i in 0..m) { val p = at(i % m); val q = at((i + 1) % m); val mid = Offset((p.x + q.x) / 2, (p.y + q.y) / 2)
                if (i == 0) shape.moveTo(mid.x, mid.y) else shape.quadraticTo(p.x, p.y, mid.x, mid.y) }
            shape.close()
            val fill = Brush.radialGradient(listOf(peak, base), c, r * wide)
            drawPath(shape, fill, alpha = .3f)
            drawPath(shape, fill, style = Stroke(min(w, h) * .015f + 1.2f, join = StrokeJoin.Round))
        }
        // the last few seconds fall away under the newest row
        VizStyle.CASCADE -> {
            val rows = (h / 5.dp.toPx()).toInt().coerceIn(6, 16)
            if (memo.rows.firstOrNull()?.size != n) memo.rows.clear()
            if (memo.frame++ % 5 == 0 || memo.rows.isEmpty()) { memo.rows.addFirst(l.copyOf()); while (memo.rows.size > rows) memo.rows.removeLast() }
            val step = w / n; val rh = h / rows
            memo.rows.forEachIndexed { j, row -> row.forEachIndexed { i, v ->
                drawRect(tint(v), Offset(i * step + 1f, j * rh + .5f), Size(step - 2f, rh - 1f), alpha = max(.06f, v * (1 - j.toFloat() / rows)))
            } }
        }
    }
}
