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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import dev.tachyon.sentinel.data.Wallpaper
import dev.tachyon.sentinel.data.beatLevels
import dev.tachyon.sentinel.data.fftToBands
import dev.tachyon.sentinel.data.isSilent
import dev.tachyon.sentinel.system.AudioViz
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.exp
import kotlin.math.max

/** The music as the wallpapers hear it: eight smoothed bands (bass first), the kick, and where the beat is. */
class Beat {
    val bands = FloatArray(8)
    var kick = 0f
    /** 0 to 1 through the current beat, and how many beats have passed. */
    var phase = 0f
    var count = 0
    var time = 0f
    /** How far this frame moves each part's share of the accent toward where the accent is now. */
    var ease = 0f
    private val accents = HashMap<Wallpaper, Accent>()

    private class Accent(val share: FloatArray, var at: Int, var beat: Int)

    /**
     * Each of [parts]' share of the accent this frame, 0 to 1. It starts on the [still] parts, then moves to a random part on
     * every beat and glides there, so it never jumps.
     */
    fun accent(w: Wallpaper, parts: Int, still: (Int) -> Boolean): FloatArray {
        val a = accents.getOrPut(w) { Accent(FloatArray(parts) { if (still(it)) 1f else 0f }, (0 until parts).firstOrNull(still) ?: 0, count) }
        if (a.beat != count) { a.at = nextAccent(a.at, parts, count); a.beat = count }
        for (i in 0 until parts) a.share[i] += ((if (i == a.at) 1f else 0f) - a.share[i]) * ease
        return a.share
    }
}

/** Only the newest wallpapers react to music. */
val ReactiveWallpapers = setOf(Wallpaper.LOOP, Wallpaper.TILES, Wallpaper.TIERS, Wallpaper.LANES) + NewWallpapers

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
        var last = 0L
        while (true) withFrameNanos { ns ->
            val t = ns / 1e9; val beats = t * 128 / 60
            beat.ease = if (last == 0L) 0f else 1 - exp(-(ns - last) / 2.2e8).toFloat(); last = ns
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
fun DrawScope.wallpaperMusic(w: Wallpaper, b: Beat, fg: Color, bg: Color, accent: Color, tint: Boolean = false) {
    val k = max(size.width / W, size.height / H)
    withTransform({ translate((size.width - W * k) / 2, (size.height - H * k) / 2); scale(k, k, Offset.Zero) }) {
        if (w in NewWallpapers) newOnFrame(w, b, fg, bg, accent, tint) else onFrame(w, b, fg, bg, accent)
    }
}

private fun Color.a(alpha: Float) = copy(alpha = alpha.coerceIn(0f, 1f))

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
        else -> Unit
    }
}

/**
 * The 1.3 wallpapers' moving part, drawn over the still picture with the same shapes. Where shapes grow (the dunes, the
 * blocks) the whole picture is drawn again on top, so nothing of the still one shows through.
 */
/** Each part's share of the accent; with the accent part off, no part has any. */
private fun accentOf(b: Beat, w: Wallpaper, parts: Int, tint: Boolean, still: (Int) -> Boolean) = if (tint) b.accent(w, parts, still) else FloatArray(parts)

