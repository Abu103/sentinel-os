package dev.tachyon.sentinel.ui.index

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.FocusLook
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.home.AppIcon
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.motion

/**
 * FOCUS SEARCH: only the apps under [letter], big, over the list. [held] while the finger is still on the strip (slide off onto an app
 * to open it); after it lets go the panel stays, tap to open, ALL UNITS to go back. Each app writes where it sits into [spots],
 * so the strip can tell which one the finger is over; [hot] is that one.
 */
@Composable
fun BoxScope.FocusPanel(letter: Char, apps: List<AppEntry>, s: Settings, held: Boolean, hot: String?, icon: (String) -> ImageBitmap?,
                        spots: MutableMap<String, Rect>, onOpen: (String) -> Unit, onAll: () -> Unit) {
    val t = LocalTokens.current
    // each letter slides in a little, so a change reads as a change
    val enter = remember(letter) { Animatable(0f) }; val spec = motion<Float>(220)
    LaunchedEffect(letter) { enter.animateTo(1f, spec) }
    // taps on the panel's empty space stay on the panel, never reaching the list under it
    Column(Modifier.matchParentSize().padding(start = Gap.Page, end = StripWidth + Gap.S).pointerInput(Unit) { detectTapGestures { } }.testTag("focusPanel")) {
        Row(Modifier.padding(bottom = Gap.M), Arrangement.spacedBy(Gap.M), Alignment.Bottom) {
            HudText("$letter", size = 84.sp, display = true, spacing = (-0.02).em)
            Column(Modifier.padding(bottom = Gap.S), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HudText(if (apps.isEmpty()) "EMPTY" else "${apps.size} UNIT${if (apps.size > 1) "S" else ""}", size = 8.sp, color = t.dim, spacing = 0.2.em)
                HudText(if (held) "SLIDE OFF THE STRIP TO PICK" else "TAP ONE TO OPEN", size = 8.sp, color = t.dim, spacing = 0.2.em)
            }
        }
        // the apps take all the room left, scrolling if a letter has more than fits
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).graphicsLayer { alpha = enter.value; translationY = (1 - enter.value) * 8.dp.toPx() },
            verticalArrangement = Arrangement.spacedBy(if (s.focusLook == FocusLook.TILES) Gap.S else 2.dp)) {
            if (apps.isEmpty()) HudText("NOTHING UNDER $letter · SLIDE ON FOR THE NEXT LETTER", size = 9.sp, color = t.dim, spacing = 0.2.em, maxLines = 2)
            else if (s.focusLook == FocusLook.TILES) apps.chunked(PerRow).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { a -> Spot(a, s, a.key == hot, icon, spots, onOpen, Modifier.weight(1f), tile = true) }
                    repeat(PerRow - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            else apps.forEach { a -> Spot(a, s, a.key == hot, icon, spots, onOpen, Modifier.fillMaxWidth(), tile = false) }
        }
        if (!held) {
            HudButton(onAll, Modifier.padding(vertical = Gap.M).height(40.dp).softPanel(13.dp).testTag("focusAll"), label = "All units") {
                Row(Modifier.padding(horizontal = Gap.L), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
                    LineIcon(Lucide.GRID, size = 13.dp, stroke = 2f); HudText("ALL UNITS", size = 9.sp, spacing = 0.2.em)
                }
            }
        }
    }
}

/** Apps to a row in TILES: four, so a whole letter fits with big icons. */
private const val PerRow = 4

/** One app in the panel: its icon with no block behind it, its name under (tiles) or beside it (rows); the hot one grows inside a ring. */
@Composable
private fun Spot(a: AppEntry, s: Settings, hot: Boolean, icon: (String) -> ImageBitmap?, spots: MutableMap<String, Rect>, onOpen: (String) -> Unit, modifier: Modifier, tile: Boolean) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val grow by animateFloatAsState(if (hot) 1.12f else 1f, motion(160), label = "hot")
    val size: Dp = if (tile) 58.dp else 50.dp
    val badge = @Composable {
        Box(Modifier.size(size).graphicsLayer { scaleX = grow; scaleY = grow }.drawBehind {
            if (hot) { val gap = 4.dp.toPx(); drawRoundRect(t.fg, Offset(-gap, -gap), Size(this.size.width + 2 * gap, this.size.height + 2 * gap), CornerRadius(this.size.width * .34f), style = Stroke(2.dp.toPx())) }
        }, Alignment.Center) { AppIcon(a.key, s, icon, size) }
    }
    val name = a.label(s)
    HudButton({ onOpen(a.key) }, modifier.onGloballyPositioned { spots[a.key] = it.boundsInRoot() }.testTag("focus_${a.key}"), label = name) {
        if (tile) Column(Modifier.fillMaxWidth().padding(vertical = Gap.Xs), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
            badge(); HudText(name.uppercase(), size = 8.sp, color = if (hot) accent else t.fg, spacing = 0.14.em)
        }
        else Row(Modifier.fillMaxWidth().padding(vertical = Gap.Xs), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
            badge(); HudText(name.uppercase(), Modifier.weight(1f), size = 11.sp, color = if (hot) accent else t.fg, spacing = 0.16.em)
        }
    }
}
