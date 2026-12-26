package dev.tachyon.sentinel.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp

/**
 * Width classes for adaptive layouts, in dp of the physical screen (not the scaled layout space).
 * COMPACT is a phone held upright, MEDIUM a small tablet or a phone on its side, EXPANDED a larger tablet.
 */
enum class WidthClass { COMPACT, MEDIUM, EXPANDED }

/** First width that gets two panes. */
const val MEDIUM_MIN_DP = 600f
/** First width that counts as expanded. */
const val EXPANDED_MIN_DP = 840f

/** The width class for [widthDp] dp. */
fun widthClassOf(widthDp: Float): WidthClass = when {
    widthDp >= EXPANDED_MIN_DP -> WidthClass.EXPANDED
    widthDp >= MEDIUM_MIN_DP -> WidthClass.MEDIUM
    else -> WidthClass.COMPACT
}

/** Whether a surface at [widthDp] gets two columns or panes. */
fun isTwoPane(widthDp: Float): Boolean = widthClassOf(widthDp) != WidthClass.COMPACT

/** Physical width in dp from a local (scaled) width and [LocalScale]'s scale factor. */
fun physicalWidthDp(localWidthDp: Float, scale: Float): Float = localWidthDp * if (scale > 0f) scale else 1f

/** The shared window width in physical dp, measured at a root BoxWithConstraints before insets or padding. */
@Composable
fun windowWidthDp(localWidth: Dp): Float = physicalWidthDp(localWidth.value, LocalScale.current)

/** Share of the screen a side page takes on wide screens: full screen on compact and medium, a side column on expanded. */
fun sidePageFraction(widthDp: Float): Float = when (widthClassOf(widthDp)) {
    WidthClass.COMPACT -> 1f
    WidthClass.MEDIUM -> 1f
    WidthClass.EXPANDED -> .42f
}

/** Whether a side page sits in a column beside home (expanded screens) instead of opening full screen. */
fun sidePageInColumn(widthDp: Float): Boolean = widthClassOf(widthDp) == WidthClass.EXPANDED

/** Share of the screen SYSTEM CONFIG's section rail takes on wide screens; full screen on compact. */
fun settingsRailFraction(widthDp: Float): Float = when (widthClassOf(widthDp)) {
    WidthClass.COMPACT -> 1f
    WidthClass.MEDIUM -> .44f
    WidthClass.EXPANDED -> .36f
}

/** Share of the screen the INDEX's controls rail takes on wide screens; full screen on compact. */
fun indexRailFraction(widthDp: Float): Float = when (widthClassOf(widthDp)) {
    WidthClass.COMPACT -> 1f
    WidthClass.MEDIUM -> .42f
    WidthClass.EXPANDED -> .34f
}
