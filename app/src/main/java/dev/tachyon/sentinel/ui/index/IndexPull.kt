package dev.tachyon.sentinel.ui.index

import androidx.compose.animation.core.Animatable

/**
 * How far the INDEX sheet is up, 0 (gone) to 1 (open). A swipe up on home moves it with the finger; opening or closing
 * the INDEX any other way (the UNITS handle, back) animates it. Kept outside the screens so home and the sheet share it.
 */
object IndexPull {
    val p = Animatable(0f)
}
