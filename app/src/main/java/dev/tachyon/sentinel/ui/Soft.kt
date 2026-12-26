package dev.tachyon.sentinel.ui

import dev.tachyon.sentinel.ui.theme.LocalHighContrast
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.border
import androidx.compose.runtime.remember
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppLook
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

// The 1.3 look, shared by home, the INDEX and SIGNALS: the same pieces the settings and quick config are built from.

val Settings.soft get() = look == AppLook.SOFT || look == AppLook.PAPER

internal fun ratio(a: Color, b: Color): Float { val x = a.luminance() + .05f; val y = b.luminance() + .05f; return maxOf(x, y) / minOf(x, y) }

/** [c] laid over this color, as little as it takes to stand [target] apart from it (WCAG contrast ratio), between [from] and [to] alpha. */
private fun Color.towards(c: Color, target: Float, from: Float, to: Float): Color {
    var a = from
    while (a < to && ratio(c.copy(alpha = a).compositeOver(this), this) < target) a += .01f
    return c.copy(alpha = a.coerceAtMost(to)).compositeOver(this)
}

/**
 * The soft panels' fill: the text color laid solid on the background until it stands a fixed contrast apart,
 * so tiles read the same on every palette, light or dark, and on OLED black, and stay solid over a wallpaper.
 */
@Composable
fun softFill(): Color = LocalTokens.current.let { t -> if (LocalHighContrast.current) t.bg else remember(t.bg, t.ink) { softFillFor(t.bg, t.ink) } }

// light text on a darker background needs a stronger step to be seen than dark text on a lighter one
// on OLED black a step that small reads as black, so it takes a bigger one there
internal fun softFillFor(bg: Color, ink: Color) = bg.towards(ink, when { ink.luminance() < bg.luminance() -> 1.11f; bg.luminance() < .002f -> 1.32f; else -> 1.2f }, .03f, .4f)

/** The hairline round a soft tile: a step past its fill, so the edge carries some of the contrast and the fill can stay light. */
internal fun softEdgeFor(bg: Color, ink: Color) = bg.towards(ink, when { ink.luminance() < bg.luminance() -> 1.3f; bg.luminance() < .002f -> 1.7f; else -> 1.55f }, .06f, .6f)

// the edge leans on the accent so every tile carries the palette; an accent too close to the background falls back to the text color
internal fun accentEdgeFor(bg: Color, ink: Color, accent: Color): Color {
    val target = if (ink.luminance() > bg.luminance()) 1.55f else 1.3f
    return bg.towards(accent, target, .06f, .9f).takeIf { ratio(it, bg) >= target } ?: softEdgeFor(bg, ink)
}

/** [accentEdgeFor] for the current theme; OLED keeps its own accent edge. */
@Composable
fun softEdge(): Color = LocalTokens.current.let { t -> val accent = LocalAccent.current; if (t.edge.alpha > 0f) t.edge else remember(t.bg, t.ink, accent) { accentEdgeFor(t.bg, t.ink, accent) } }

/** The soft tile's hairline in [shape]. */
@Composable
fun Modifier.softBorder(shape: Shape): Modifier = border(1.dp, softEdge(), shape)

/** Whichever of the background and text colors reads best on [c]: for text and icons on the accent. */
@Composable
fun onColor(c: Color): Color = LocalTokens.current.let { t -> if (ratio(t.bg, c) >= ratio(t.fg, c)) t.bg else t.fg }

/** The accent when it reads on [on], or the text color when it would not (a pale accent on a light theme). */
@Composable
fun readableAccent(on: Color = softFill()): Color = LocalAccent.current.let { a -> if (ratio(a, on) >= 3f) a else LocalTokens.current.fg }

/** What's picked: a selected tab, chip or switch fills with the accent, so the palette shows wherever you choose something. */
@Composable
fun picked(): Color = LocalAccent.current

/** Text and icons on a [picked] fill. */
@Composable
fun onPicked(): Color = onColor(LocalAccent.current)

/** The accent-tinted tile behind a [LitIcon], for anything else that sits on one (the player bar's levels). */
@Composable
fun litTint(): Color { val accent = LocalAccent.current; val base = softFill(); return remember(accent, base) { base.towards(accent, 1.35f, .14f, .6f) } }

/** A soft panel: [softFill] with its hairline. */
@Composable
fun Modifier.softPanel(radius: Dp = 18.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return clip(shape).background(softFill()).softBorder(shape)
}

/** An icon lit on a small tile filled with the accent, so the palette shows wherever there's an icon; [hot] adds a ring round it for things that need you. */
@Composable
fun LitIcon(path: String, size: Dp = 30.dp, hot: Boolean = false, modifier: Modifier = Modifier, second: Boolean = false) {
    // a readout's badge is a marker: the second accent, unless it needs you
    val accent = if (second && !hot) dev.tachyon.sentinel.ui.theme.fill2() else LocalAccent.current
    Box(modifier.size(size).drawBehind {
        if (hot) { val out = 3.5.dp.toPx(); drawRoundRect(accent, Offset(-out, -out), Size(this.size.width + out * 2, this.size.height + out * 2), CornerRadius(this.size.width * .42f), style = Stroke(1.5.dp.toPx())) }
    }.clip(RoundedCornerShape(size * .32f)).background(accent), Alignment.Center) {
        LineIcon(path, size = size * .5f, color = onColor(accent), stroke = 2f)
    }
}

/** A screen title in the display font with the hatch under it, and whatever sits at its right. */
@Composable
fun SoftTitle(text: String, modifier: Modifier = Modifier, end: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            HudText(text, size = 17.sp, display = true, spacing = 0.05.em)
            Hatch(Modifier.width(60.dp))
        }
        end()
    }
}

/** The square button at a title's right: soft, or solid for the one that finishes. */
@Composable
fun SoftSquare(path: String, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, solid: Boolean = false) {
    val t = LocalTokens.current
    HudButton(onClick, modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(if (solid) t.fg else t.line(.07f)), label = label) {
        LineIcon(path, size = 16.dp, color = if (solid) t.bg else t.fg, stroke = 2f)
    }
}
