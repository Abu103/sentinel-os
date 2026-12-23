package dev.tachyon.sentinel.data

import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin

// WAVE and GLOW left in 1.3 (a phone that used one loads BARS); MIRROR came back, redrawn, with the five after it
enum class VizStyle { BARS, RING, PULSE, DOTS, CAPSULES, CURVE, HOP, LEVEL, PEAKS, MIRROR, LED, SCOPE, BLOOM, CASCADE }

/** Styles new in 1.3, tagged in the picker. */
val NewVizStyles = setOf(VizStyle.PEAKS, VizStyle.MIRROR, VizStyle.LED, VizStyle.SCOPE, VizStyle.BLOOM, VizStyle.CASCADE)

/** The calm styles: few soft shapes that ease up and settle slowly instead of snapping to the beat. */
val VizStyle.calm get() = this in setOf(VizStyle.CAPSULES, VizStyle.CURVE, VizStyle.HOP, VizStyle.LEVEL, VizStyle.BLOOM)

/** The round styles, which need a taller strip in the player to read as shapes. */
val VizStyle.round get() = this in setOf(VizStyle.RING, VizStyle.PULSE, VizStyle.BLOOM)

/** Averages [levels] into [k] even groups, written into [out], lifted so slow easing still shows the moves. */
fun groupLevels(levels: FloatArray, k: Int, out: FloatArray = FloatArray(k)): FloatArray {
    for (i in 0 until k) {
        val from = i * levels.size / k; val to = maxOf(from + 1, (i + 1) * levels.size / k)
        var sum = 0f; for (j in from until to) sum += levels[j]
        out[i] = lift(sum / (to - from))
    }
    return out
}

/** Drops the floor of quiet sound and stretches the rest, for the calm styles. */
fun lift(v: Float) = ((v - .12f) * 1.7f).coerceIn(0f, 1f)

/** BEAT follows the music's playback with no permission; LIVE reads the real sound (microphone permission). */
enum class VizSource { BEAT, LIVE }

enum class VizGain(val k: Float) { LOW(.7f), MID(1f), HIGH(1.4f) }

/** ACCENT bars, TEXT-colored bars, or DUAL: text color with accent peaks. */
enum class VizColor { ACCENT, TEXT, DUAL }

/**
 * Levels when no real audio is read: a 128 BPM kick in the lows, shimmer in the highs; near flat when paused.
 * Written into [out], so the player can reuse one array every frame.
 */
fun beatLevels(t: Double, n: Int, playing: Boolean, out: FloatArray = FloatArray(n)): FloatArray {
    val kick = exp(-((t * 128 / 60) % 1.0) * 4).toFloat()
    for (i in 0 until n) {
        val low = (1f - i.toFloat() / n).pow(1.5f)
        val shimmer = ((sin(t * (3 + i * .7) + i * 1.3) + 1) / 2).toFloat() * .35f
        out[i] = if (playing) (.12f + .6f * kick * low + shimmer).coerceIn(0f, 1f) else .06f
    }
    return out
}

/**
 * Android's Visualizer FFT (bytes: r0, r[n/2], then re/im pairs) folded into [n] log-spaced bands, 0..1.
 * Log spacing gives bass and voice their own bands instead of crowding them into the first few.
 */
fun fftToBands(fft: ByteArray, n: Int, gain: Float = 1f, out: FloatArray = FloatArray(n)): FloatArray {
    val bins = fft.size / 2
    fun mag(k: Int) = if (k == 0) kotlin.math.abs(fft[0].toFloat()) else hypot(fft[2 * k].toFloat(), fft[2 * k + 1].toFloat())
    val top = ln(bins.toDouble())
    for (b in 0 until n) {
        val from = exp(top * b / n).toInt().coerceIn(1, bins - 1); val to = exp(top * (b + 1) / n).toInt().coerceIn(from + 1, bins)
        var peak = 0f
        for (k in from until to) peak = maxOf(peak, mag(k))
        out[b] = (ln(1f + peak) / ln(1f + 128f) * gain).coerceIn(0f, 1f)
    }
    return out
}

/** True when the read audio has nothing in it: zeros or a whisper of noise, never real music. */
fun isSilent(bands: FloatArray) = bands.all { it < .2f }

/** Fast rise, slow fall, so bars snap up with a hit and settle back down. */
fun smooth(prev: FloatArray, next: FloatArray, rise: Float = .6f, fall: Float = .15f, out: FloatArray = FloatArray(next.size)): FloatArray {
    for (i in next.indices) { val p = prev.getOrElse(i) { 0f }; out[i] = p + (next[i] - p) * if (next[i] > p) rise else fall }
    return out
}
