package dev.tachyon.sentinel.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalAccent2
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.motion

/** Splits [total] down a column: each part gets its minimum, then what's left goes by weight. */
fun ratioSplit(total: Dp, weights: List<Float>, mins: List<Dp>, gap: Dp): List<Dp> {
    val room = total - gap * (weights.size - 1).coerceAtLeast(0) - mins.fold(0.dp) { a, b -> a + b }
    val sum = weights.sum()
    return weights.indices.map { mins[it] + if (sum > 0f && room > 0.dp) room * (weights[it] / sum) else 0.dp }
}

/** BANDS' column of blocks: each as tall as its weight says over its minimum, easing to a new height when the weights change. */
@Composable
fun RatioColumn(keys: List<Any>, weights: List<Float>, mins: List<Dp>, modifier: Modifier = Modifier, gap: Dp = 3.dp, part: @Composable (Int, Modifier) -> Unit) =
    BoxWithConstraints(modifier) {
        val target = ratioSplit(maxHeight, weights, mins, gap)
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            target.forEachIndexed { i, h ->
                key(keys[i]) {
                    val eased by animateDpAsState(h, motion(420), label = "block")
                    part(i, Modifier.fillMaxWidth().height(eased).clipToBounds())
                }
            }
        }
    }

/**
 * A flat block of [color] whose content reads on it: text and lines turn to the block's ink, and the accents too when they'd
 * vanish on it (an accent block), so whatever sits inside it needs no colors of its own.
 */
@Composable
fun OnBlock(color: Color, content: @Composable () -> Unit) {
    val ink = onColor(color)
    val keep = { c: Color -> if (ratio(c, color) < 2.2f) ink else c }
    val t = LocalTokens.current.copy(bg = color, panel = color, fg = ink, dim = ink.copy(alpha = .62f), mute = ink.copy(alpha = .55f), soft = ink.copy(alpha = .8f), ink = ink, edge = Color.Transparent)
    CompositionLocalProvider(LocalTokens provides t, LocalAccent provides keep(LocalAccent.current), LocalAccent2 provides LocalAccent2.current?.let(keep)) { content() }
}
