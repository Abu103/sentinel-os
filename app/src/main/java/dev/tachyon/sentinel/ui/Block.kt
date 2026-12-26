package dev.tachyon.sentinel.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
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

/** BANDS' sheet and blocks: near white on a light theme, a step up from the background on a dark one, tinted by the palette either way. */
@Composable
fun sheetColor(): Color = LocalTokens.current.let { t -> if (t.bg.luminance() > .5f) lerp(t.bg, Color.White, .7f) else t.fg.copy(alpha = .08f).compositeOver(t.bg) }
