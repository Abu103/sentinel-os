package dev.tachyon.sentinel.ui.home

import dev.tachyon.sentinel.data.tr
import dev.tachyon.sentinel.data.round
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.MediaAction
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Track
import dev.tachyon.sentinel.data.clockText
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.Hatch
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** IMMERSE: the art fills the top of the sheet and fades into it, with the title sitting on the fade. */
@Composable
internal fun ColumnScope.ImmersePlayer(track: Track, onMedia: (MediaAction) -> Unit, onOpen: () -> Unit, onClose: () -> Unit, s: Settings?, preview: Boolean) {
    val t = LocalTokens.current
    val at = rememberElapsed(track)
    val art = remember(track.art) { track.art?.asImageBitmap() }
    Box(Modifier.bleed().aspectRatio(1f)) {
        // drawn offscreen so the fade cuts the art itself, down to the sheet behind it
        Box(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
            drawContent(); drawRect(Brush.verticalGradient(.45f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
        }) {
            if (art != null) Image(art, "Album art", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(t.fg.copy(alpha = .1f), t.fg.copy(alpha = .02f)))))
        }
        // a soft shade keeps the caption readable on bright art
        Box(Modifier.fillMaxWidth().fillMaxHeight(.25f).background(Brush.verticalGradient(listOf(t.panel.copy(alpha = .6f), Color.Transparent))))
        Row(Modifier.fillMaxWidth().padding(start = Gap.Page, end = Gap.S, top = Gap.S), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Caption("${if (track.playing) "NOW PLAYING" else "PAUSED"} // ${track.app.uppercase()}", color = t.soft)
            HudButton(onClose, Modifier.size(44.dp), label = "Collapse player") { LineIcon(Icons.DOWN, size = 16.dp) }
        }
        Column(Modifier.align(Alignment.BottomStart).padding(horizontal = Gap.Page), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
            HudText(track.title.ifBlank { tr("UNKNOWN TRACK") }.uppercase(), size = 26.sp, display = true, spacing = 0.02.em, maxLines = 2, raw = true)
            if (track.artist.isNotBlank()) HudText(track.artist.uppercase(), color = t.dim, spacing = 0.15.em, raw = true)
        }
    }
    if (s?.viz == true) Viz(s, track.playing, Modifier.fillMaxWidth().height(if (s.vizStyle.round) 76.dp else 48.dp), preview = preview)
    Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
        Progress(track.progress(at), track.seeker(preview))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Caption(clockText(at)); if (track.duration > 0) Caption(clockText(track.duration)) }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.L, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        Control(MediaAction.PREV, track.playing, 52.dp, onMedia, round = true)
        Control(MediaAction.TOGGLE, track.playing, 68.dp, onMedia, filled = true, round = true)
        Control(MediaAction.NEXT, track.playing, 52.dp, onMedia, round = true)
    }
    PlayerExtras(track, preview)
    HudButton(onOpen, Modifier.fillMaxWidth().height(44.dp)) { HudText("OPEN ${track.app.uppercase()} →", size = 10.sp, color = t.soft, spacing = 0.25.em) }
}

/** CONSOLE: the HUD, tidied: bracketed art, a tick-mark timeline with the time left, and one segmented control bar. */
@Composable
internal fun ColumnScope.ConsolePlayer(track: Track, onMedia: (MediaAction) -> Unit, onOpen: () -> Unit, onClose: () -> Unit, s: Settings?, preview: Boolean) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val at = rememberElapsed(track)
    val art = remember(track.art) { track.art?.asImageBitmap() }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
            Caption("${if (track.playing) "NOW PLAYING" else "PAUSED"} // ${track.app.uppercase()}")
            Hatch(Modifier.width(70.dp), color = accent)
        }
        HudButton(onClose, Modifier.size(44.dp).brackets(t.fg), label = "Collapse player") { LineIcon(Icons.DOWN, size = 16.dp) }
    }
    Box(Modifier.align(Alignment.CenterHorizontally).brackets(t.fg, 14.dp).padding(14.dp).size(232.dp).background(t.fg.copy(alpha = .04f))) {
        if (art != null) Image(art, "Album art", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else HudText(track.title.split(" ").filter { it.isNotBlank() }.take(3).joinToString("") { it.take(1) }.uppercase().ifBlank { "--" },
            Modifier.align(Alignment.Center), size = 48.sp, display = true, color = t.line(.35f), spacing = 0.em, raw = true)
    }
    Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
        HudText(track.title.ifBlank { tr("UNKNOWN TRACK") }.uppercase(), size = 17.sp, spacing = 0.12.em, raw = true)
        if (track.artist.isNotBlank()) Caption(track.artist.uppercase())
    }
    if (s?.viz == true) Viz(s, track.playing, Modifier.fillMaxWidth().height(if (s.vizStyle.round) 76.dp else 48.dp), preview = preview)
    Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        val done = track.progress(at)
        Canvas(Modifier.fillMaxWidth().height(28.dp).testTag("seek").scrub(track.seeker(preview))) {
            val n = 56; val gap = 2.dp.toPx(); val w = (size.width - gap * (n - 1)) / n; val now = (done * n).toInt().coerceIn(0, n - 1)
            for (i in 0 until n) {
                val full = 14.dp.toPx(); val h = if (i == now) full else full * .45f
                drawRect(when { i == now -> accent; i < now -> t.fg; else -> t.line(.17f) }, Offset(i * (w + gap), (size.height + full) / 2 - h), Size(w, h))
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Caption(clockText(at))
            if (track.duration > 0) { Caption("−" + clockText(track.duration - at), color = accent); Caption(clockText(track.duration)) }
        }
    }
    Row(Modifier.fillMaxWidth().height(64.dp).border(1.dp, t.line(.3f))) {
        Segment(MediaAction.PREV, track.playing, 1f, onMedia)
        Box(Modifier.width(1.dp).fillMaxHeight().background(t.line(.3f)))
        Segment(MediaAction.TOGGLE, track.playing, 1.4f, onMedia, filled = true)
        Box(Modifier.width(1.dp).fillMaxHeight().background(t.line(.3f)))
        Segment(MediaAction.NEXT, track.playing, 1f, onMedia)
    }
    PlayerExtras(track, preview)
    HudButton(onOpen, Modifier.fillMaxWidth().height(44.dp)) { HudText("[ OPEN ${track.app.uppercase()} ]", size = 10.sp, color = t.soft, spacing = 0.25.em) }
}

@Composable
private fun RowScope.Segment(action: MediaAction, playing: Boolean, weight: Float, onMedia: (MediaAction) -> Unit, filled: Boolean = false) {
    val t = LocalTokens.current; val (path, label) = action.icon(playing)
    HudButton({ onMedia(action) }, Modifier.weight(weight).fillMaxHeight().then(if (filled) Modifier.background(t.fg) else Modifier), label = label) {
        LineIcon(path, size = 20.dp, color = if (filled) t.bg else t.fg, fill = action == MediaAction.TOGGLE)
    }
}

/** Spreads past the sheet's side padding and up into its top padding, so the art reaches the edges. */
private fun Modifier.bleed() = layout { m, c ->
    val side = Gap.Page.roundToPx(); val top = Gap.L.roundToPx()
    val p = m.measure(c.copy(minWidth = c.maxWidth + 2 * side, maxWidth = c.maxWidth + 2 * side))
    layout(c.maxWidth, (p.height - top).coerceAtLeast(0)) { p.place(-side, -top) }
}
