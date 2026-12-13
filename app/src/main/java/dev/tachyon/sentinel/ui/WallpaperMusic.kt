package dev.tachyon.sentinel.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import dev.tachyon.sentinel.data.Wallpaper
import dev.tachyon.sentinel.data.beatLevels
import dev.tachyon.sentinel.data.fftToBands
import dev.tachyon.sentinel.data.isSilent
import dev.tachyon.sentinel.system.AudioViz
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** The music as the wallpapers hear it: eight smoothed bands (bass first), the kick, and where the beat is. */
class Beat {
    val bands = FloatArray(8)
    var kick = 0f
    /** 0 to 1 through the current beat, and how many beats have passed. */
    var phase = 0f
    var count = 0
    var time = 0f
}

/** Every wallpaper reacts except your own image and none at all. */
val ReactiveWallpapers = Wallpaper.entries.toSet() - Wallpaper.NONE - Wallpaper.CUSTOM

/**
 * The beat while [on]: the live sound when the visualizer is reading it, else a steady 128 BPM. The returned state ticks
 * every frame; [Beat] holds the numbers, so only what draws with it redraws.
 */
@Composable
fun rememberBeat(on: Boolean): Pair<Beat, State<Long>> {
    val beat = remember { Beat() }
    val tick = produceState(0L, on) {
        if (!on) return@produceState
        val heard = FloatArray(8); val demo = FloatArray(8)
        while (true) withFrameNanos { ns ->
            val t = ns / 1e9; val beats = t * 128 / 60
            beat.phase = (beats % 1).toFloat(); beat.count = beats.toInt(); beat.time = t.toFloat()
            val live = AudioViz.fft.value?.let { fftToBands(it, 8, 1f, heard) }?.takeUnless(::isSilent)
            val now = live ?: beatLevels(t, 8, true, demo)
            for (i in 0 until 8) beat.bands[i] += (now[i] - beat.bands[i]) * .35f
            beat.kick = if (live != null) beat.bands[0] else exp(-beat.phase * 5f)
            value = ns
        }
    }
    return beat to tick
}

private const val W = 360f
private const val H = 780f

/** Draws the moving part of [w] for this frame of [b], over the still wallpaper; [fg] is the drawing color. */
fun DrawScope.wallpaperMusic(w: Wallpaper, b: Beat, fg: Color, bg: Color, accent: Color) {
    val k = max(size.width / W, size.height / H)
    when (w) {
        Wallpaper.RINGS, Wallpaper.HEX, Wallpaper.STARS, Wallpaper.SCAN, Wallpaper.NEBULA, Wallpaper.AURORA -> onScreen(w, b, fg, accent)
        else -> withTransform({ translate((size.width - W * k) / 2, (size.height - H * k) / 2); scale(k, k, Offset.Zero) }) { onFrame(w, b, fg, bg, accent) }
    }
}

private fun Color.a(alpha: Float) = copy(alpha = alpha.coerceIn(0f, 1f))

/** A soft spot of [c], [r] wide, fading to nothing at its edge. */
private fun DrawScope.glow(c: Color, at: Offset, r: Float, alpha: Float) {
    if (alpha <= .01f) return
    drawCircle(Brush.radialGradient(listOf(c.a(alpha), c.a(0f)), at, r), r, at)
}

