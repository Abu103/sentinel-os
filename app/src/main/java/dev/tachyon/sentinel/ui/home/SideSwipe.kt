package dev.tachyon.sentinel.ui.home

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import kotlinx.coroutines.Job

/** A side page's live position: 0 is home, 1 is the page fully open. [shown] is the target state. */
class SideSlide {
    var value by mutableFloatStateOf(0f)
    var shown by mutableStateOf(false)
    var job: Job? = null
}

/** A modest pull opens a side page; a quick fling opens it from any distance. */
internal const val SIDE_OPEN_AT = .24f
/** Dragging back a third of the screen (or a closing fling) closes an open side page. */
internal const val SIDE_CLOSE_AT = .33f
/** Fling speed in dp/s that counts as a deliberate swipe. */
internal const val SIDE_FLING_DP = 520f

internal fun sideOpens(progress: Float, velocityDp: Float) = progress >= SIDE_OPEN_AT || velocityDp >= SIDE_FLING_DP
internal fun sideStaysOpen(progress: Float, velocityDp: Float) = progress > 1f - SIDE_CLOSE_AT && velocityDp > -SIDE_FLING_DP

/**
 * Home's sideways drag: a rightward drag pulls the left page in, a leftward drag the right one. Progress follows the
 * finger synchronously (no coroutine per motion event); the release uses distance or fling velocity.
 */
internal fun Modifier.homeSideDrag(
    canLeft: Boolean, canRight: Boolean, left: SideSlide, right: SideSlide,
    onGrab: (SideSlide) -> Unit = {}, onRelease: (SideSlide, Boolean) -> Unit,
): Modifier = pointerInput(canLeft, canRight, left, right) {
    val speed = VelocityTracker()
    var side: SideSlide? = null
    detectHorizontalDragGestures(
        onDragStart = { speed.resetTracking(); side = null },
        onDragEnd = {
            side?.let { s ->
                val dir = if (s === left) 1f else -1f
                onRelease(s, sideOpens(s.value, speed.calculateVelocity().x / density * dir))
            }
            side = null
        },
        onDragCancel = {
            side?.let { onRelease(it, false) }
            side = null
            speed.resetTracking()
        },
    ) { c, dx ->
        var s = side
        if (s == null) {
            val pick = when {
                // an open page handles its own drag back to home
                left.shown || right.shown -> null
                dx > 0f && canLeft -> left
                dx < 0f && canRight -> right
                else -> null
            }
            if (pick != null) {
                pick.job?.cancel()
                pick.shown = true
                onGrab(pick)
                side = pick
                s = pick
            }
        }
        if (s != null) {
            c.consume()
            speed.addPosition(c.uptimeMillis, c.position)
            val delta = (if (s === left) dx else -dx) / size.width
            s.value = (s.value + delta).coerceIn(0f, 1f)
        }
    }
}

/** The open side page's drag back toward home: follows the finger and closes on distance or a closing fling. */
internal fun Modifier.sidePageDrag(left: Boolean, side: SideSlide, onRelease: (Boolean) -> Unit, onCancel: () -> Unit): Modifier =
    pointerInput(left, side) {
        val speed = VelocityTracker()
        detectHorizontalDragGestures(
            onDragStart = { speed.resetTracking() },
            onDragEnd = {
                val dir = if (left) 1f else -1f
                onRelease(sideStaysOpen(side.value, speed.calculateVelocity().x / density * dir))
            },
            onDragCancel = { onCancel() },
        ) { c, dx ->
            side.job?.cancel()
            c.consume()
            speed.addPosition(c.uptimeMillis, c.position)
            side.value = (side.value + (if (left) dx else -dx) / size.width).coerceIn(0f, 1f)
        }
    }
