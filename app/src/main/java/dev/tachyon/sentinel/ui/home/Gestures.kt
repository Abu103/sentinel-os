package dev.tachyon.sentinel.ui.home

import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.data.Settings
import kotlin.math.abs

enum class Gesture { SWIPE_UP, SWIPE_DOWN, DOUBLE_TAP, HOLD, TWO_DOWN, PINCH }

fun actionFor(g: Gesture, s: Settings): Action = when (g) {
    Gesture.SWIPE_UP -> s.swipeUp
    Gesture.SWIPE_DOWN -> s.swipeDown
    Gesture.DOUBLE_TAP -> s.doubleTap
    Gesture.HOLD -> s.hold
    Gesture.TWO_DOWN -> s.twoDown
    Gesture.PINCH -> s.pinch
}

/**
 * Two fingers: a pinch once they close to 70% of their starting gap (and at least 40 dp nearer),
 * a two-finger swipe down once their middle has moved 60 dp down. Distances in dp.
 */
fun multiFor(startGap: Float, gap: Float, dy: Float): Gesture? = when {
    gap <= startGap * .7f && startGap - gap >= 40f -> Gesture.PINCH
    dy >= 60f && gap > startGap * .7f -> Gesture.TWO_DOWN
    else -> null
}

/**
 * Which swipe a finished drag was, from its distance (dp, up is negative) and end speed (dp/s).
 * A drag past 48 dp counts; so does a quick flick past 16 dp in the same direction.
 */
fun swipeFor(dy: Float, speed: Float): Gesture? = when {
    dy <= -48f || (dy <= -16f && speed <= -400f) -> Gesture.SWIPE_UP
    dy >= 48f || (dy >= 16f && speed >= 400f) -> Gesture.SWIPE_DOWN
    else -> null
}

/** Like [swipeFor], but a swipe that opens the INDEX keeps the firmer 70 dp pull, so it doesn't open by accident. */
fun swipeOn(dy: Float, speed: Float, s: Settings): Gesture? =
    swipeFor(dy, speed)?.takeIf { actionFor(it, s) != Action.INDEX || abs(dy) >= 70f }

/** A sideways pull across the dock: past 48 dp either way, or a quick flick past 16 dp. Distances in dp. */
fun dockSwipeFor(dx: Float, speed: Float): Boolean = abs(dx) >= 48f || (abs(dx) >= 16f && abs(speed) >= 400f)

private val hintKeys = mapOf(Gesture.SWIPE_UP to "↑", Gesture.SWIPE_DOWN to "↓", Gesture.DOUBLE_TAP to "2×", Gesture.HOLD to "HOLD", Gesture.TWO_DOWN to "2↓", Gesture.PINCH to "PINCH")
private val hintNames = mapOf(Action.INDEX to "INDEX", Action.SIGNALS to "SIGNALS", Action.LOCK to "LOCK", Action.QUICK to "CFG", Action.FULL to "SYS", Action.SILENT to "SILENT", Action.NOTE to "SIGNALS NOTE", Action.FOCUS to "FOCUS", Action.SEARCH to "SEARCH")

/** The home hint line, built from the current gesture settings. */
fun hintText(s: Settings): String = Gesture.entries
    .mapNotNull { g -> hintNames[actionFor(g, s)]?.let { "${hintKeys[g]} $it" } }
    .joinToString(" · ")