/** The painted wallpapers, on their 360 × 780 frame. */
private fun DrawScope.onFrame(w: Wallpaper, b: Beat, fg: Color, bg: Color, ac: Color) {
    val bass = b.bands[0]
    when (w) {
        // the slot lights with each kick; a ripple runs out through the outlines
        Wallpaper.LANES -> {
            val cx = W / 2; val top = 231f; val bottom = 551f
            fun stadium(r: Float) = RoundRect(cx - r, top - r, cx + r, bottom + r, CornerRadius(r))
            val ring = b.phase * 46
            for (n in -1..1) {
                val k = ring.toInt() + n; if (k < 1) continue
                val hit = max(0f, 1 - abs(k - ring) / 2) * b.kick
                drawPath(Path().apply { addRoundRect(stadium(6f + k * 9 - 3)) }, fg.a(.12f * hit), style = Stroke(4f))
            }
            for (i in 4 downTo 1) drawPath(Path().apply { addRoundRect(stadium(4.5f + i * 4)) }, ac.a(.06f * bass * (5 - i)))
            drawPath(Path().apply { addRoundRect(stadium(4.5f)) }, ac.a(.25f + .75f * bass))
        }
        // a speaker: the cone moves with the bass, the top ring warms with the snare
        Wallpaper.LOOP -> {
            val cx = W / 2; val cy = 442f
            drawCircle(ac.a(.35f * b.bands[4]), 142.5f, Offset(cx, -23f), style = Stroke(75f))
            drawCircle(bg, 100f * (1 + .06f * bass), Offset(cx, cy))
            drawCircle(ac.a(.5f * bass), 100f * (1 + .06f * bass) + 6, Offset(cx, cy), style = Stroke(2f))
        }
        // an LED meter: columns light from the bottom up, bass on the left
        Wallpaper.TILES -> {
            val s = 22f; val cols = (W / s).toInt() + 2; val rows = (H / s).toInt() + 2
            for (i in 0 until cols) {
                val band = b.bands[minOf(7, i * 8 / cols)]
                val lit = (rows * band * .85f).toInt()
                for (j in rows - lit until rows) {
                    val up = (rows - j).toFloat() / max(1, lit)
                    drawRoundRect(ac.a(.3f + .5f * (1 - up * .6f)), Offset(i * s - 5, j * s - 3), Size(s - 2, s - 2), CornerRadius(6f))
                }
            }
        }
        // each step is a band, bass at the bottom
        Wallpaper.TIERS -> for (k in 0 until 9) {
            val band = b.bands[minOf(7, 8 - k)]; val y = 330f + k * 52 - 6 * band
            drawPath(Path().apply { addRoundRect(RoundRect(-2f, y, W + 2, y + 52 + 6 * band, CornerRadius(60f), CornerRadius(60f), CornerRadius.Zero, CornerRadius.Zero)) }, ac.a(.3f * band))
        }
        // the sun swells; the floor rolls toward you one line per beat
        Wallpaper.HORIZON -> {
            val hy = H * .56f
            for (n in 1..16) {
                val f = (n - b.phase) / 15; if (f <= 0) continue
                val y = hy + (H - hy) * f.pow(2.1f)
                drawLine(fg.a(.06f + .06f * f), Offset(0f, y), Offset(W, y), 1f)
            }
            val r = 70f * (1 + .12f * bass)
            clipRect(0f, 0f, W, hy) {
                for (n in 0 until 9) {
                    val y = hy - r + n * (r / 8); val half = sqrt(max(0f, r * r - (y - hy).pow(2)))
                    drawLine(ac.a(.25f * bass), Offset(W / 2 - half, y), Offset(W / 2 + half, y), 1.5f + n * .4f)
                }
            }
        }
        // signals run down the traces, one wave per beat
        Wallpaper.TRACE -> for (n in -6 until 14) {
            val x0 = n * 70f; val bend = max(0f, 245 - x0)
            val y = ((b.phase + n * .13f) % 1 + 1) % 1 * H
            val x = when { y < bend -> x0 + y; y < bend + 1 -> x0 + bend + 20; else -> x0 + bend + 20 + (y - bend) }
            glow(ac, Offset(x, y), 14f, .9f * (.4f + .6f * b.bands[2]))
        }
        // the globe brightens, the orbit turns a notch per beat
        Wallpaper.DITHER -> {
            val cx = 210f; val cy = 520f
            glow(ac, Offset(cx - 40, cy - 50), 170f, .18f * b.bands[1])
            val spin = b.count * .15f
            var a = 0f
            while (a < .6f) {
                val x = cx + cos(a + spin) * 200; val y = cy + sin(a + spin) * 48 - cos(a + spin) * 30
                if (sin(a + spin) > -.2f || hypot(x - cx, y - cy) > 150) drawRect(ac.a(.3f + .5f * bass), Offset(x, y), Size(2f, 2f))
                a += .05f
            }
        }
        // a soft light climbs the bands, bottom to top, on each kick
        Wallpaper.STRATA -> for (n in 0 until 4) {
            val hit = max(0f, 1 - abs((3 - n) / 3f - b.phase * 1.4f) * 3) * b.kick
            if (hit < .02f) continue
            val y = 120f + n * 200
            drawPath(Path().apply { moveTo(0f, y + 170); lineTo(W, y); lineTo(W, H); lineTo(0f, H); close() }, fg.a(.08f * hit))
        }
        // a ring leaves each hilltop on the kick
        Wallpaper.TOPO -> listOf(.22f to .26f, .82f to .58f, .35f to .9f).forEachIndexed { i, (hx, hy) ->
            drawCircle(ac.a((1 - b.phase) * .5f * (.5f + .5f * b.bands[i])), 10 + b.phase * 170, Offset(hx * W, hy * H), style = Stroke(2f))
        }
        // LEDs blink, current runs down the bus, the CPU edge warms
        Wallpaper.CIRCUIT -> {
            val cx = 186f; val cy = 456f; val cs = 112f
            drawRect(ac.a(.15f + .6f * bass), Offset(cx, cy), Size(cs, cs), style = Stroke(1.6f))
            for (n in 0 until 12) {
                val y = 312 + ((b.phase + n * .07f) % 1) * (cy - 312)
                drawRect(ac.a(.8f * b.bands[n % 8]), Offset(cx + 12 + n * 8.4f - 1, y - 4), Size(2f, 8f))
            }
            listOf(233f, 262f, 291f).forEachIndexed { i, x -> drawCircle(ac.a(if (i == 0) .9f else .2f + .8f * b.bands[i * 3]), 2.6f, Offset(x, 709f)) }
        }
        // the three rails are level meters
        Wallpaper.PILLS -> listOf(250f, 262f, 274f).forEachIndexed { i, x ->
            val top = H * (1 - .85f * b.bands[i * 3])
            drawLine(ac, Offset(x, H), Offset(x, top), 2.5f); drawCircle(ac, 3f, Offset(x, top))
        }
        // the light plate lifts on the kick
        Wallpaper.SLABS -> translate(260f, 470f - 12 * b.kick) {
            rotate(-24f, Offset.Zero) {
                drawRoundRect(ac.a(.08f * b.kick), Offset(-210f, -130f), Size(420f, 260f), CornerRadius(26f))
                drawRoundRect(ac.a(.15f + .35f * b.kick), Offset(-210f, -130f), Size(420f, 260f), CornerRadius(26f), style = Stroke(2f))
            }
        }
        // the lights in the mist breathe
        Wallpaper.MIST -> listOf(Triple(90f, 260f, 130f), Triple(320f, 520f, 150f), Triple(60f, 640f, 120f), Triple(250f, 60f, 100f)).forEachIndexed { i, (x, y, r) ->
            glow(ac, Offset(x, y), r * 1.4f, .28f * b.bands[i * 2])
        }
        else -> Unit
    }
}