private fun DrawScope.newOnFrame(w: Wallpaper, b: Beat, fg: Color, bg: Color, ac: Color, tint: Boolean) {
    val bass = b.bands[0]; val hot = if (tint) ac else fg
    fun mix(t: Float, to: Color = fg) = lerp(bg, to, t.coerceIn(0f, 1f))
    when (w) {
        // the five flat ones are drawn whole again: each part brightens with its part of the song, and the accent glides to a new part on every beat
        Wallpaper.ARCH -> {
            drawRect(bg, Offset.Zero, Size(W, H))
            val share = accentOf(b, w, Arch.N, tint) { it == Arch.ACCENT }
            for (k in 0 until Arch.N) {
                val r = Arch.radius(k)
                val path = Path().apply { moveTo(Arch.CX - r, H + 20); lineTo(Arch.CX - r, Arch.CY); arcTo(Rect(Arch.CX - r, Arch.CY - r, Arch.CX + r, Arch.CY + r), 180f, 180f, false); lineTo(Arch.CX + r, H + 20) }
                drawPath(path, lerp(mix(.1f + .4f * k / (Arch.N - 1) + .2f * b.bands[Arch.band(k)]), ac, share[k]), style = Stroke(Arch.WIDTH))
            }
        }
        Wallpaper.DUNES -> {
            drawRect(bg, Offset.Zero, Size(W, H))
            val share = accentOf(b, w, Dunes.LAYERS + 1, tint) { it == Dunes.SUN }
            drawCircle(lerp(mix(.6f), ac, share[Dunes.SUN]), Dunes.SUN_R * (1 + .14f * bass), Offset(Dunes.SUN_X, Dunes.SUN_Y))
            for (k in 0 until Dunes.LAYERS) {
                val band = b.bands[(7 - k * 2).coerceAtLeast(0)]
                val path = Path().apply { moveTo(-5f, H + 5); var x = -5f; while (x <= W + 5) { lineTo(x, Dunes.top(k, x, band, b.time * .35f)); x += 5 }; lineTo(W + 5, H + 5); close() }
                drawPath(path, lerp(mix(Dunes.tone(k)), ac, share[k]))
            }
        }
        Wallpaper.BLOCKS -> {
            drawRect(bg, Offset.Zero, Size(W, H))
            val share = accentOf(b, w, Blocks.city.size, tint) { Blocks.city[it].hot }
            Blocks.city.forEachIndexed { n, bl ->
                val band = b.bands[(bl.i + bl.j) % 8]; val side = bl.side(band)
                val at = Offset(Blocks.OX + bl.i * Blocks.CELL + (Blocks.CELL - side) / 2, Blocks.OY + bl.j * Blocks.CELL + (Blocks.CELL - side) / 2)
                drawRoundRect(lerp(mix(.1f + .4f * bl.tall + .2f * band), ac, share[n]), at, Size(side, side), CornerRadius(3f))
            }
        }
        Wallpaper.PRISM -> {
            drawRect(bg, Offset.Zero, Size(W, H))
            val share = accentOf(b, w, 8, tint) { it == Prism.ACCENT }
            drawLine(mix(.5f + .5f * b.kick), Offset(Prism.beamFrom[0], Prism.beamFrom[1]), Offset(Prism.beamTo[0], Prism.beamTo[1]), 2f)
            for (i in 0 until 8) {
                val (a0, a1) = Prism.band(i); val (ox, oy) = Prism.out
                drawPath(Path().apply { moveTo(ox, oy); lineTo(ox + cos(a0) * 900, oy + sin(a0) * 900); lineTo(ox + cos(a1) * 900, oy + sin(a1) * 900); close() }, lerp(mix(.1f + .035f * i + .4f * b.bands[i]), ac, share[i]))
            }
            drawPath(Path().apply { moveTo(Prism.top[0], Prism.top[1]); lineTo(Prism.left[0], Prism.left[1]); lineTo(Prism.right[0], Prism.right[1]); close() }, mix(.12f))
        }
        Wallpaper.CORNERS -> {
            drawRect(bg, Offset.Zero, Size(W, H))
            val share = accentOf(b, w, Corners.grid.size, tint) { Corners.grid[it].accent }; val s = Corners.SIDE
            for (sh in Corners.grid) {
                val color = lerp(mix(sh.tone + .2f * b.bands[sh.index % 8]), ac, share[sh.index])
                when {
                    sh.kind < .7f -> { val (cx, cy, start) = Corners.quarter(sh); drawArc(color, start, 90f, true, Offset(cx - s + 4, cy - s + 4), Size(2 * s - 8, 2 * s - 8)) }
                    sh.kind < .85f -> drawCircle(color, s / 2 - 8, Offset(sh.x + s / 2, sh.y + s / 2))
                    else -> drawRect(color, Offset(sh.x + 8, sh.y + 8), Size(s - 16, s - 16))
                }
            }
        }
        // the accent arc grows round the rim with the bass
        Wallpaper.DISC -> {
            val r = Disc.R + 14; val sweep = Math.toDegrees((.5f + 1.1f * bass).toDouble()).toFloat(); val mid = Math.toDegrees(Disc.MID.toDouble()).toFloat()
            drawArc(if (tint) ac else mix(.8f), mid - sweep / 2, sweep, false, Offset(Disc.CX - r, Disc.CY - r), Size(2 * r, 2 * r), style = Stroke(3f, cap = StrokeCap.Round))
        }
        // a ring goes out on every beat; the dot beats on the kick
        Wallpaper.DOT -> {
            val c = Offset(Dot.CX, Dot.CY)
            drawCircle(hot.a(.5f * (1 - b.phase)), 10 + b.phase * 170, c, style = Stroke(1.5f))
            drawCircle(Brush.radialGradient(listOf(hot.a(.5f * b.kick), hot.a(0f)), c, 30f), 30f, c)
            drawCircle(if (tint) ac else mix(.85f), 7 + 4 * b.kick, c)
        }
        // the line becomes the song's wave; the accent segment flares on the kick
        Wallpaper.LINE -> {
            // the still line and its shade are covered and drawn again, so the flat line never shows under the wave
            drawRect(bg, Offset(0f, FineLine.Y - FineLine.REACH), Size(W, FineLine.REACH + 220))
            drawRect(Brush.verticalGradient(listOf(fg.a(.07f), fg.a(0f)), FineLine.Y, FineLine.Y + 220), Offset(0f, FineLine.Y), Size(W, 220f))
            fun wave(from: Float, to: Float) = Path().apply { var x = from; moveTo(x, FineLine.y(x, b.bands, b.time)); while (x < to) { x += 3; lineTo(x, FineLine.y(x, b.bands, b.time)) } }
            drawPath(wave(0f, W), fg.a(.55f), style = Stroke(1.5f))
            drawPath(wave(W / 2 - 30, W / 2 + 30), hot, style = Stroke(2.5f, cap = StrokeCap.Round))
        }
        else -> Unit
    }
}
