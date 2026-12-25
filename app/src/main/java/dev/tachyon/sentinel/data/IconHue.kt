package dev.tachyon.sentinel.data

/** The colors an app's icon can file under in the INDEX's color filter, each with its swatch (Radix Colors, step 9). */
enum class IconHue(val swatch: Long) {
    RED(0xFFE5484D), ORANGE(0xFFF76B15), YELLOW(0xFFFFC53D), GREEN(0xFF46A758), TEAL(0xFF12A594),
    BLUE(0xFF3E63DD), PURPLE(0xFF8E4EC6), PINK(0xFFD6409F), MONO(0xFF8B8D98),
}

// where each hue starts on the wheel, in degrees; red wraps round past pink
private val starts = listOf(15 to IconHue.ORANGE, 40 to IconHue.YELLOW, 70 to IconHue.GREEN, 160 to IconHue.TEAL,
    195 to IconHue.BLUE, 255 to IconHue.PURPLE, 290 to IconHue.PINK, 345 to IconHue.RED)

private fun hueAt(deg: Float) = starts.lastOrNull { deg >= it.first }?.second ?: IconHue.RED

/**
 * The main color of an icon's ARGB [pixels]: vivid pixels vote for their hue, weighed by how vivid they are;
 * an icon with too little color to speak of (black, white, grey) is MONO.
 */
fun hueOf(pixels: IntArray): IconHue {
    val votes = FloatArray(IconHue.entries.size); var opaque = 0
    for (p in pixels) {
        if (p ushr 24 < 128) continue
        opaque++
        val r = (p shr 16 and 255) / 255f; val g = (p shr 8 and 255) / 255f; val b = (p and 255) / 255f
        val max = maxOf(r, g, b); val span = max - minOf(r, g, b)
        val sat = if (max == 0f) 0f else span / max
        if (sat < .25f || max < .2f) continue
        val h = when (max) { r -> 60 * ((g - b) / span).mod(6f); g -> 60 * ((b - r) / span + 2); else -> 60 * ((r - g) / span + 4) }
        votes[hueAt(h).ordinal] += sat * max
    }
    val best = votes.indices.maxBy { votes[it] }
    // a few colored pixels in a grey icon (a small badge, a notification dot) don't make it colorful
    return if (opaque == 0 || votes[best] < opaque * .12f) IconHue.MONO else IconHue.entries[best]
}