/** The patterns drawn to the screen itself, in its own size. */
private fun DrawScope.onScreen(w: Wallpaper, b: Beat, fg: Color, ac: Color) {
    val bass = b.bands[0]; val dp = density
    when (w) {
        // light runs outward ring by ring from the centre
        Wallpaper.RINGS -> {
            val c = Offset(size.width / 2, size.height * .32f); val step = 39 * dp
            var n = 1
            while (n * step < size.height) {
                val hit = max(0f, 1 - abs(n - b.phase * 14) / 1.5f) * b.kick
                if (hit > .02f) drawCircle(ac.a(.15f + .6f * hit), n * step, c, style = Stroke((1 + hit) * dp))
                n++
            }
        }
        // honeycomb cells light from the middle outward
        Wallpaper.HEX -> {
            val r = 22 * dp; val cw = r * 1.5f; val ch = r * sqrt(3f); val mid = Offset(size.width / 2, size.height / 2)
            var col = 0
            while (col * cw < size.width + r) {
                var y = if (col % 2 == 0) 0f else ch / 2
                while (y < size.height + ch) {
                    val x = col * cw; val d = hypot(x - mid.x, y - mid.y) / (420 * dp)
                    val hit = max(0f, 1 - abs(d - b.phase) * 6) * b.kick
                    if (hit > .05f) {
                        val cell = Path().apply { for (k in 0..5) { val a = PI / 3 * k; val p = Offset(x + r * cos(a).toFloat(), y + r * sin(a).toFloat()); if (k == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; close() }
                        drawPath(cell, ac.a(.25f * hit)); drawPath(cell, ac.a(.3f + .5f * hit), style = Stroke(dp))
                    }
                    y += ch
                }
                col++
            }
        }
        // the same stars as the pattern, twinkling with the high notes
        Wallpaper.STARS -> {
            val rnd = kotlin.random.Random(11)
            repeat(260) { i ->
                // the pattern draws its stars from the same numbers in the same order: alpha, size, place
                val big = rnd.nextFloat() < .06f
                if (!big) rnd.nextFloat()
                val r = (if (big) 1.6f else .5f + rnd.nextFloat()) * dp
                val at = Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height)
                val twinkle = b.bands[5 + i % 3] * (sin(b.time * 9 + i) + 1) / 2
                if (big) drawCircle(ac.a(.3f + .6f * b.bands[4]), r + 1.5f * dp * b.bands[4], at)
                else if (twinkle > .1f) drawCircle(fg.a(.5f * twinkle), r, at)
            }
        }
        // a bright scan line sweeps down once per beat
        Wallpaper.SCAN -> {
            val y = b.phase * size.height; val tall = 40 * dp
            drawRect(Brush.verticalGradient(listOf(ac.a(0f), ac.a(.35f * (.4f + .6f * b.bands[1]))), y - tall, y), Offset(0f, y - tall), Size(size.width, tall))
        }
        // the clouds glow with the bass and the treble
        Wallpaper.NEBULA -> {
            glow(fg, Offset(size.width * .72f, size.height * .28f), size.width * .8f, .15f * bass)
            glow(fg, Offset(size.width * .18f, size.height * .82f), size.width * .6f, .15f * b.bands[6])
        }
        // the accent glow swells and sways
        Wallpaper.AURORA -> {
            val sway = sin(b.time * .8f) * 20 * dp
            glow(ac, Offset(size.width * .15f + sway, size.height * .1f), size.width * 1.1f, .2f * bass)
            glow(ac, Offset(size.width * .3f - sway, size.height * .95f), size.width * .8f, .15f * b.bands[3])
        }
        else -> Unit
    }
}
