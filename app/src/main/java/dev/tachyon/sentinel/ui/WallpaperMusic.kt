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
import androidx.compose.ui.graphics.Color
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
}

/** Only the newest wallpapers react to music. */
val ReactiveWallpapers = setOf(Wallpaper.LOOP, Wallpaper.TILES, Wallpaper.TIERS, Wallpaper.LANES)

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
    withTransform({ translate((size.width - W * k) / 2, (size.height - H * k) / 2); scale(k, k, Offset.Zero) }) { onFrame(w, b, fg, bg, accent) }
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
