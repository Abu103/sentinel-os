package dev.tachyon.sentinel.data

import kotlin.math.roundToInt

/** Battery at or under this reads BINGO on the FUEL gauge, the pilot's word for "time to head home". */
const val BINGO = 15

/** How many of the gauge's [ticks] marks are lit for a battery [level]; any charge lights at least one. */
fun fuelLit(level: Int, ticks: Int = 10) = (level.coerceIn(0, 100) * ticks + 99) / 100

/** While charging, how far the sweep has filled the gauge at [phase] (0 to 1): from the [lit] marks up to all [ticks]. */
fun sweepFill(lit: Int, phase: Float, ticks: Int = 10) = (lit + (phase.coerceIn(0f, 1f) * (ticks + 1 - lit)).toInt()).coerceAtMost(ticks)

/** One of the eight compass points for a heading in degrees. */
fun compassPoint(deg: Float): String = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")[((deg % 360 + 360) % 360 / 45 + .5f).toInt() % 8]

/** The HDG readout: three digits and the point, e.g. "274° W". */
fun headingText(deg: Float) = "${(deg.roundToInt() % 360 + 360) % 360}".padStart(3, '0') + "° " + compassPoint(deg)

/** Moves [from] toward [to] by the share [k], the short way round, so the tape glides instead of jumping at north. */
fun turnToward(from: Float, to: Float, k: Float): Float {
    val d = ((to - from) % 360 + 540) % 360 - 180
    return ((from + d * k) % 360 + 360) % 360
}

/** The next calendar event: when it starts and what it is called. */
data class NextEvent(val begin: Long, val title: String)

/** The NEXT line on home: "14:30 · TEAM SYNC · IN 25 MIN", then hours, then days. */
fun nextEventText(e: NextEvent, now: Long, clock: (Long) -> String): String {
    val mins = ((e.begin - now) / 60_000).coerceAtLeast(0)
    val until = when {
        mins < 1 -> "NOW"
        mins < 60 -> "IN $mins MIN"
        mins < 24 * 60 -> "IN ${mins / 60} H"
        else -> "IN ${mins / 1440} D"
    }
    return listOf(clock(e.begin), e.title.trim().uppercase().take(24), until).filter { it.isNotEmpty() }.joinToString(" · ")
}

/** Where an app's blip sits on the RADAR face: a steady bearing and range from its package, so it stays put. */
fun blipSpot(pkg: String): Pair<Float, Float> {
    val h = pkg.hashCode().toLong() and 0x7fffffff
    return (h % 360).toFloat() to .42f + (h / 360 % 100) / 100f * .5f
}

/** How bright a blip is: full just after the sweep passes over it, fading to nothing a full turn later. */
fun blipGlow(beam: Float, bearing: Float): Float = 1 - ((beam - bearing) % 360 + 360) % 360 / 360f
