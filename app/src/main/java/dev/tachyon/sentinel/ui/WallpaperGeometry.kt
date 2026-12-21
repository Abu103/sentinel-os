package dev.tachyon.sentinel.ui

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

// Shapes of the 1.3 wallpapers, shared by the still picture and the layer that moves with the music, so the two line up.
// Everything is on the 360 × 780 frame. ARCH, DUNES, BLOCKS, PRISM and CORNERS are flat: solid fills in a few stepped
// tones, one part in the accent; with music the accent moves to a random part on every beat.

internal object Arch {
    const val CX = 180f; const val CY = 468f; const val N = 7; const val WIDTH = 17f; const val ACCENT = N - 1
    fun radius(k: Int) = 166f - k * 23
    /** Treble on the outer arch, bass on the inner one. */
    fun band(k: Int) = ((N - 1 - k) / (N - 1f) * 7).roundToInt()
}

internal object Dunes {
    /** Five dunes and the sun behind them: parts 0 to 4 are the dunes, back to front, part 5 the sun, which has the accent. */
    const val SUN_X = 237.6f; const val SUN_Y = 312f; const val SUN_R = 54f; const val LAYERS = 5; const val SUN = LAYERS
    fun base(k: Int) = 780 * .44f + k * 72
    /** Back dunes lighter, front ones darker. */
    fun tone(k: Int) = .26f - k * .055f
    /** The top of dune [k] at [x]: louder makes it taller, [drift] rolls it sideways. */
    fun top(k: Int, x: Float, band: Float, drift: Float): Float {
        val amp = (18 + k * 6) * (1 + .9f * band); val ph = k * 1.9f + drift * (1 + k * .15f)
        return base(k) - amp * (sin(x * (.012f + k * .0016f) + ph) * .7f + sin(x * .031f + ph * 1.7f + k) * .3f)
    }
}

internal object Blocks {
    const val CELL = 50f; const val OX = 180 - 3 * CELL; const val OY = 780 * .56f - 3 * CELL
    class Block(val i: Int, val j: Int, val height: Float, val hot: Boolean) {
        /** How tall it is, 0 to 1: taller blocks are bigger and lighter seen from above. */
        val tall get() = (height / 108).coerceIn(0f, 1f)
        /** Its square, louder makes it a little bigger. */
        fun side(band: Float) = CELL * (.34f + .5f * tall) * (1 + .18f * band)
    }
    /** A 6 × 6 city seen from straight above, taller in the middle; about one block in ten takes the accent. */
    val city: List<Block> = run {
        val r = Seeded(17)
        buildList { for (i in 0 until 6) for (j in 0 until 6) add(Block(i, j, 18 + r.next() * 90 * (1 - hypot(i - 2.5f, j - 2.5f) / 5), r.next() < .1f)) }
    }
}

internal object Prism {
    const val PX = 180f; const val PY = 390f; const val SIZE = 96f; const val ACCENT = 3
    val top = floatArrayOf(PX, PY - SIZE); val left = floatArrayOf(PX - SIZE * .95f, PY + SIZE * .62f); val right = floatArrayOf(PX + SIZE * .95f, PY + SIZE * .62f)
    val beamFrom = floatArrayOf(PX - 110, 0f); val beamTo = floatArrayOf(PX - 18, PY - SIZE * .2f)
    val out = floatArrayOf(PX + 10, PY + SIZE * .3f)
    /** The fan's eight bands as start and end angles in radians, one per part of the song. */
    fun band(i: Int) = (.92f + i * .16f).let { it to it + .14f }
}

internal object Corners {
    const val SIDE = 120f
    class Shape(val index: Int, val x: Float, val y: Float, val kind: Float, val corner: Int, val tone: Float) { val accent get() = index == 7 || index == 14 }
    /** A 3 × 7 grid of quarter circles, circles and squares in three greys; two of them take the accent. */
    val grid: List<Shape> = run {
        val r = Seeded(23)
        buildList { for (j in 0 until 7) for (i in 0 until 3) {
            val index = i + j * 3; val kind = r.next(); val corner = (r.next() * 4).toInt()
            add(Shape(index, i * SIDE, j * SIDE - 30, kind, corner, floatArrayOf(.1f, .2f, .32f)[(r.next() * 3).toInt().coerceAtMost(2)]))
        } }
    }
    /** Where a quarter circle's centre sits and where its arc starts, in degrees. */
    fun quarter(s: Shape) = Triple(s.x + (s.corner % 2) * SIDE, s.y + (if (s.corner > 1) SIDE else 0f), floatArrayOf(0f, 90f, 270f, 180f)[s.corner])
}

internal object Disc { const val CX = 367.2f; const val CY = 468f; const val R = 290f; const val MID = (PI * 1.08).toFloat() }
internal object Dot { const val CX = 180f; const val CY = 499.2f; val rings = floatArrayOf(44f, 92f, 150f) }

internal object FineLine {
    /** Where the line sits, and how far the wave can reach above or below it. */
    const val Y = 468f; const val REACH = 56f
    /** The line's height at [x]: flat when still; with music a gentle wave, strongest in the middle. */
    fun y(x: Float, bands: FloatArray?, time: Float): Float {
        if (bands == null) return Y
        val u = (x - 180) / 180; val env = exp(-u * u * 3)
        var v = 0f; for (k in 0 until 4) v += bands[k * 2] * sin(x * (.04f + k * .03f) - time * (4 + k * 2))
        return Y - env * v * 12
    }
}

/** The part that takes the accent on [beat] after [prev], out of [parts]: random, never the same one twice in a row. */
internal fun nextAccent(prev: Int, parts: Int, beat: Int): Int {
    var x = (beat.toLong() * 2654435761L) and 0xFFFFFFFFL; x = x xor (x ushr 15)
    return (prev + 1 + (x * (parts - 1) ushr 32).toInt()) % parts
}

/** The same seeded random as the previews, so each pattern always comes out the same. */
internal class Seeded(private var seed: Long) { fun next(): Float { seed = seed * 16807 % 2147483647; return seed / 2147483647f } }
