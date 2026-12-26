package dev.tachyon.sentinel.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalAccent2
import dev.tachyon.sentinel.ui.theme.LocalTokens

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
