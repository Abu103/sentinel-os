package dev.tachyon.sentinel.data

/** Whether anything opens the weather page: a side swipe, or a tap on the WX readout. */
val Settings.weatherPageUsed get() = Action.WEATHER in listOf(swipeLeft, swipeRight) || wxTap == TapTo.SENTINEL

/** A tap low on a face, under its time, is on the date; round faces are all clock. */
fun tapsDate(y: Float, height: Float, round: Boolean) = !round && y > height * 2 / 3

/** The dock with [a] and [b] trading places; unchanged when either isn't in it. */
fun Settings.swapDock(a: String, b: String): Settings {
    val keys = dockKeys.toMutableList(); val i = keys.indexOf(a); val j = keys.indexOf(b)
    if (i < 0 || j < 0 || i == j) return this
    keys[i] = b; keys[j] = a
    return copy(dock = keys)
}
