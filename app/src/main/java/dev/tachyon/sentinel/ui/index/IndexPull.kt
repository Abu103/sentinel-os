package dev.tachyon.sentinel.ui.index

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * How far the INDEX sheet is up, 0 (gone) to 1 (open). A swipe up on home moves it with the finger; opening or closing
 * the INDEX any other way (the UNITS handle, back) animates it. Kept outside the screens so home and the sheet share it.
 */
object IndexPull {
    val p = Animatable(0f)
    private var move: Job? = null

    /** Moves the sheet with the finger; a newer move drops one still waiting to run. */
    fun follow(scope: CoroutineScope, to: Float) { move?.cancel(); move = scope.launch { p.snapTo(to.coerceIn(0f, 1f)) } }

    /** Eases to [to], dropping a finger move still waiting first: run late, it would stop the sheet half way and leave it there. */
    suspend fun settle(to: Float, spec: AnimationSpec<Float>) { move?.cancel(); p.animateTo(to, spec) }
}
