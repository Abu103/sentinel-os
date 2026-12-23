package dev.tachyon.sentinel.ui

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
import androidx.compose.ui.graphics.compositeOver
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

val Settings.soft get() = look == AppLook.SOFT

/** A soft panel: the text color at 6 % laid on the background, so it stays solid over a wallpaper; no outline. */
@Composable
fun Modifier.softPanel(radius: Dp = 18.dp): Modifier = LocalTokens.current.let { t -> clip(RoundedCornerShape(radius)).background(t.line(.06f).compositeOver(t.bg)) }

/** An icon on a small tile tinted in the accent; [hot] fills it with the accent for things that need you. */
@Composable
fun LitIcon(path: String, size: Dp = 30.dp, hot: Boolean = false, modifier: Modifier = Modifier) {
    val accent = LocalAccent.current
    Box(modifier.size(size).clip(RoundedCornerShape(size * .32f)).background(if (hot) accent else accent.copy(alpha = .16f)), Alignment.Center) {
        LineIcon(path, size = size * .5f, color = if (hot) LocalTokens.current.bg else accent, stroke = 2f)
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
