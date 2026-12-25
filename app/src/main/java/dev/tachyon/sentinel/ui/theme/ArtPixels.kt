package dev.tachyon.sentinel.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/**
 * Picks the accent an album cover suggests: the most vivid pixel bright enough to read, or null when the cover is grey,
 * black or too faint, so the picked accent stays.
 */
fun pickArtAccent(argb: IntArray): Color? {
    var best: Color? = null; var bestScore = 0f
    for (p in argb) {
        val a = (p ushr 24) and 0xFF
        if (a < 128) continue
        val r = ((p shr 16) and 0xFF) / 255f; val g = ((p shr 8) and 0xFF) / 255f; val b = (p and 0xFF) / 255f
        val hi = maxOf(r, g, b); val lo = minOf(r, g, b)
        val sat = if (hi > 0f) (hi - lo) / hi else 0f
        if (sat < .25f || hi < .3f) continue
        val score = sat * (.35f + .65f * hi)
        if (score > bestScore) { bestScore = score; best = Color(r, g, b) }
    }
    return best
}

/** [c] moved toward black or white until it stands 3:1 apart from [bg], so the album art's accent reads on the palette. */
fun readableOnBg(c: Color, bg: Color): Color {
    var out = c; var step = 0; val to = if (bg.luminance() > .5f) Color.Black else Color.White
    while (contrast(out, bg) < 3.0 && step++ < 12) out = lerp(out, to, .12f)
    return out
}
