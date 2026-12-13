package dev.tachyon.sentinel.data

import kotlin.math.sqrt

private val bayer = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)

private fun light(c: Int) = ((c shr 16 and 255) * 299 + (c shr 8 and 255) * 587 + (c and 255) * 114) / 255_000f

/**
 * Redraws a photo's ARGB [px] ([w]×[h]) in two colors: bright parts in [ink], the rest in [bg].
 * DOTS and LINES work in cells of [cell] px, a dot or line growing with the cell's brightness; DITHER is a 4×4 ordered dither.
 */
fun patternize(px: IntArray, w: Int, h: Int, mode: PhotoPattern, ink: Int, bg: Int, cell: Int = 12): IntArray {
    if (mode == PhotoPattern.OFF) return px
    val out = IntArray(px.size)
    if (mode == PhotoPattern.DITHER) {
        val step = (cell / 4).coerceAtLeast(1)
        for (y in 0 until h) for (x in 0 until w) {
            val t = (bayer[(y / step % 4) * 4 + x / step % 4] + .5f) / 16f
            out[y * w + x] = if (light(px[y * w + x]) > t) ink else bg
        }
        return out
    }
    for (cy in 0 until h step cell) for (cx in 0 until w step cell) {
        val x1 = minOf(cx + cell, w); val y1 = minOf(cy + cell, h)
        var sum = 0f
        for (y in cy until y1) for (x in cx until x1) sum += light(px[y * w + x])
        val l = sum / ((x1 - cx) * (y1 - cy))
        val r = cell / 2f * sqrt(l); val mx = cx + cell / 2f; val my = cy + cell / 2f
        for (y in cy until y1) for (x in cx until x1) {
            val on = if (mode == PhotoPattern.DOTS) (x + .5f - mx).let { it * it } + (y + .5f - my).let { it * it } <= r * r
            else y - cy < cell * l
            out[y * w + x] = if (on) ink else bg
        }
    }
    return out
}
