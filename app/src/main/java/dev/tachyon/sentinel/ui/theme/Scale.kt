package dev.tachyon.sentinel.ui.theme

import android.util.DisplayMetrics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/** The screen every layout is drawn for, in dp at the phone's default display size. */
const val BASE_WIDTH_DP = 363f
const val BASE_HEIGHT_DP = 778f

/**
 * How much bigger or smaller everything is drawn on a screen of [widthPx] × [heightPx] at [stableDensity] (px per dp at
 * the default display size): small phones shrink a little, big ones grow a little, and short screens shrink to fit
 * their height. Sideways, the short side counts as the width.
 */
fun screenScale(widthPx: Int, heightPx: Int, stableDensity: Float): Float {
    val w = minOf(widthPx, heightPx) / stableDensity; val h = maxOf(widthPx, heightPx) / stableDensity
    return minOf(w / BASE_WIDTH_DP, h / BASE_HEIGHT_DP).coerceIn(.85f, 1.25f)
}

/** The scale in use, for code that measures the screen itself in place of its own box. */
val LocalScale = staticCompositionLocalOf { 1f }

/**
 * Draws [content] at the screen's scale: every dp and sp in the app grows or shrinks together, so each layout keeps the
 * proportions it has on a 363 dp phone. The phone's display size and font size settings still apply on top.
 */
@Composable
fun AdaptiveScale(content: @Composable () -> Unit, text: Float = 1f) {
    val d = LocalDensity.current; val conf = LocalConfiguration.current; val ctx = LocalContext.current
    val k = remember(conf) { ctx.resources.displayMetrics.let { screenScale(it.widthPixels, it.heightPixels, DisplayMetrics.DENSITY_DEVICE_STABLE / 160f) } }
    CompositionLocalProvider(LocalDensity provides Density(d.density * k, d.fontScale * text), LocalScale provides k, content = content)
}
