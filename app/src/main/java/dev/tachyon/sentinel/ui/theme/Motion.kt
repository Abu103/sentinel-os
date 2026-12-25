package dev.tachyon.sentinel.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/** The app's one easing: quick out, soft landing. */
val Ease = CubicBezierEasing(.2f, .8f, .2f, 1f)

/**
 * MOTION FEEL: one number every sheet, page and fade is timed by (SNAPPY 0.7, SMOOTH 1, CALM 1.45). [k] is set by the theme,
 * so code outside composition (a drag letting go, a sheet springing back) reads the same feel.
 */
object Feel {
    @Volatile var k = 1f
    fun ms(base: Int) = (base * k).toInt()
}

/** A tween of [ms] stretched by MOTION FEEL, or no animation at all when MOTION is off. */
@Composable
fun <T> motion(ms: Int = 220): FiniteAnimationSpec<T> = if (LocalMotion.current) tween(Feel.ms(ms), easing = Ease) else snap()

/** Screens and overlays: fade in while rising a little, fade out. */
@Composable
fun rise(): EnterTransition = fadeIn(motion()) + slideInVertically(motion(280)) { it / 24 }

@Composable
fun fade(): ExitTransition = fadeOut(motion(160))

/** Rows that open and close in place. */
@Composable
fun unfold(): EnterTransition = expandVertically(motion()) + fadeIn(motion())

@Composable
fun fold(): ExitTransition = shrinkVertically(motion(180)) + fadeOut(motion(140))

/** Shows [value] when it is not null and keeps the last one on screen while it fades out, so nothing just vanishes. */
@Composable
fun <T : Any> Appear(value: T?, enter: EnterTransition = rise(), exit: ExitTransition = fade(), content: @Composable (T) -> Unit) {
    var last by remember { mutableStateOf(value) }
    if (value != null) last = value
    AnimatedVisibility(value != null, enter = enter, exit = exit) { last?.let { content(it) } }
}
