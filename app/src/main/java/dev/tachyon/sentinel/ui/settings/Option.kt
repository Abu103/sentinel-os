package dev.tachyon.sentinel.ui.settings

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import kotlin.math.roundToInt
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.testTag
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.data.searchMatches
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.fold
import dev.tachyon.sentinel.ui.theme.unfold
import dev.tachyon.sentinel.ui.theme.motion
import dev.tachyon.sentinel.ui.theme.contrast
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.stateDescription

/** One choice in a segmented group. [swatch] adds a color square, [font] previews a typeface. */
data class Opt(val text: String, val selected: Boolean, val swatch: Color? = null, val font: FontFamily? = null, val onClick: () -> Unit)

@Composable
fun OptionButton(o: Opt, modifier: Modifier = Modifier) {
    val t = LocalTokens.current
    // picking an option fills it in over a moment instead of snapping
    val fill by animateColorAsState(if (o.selected) t.fg else Color.Transparent, motion(), label = "option")
    val edge by animateColorAsState(if (o.selected) t.fg else t.line(.3f), motion(), label = "option")
    val ink by animateColorAsState(if (o.selected) t.bg else t.soft, motion(), label = "option")
    HudButton(o.onClick, modifier.height(44.dp).background(fill).border(1.dp, edge), label = o.text) {
        Row(Modifier.padding(horizontal = Gap.S), horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
            o.swatch?.let { Box(Modifier.size(8.dp).background(it)) }
            HudText(o.text, size = 10.sp, color = ink, spacing = if (o.font != null) 0.02.em else 0.12.em,
                style = if (o.font != null) TextStyle(fontFamily = o.font) else TextStyle.Default)
        }
    }
}

/** Options laid out in rows of [columns] equal cells. */
@Composable
fun OptionGrid(options: List<Opt>, columns: Int, modifier: Modifier = Modifier) =
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
        for (row in options.chunked(columns)) Row(horizontalArrangement = Arrangement.spacedBy(Gap.Xs)) {
            row.forEach { OptionButton(it, Modifier.weight(1f)) }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }

/** Block header: accent tick, label, hairline to the edge. */
@Composable
fun GroupLabel(text: String) {
    val t = LocalTokens.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Gap.S)) {
        Box(Modifier.size(2.dp, 10.dp).background(LocalAccent.current))
        Caption(text)
        Box(Modifier.weight(1f).height(1.dp).background(t.line(.12f)))
    }
}

@Composable
fun OptionGroup(label: String, options: List<Opt>, columns: Int, modifier: Modifier = Modifier) =
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Gap.S)) { GroupLabel(label); OptionGrid(options, columns) }

fun <T> choices(current: T, vararg options: Pair<T, String>, set: (T) -> Unit) = options.map { (v, text) -> Opt(text, current == v) { set(v) } }

/**
 * An ON/OFF switch: a pill track with a thick ring for a knob that slides across; the track fills with the accent when on.
 * Tap anywhere on its row to flip it.
 */
@Composable
fun HudSwitch(on: Boolean, modifier: Modifier = Modifier) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    // an unhurried slide, so the ring is seen travelling across
    val x by animateFloatAsState(if (on) 1f else 0f, motion(420), label = "switch")
    val track by animateColorAsState(if (on) accent else t.line(.16f), motion(420), label = "track")
    Canvas(modifier.size(52.dp, 30.dp)) {
        val r = size.height / 2
        val ground = track.compositeOver(t.bg)
        // the track sits a pixel inside the ring's edge, so its smoothed rim never shows round the ring as a thin line
        val inset = 1.dp.toPx()
        drawRoundRect(ground, Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset), CornerRadius(r - inset))
        // the ring takes whichever of text or background stands out on the track: light on the dark off track, dark on a light accent
        val ring = switchRing(ground, t.fg, t.bg)
        val at = Offset(r + (size.width - 2 * r) * x, r)
        drawCircle(ring, r, at)
        drawCircle(ground, r * .45f, at)
    }
}

/** A sentence under a setting: small and dim, wrapping onto more lines instead of running off the edge. */
@Composable
fun Note(text: String, modifier: Modifier = Modifier, color: Color = LocalTokens.current.dim) =
    HudText(text, modifier, size = 10.sp, color = color, spacing = 0.08.em, maxLines = 4)

/** The switch knob's color on [track]: [light] or [dark], whichever contrasts more. */
fun switchRing(track: Color, light: Color, dark: Color): Color = if (contrast(light, track) >= contrast(dark, track)) light else dark

/** A setting that is either on or off: its name, and a switch at the end of the row. */
@Composable
fun ToggleRow(label: String, on: Boolean, modifier: Modifier = Modifier, onChange: (Boolean) -> Unit) {
    val t = LocalTokens.current
    HudButton({ onChange(!on) }, modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { stateDescription = if (on) "On" else "Off" }
        .testTag("toggle_" + label.substringBefore(" ·")), label = label) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
            Row(Modifier.weight(1f), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
                Box(Modifier.size(2.dp, 10.dp).background(LocalAccent.current))
                HudText(label, size = 10.sp, color = if (on) t.fg else t.dim, spacing = 0.3.em, maxLines = 2)
            }
            HudSwitch(on)
        }
    }
}

/** Numbered settings section: "01 DISPLAY", a description, then its blocks 24 dp apart. */
@Composable
fun Section(num: String, title: String, desc: String, content: @Composable ColumnScope.() -> Unit) {
    val t = LocalTokens.current
    // the settings search hides sections that do not match and opens the ones that do
    val query = LocalSettingsSearch.current.trim()
    if (query.isNotEmpty() && !searchMatches(query, "$title $desc ${sectionWords[title].orEmpty()}")) return
    // closed by default so the page reads as a short index; tap the title to open
    var open by rememberSaveable(title) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().drawBehind { drawLine(t.line(.12f), Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }.padding(vertical = Gap.L),
        verticalArrangement = Arrangement.spacedBy(Gap.Xl),
    ) {
        HudButton({ open = !open }, Modifier.fillMaxWidth().testTag("section_$title"), label = "${if (open) "Close" else "Open"} $title") {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Gap.S)) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Gap.M)) {
                        HudText(num, size = 11.sp, color = LocalAccent.current)
                        HudText(title, size = 14.sp, display = true, spacing = 0.1.em)
                    }
                    HudText(desc, size = 10.sp, color = t.dim, maxLines = 3)
                }
                val turn by animateFloatAsState(if (open) 180f else 0f, motion(), label = "chevron")
                LineIcon(Icons.DOWN, Modifier.graphicsLayer { rotationZ = turn }, size = 16.dp, color = if (open) LocalAccent.current else t.dim)
            }
        }
        AnimatedVisibility(open || query.isNotEmpty(), enter = unfold(), exit = fold()) {
            Column(verticalArrangement = Arrangement.spacedBy(Gap.Xl), content = content)
        }
    }
}

/** What the settings search box holds; empty shows every section. */
val LocalSettingsSearch = compositionLocalOf { "" }

/** Words for the settings inside each section, so the search finds a section by what it changes. */
private val sectionWords = mapOf(
    "DISPLAY" to "dark mode light mode brightness eyes bedtime sleep night mode red dim schedule theme dark light auto motion animation",
    "PALETTE" to "colours look skin style palette palettes my own custom new editor yours built-in accent color colour catppuccin dracula nord gruvbox tokyo rose pine solarized one everforest herb hex material you dynamic wallpaper colors",
    "CHRONO" to "time hours minutes clock face watch radar sweep blips contacts block orbit dial tape words phrase poster exact binary segment terminal matrix roll slab world times cities zones 24h 12h seconds date format size bigger smaller scale",
    "ATMOS" to "rain sun climate weather temperature celsius fahrenheit city location forecast source provider model accuracy agreement ecmwf gfs icon",
    "HOME" to "home screen main screen meeting appointment schedule media player music dock bar style classic cover slim clock tab expand header hint readouts dock labels next event calendar agenda daily briefing morning summary",
    "VISUALIZER" to "visualiser music spectrum equalizer eq bars mirror wave ring pulse dots beat live audio microphone sensitivity color colour preview",
    "READOUTS" to "direction north percent battery level slots battery power pwr charging net network wifi speed notif notifications steps wx weather storage alarm next calendar fuel gauge bingo heading compass hdg",
    "DOCK" to "favorites favourites dock style brackets rail minimal slots icon size pack color colour monochrome",
    "GESTURES" to "shortcut shortcuts actions swipe up down double tap hold lock signals quick",
    "INDEX" to "app list all apps find folders folder group app icons list apps drawer search sort packages keyboard focus enter launch filters remember alphabet letters scroll strip",
    "HIDDEN UNITS" to "hide hidden apps unhide",
    "SIGNALS" to "dont disturb focus silence stealth unread messages alerts notifications badges dots preview text silent run do not disturb dnd mute quiet",
    "SYSTEM" to "vibrate click beep noise noises audio intro splash upgrade newer download update updates check github new version beta haptics vibration sound sounds ui tap launch fx animation status bar navigation nav bar boot sequence start startup",
    "WALLPAPER" to "picture react pulse beat bass music lock screen android home screen accent pattern image photo background backdrop dots lines grid dim blur",
    "TYPEFACE" to "writing lettering font fonts typeface type display text letters upload custom google sans archivo plex michroma orbitron",
    "IDENTITY" to "rename title unit id name subtitle status live word seconds counter hatch bar header reset defaults",
    "BACKUP" to "transfer new phone move theme code share copy paste look backup export import restore save zip file folder copy",
    "ACCESS" to "allow grant privacy default launcher permissions home app notification access lock accessibility calendar location mobile network restricted",
)

/** Two option groups side by side. */
@Composable
fun Pair2(a: @Composable (Modifier) -> Unit, b: @Composable (Modifier) -> Unit) =
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M)) { a(Modifier.weight(1f)); b(Modifier.weight(1f)) }

/** A stepped slider: a thin track, the filled part in accent and a bracket for the thumb. Drag or tap anywhere on it. */
@Composable
fun HudSlider(label: String, value: Int, range: IntRange, step: Int, unit: String = "", onChange: (Int) -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val change by rememberUpdatedState(onChange)
    val span = (range.last - range.first).toFloat()
    fun at(x: Float, width: Int) = (range.first + (x / width).coerceIn(0f, 1f) * span).let { (it / step).roundToInt() * step }.coerceIn(range)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Caption(label, Modifier.weight(1f))
            HudText("$value$unit", size = 11.sp, spacing = 0.15.em)
        }
        Box(
            Modifier.fillMaxWidth().height(44.dp).testTag("slider_$label")
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), range.first.toFloat()..range.last.toFloat(), range.count() / step - 1)
                    setProgress { v -> change(((v / step).roundToInt() * step).coerceIn(range)); true }
                }
                .pointerInput(range, step) { detectTapGestures { change(at(it.x, size.width)) } }
                .pointerInput(range, step) { detectHorizontalDragGestures { c, _ -> c.consume(); change(at(c.position.x, size.width)) } }
                .drawBehind {
                    val y = size.height / 2; val x = (value - range.first) / span * size.width
                    drawLine(t.line(.3f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                    drawLine(accent, Offset(0f, y), Offset(x, y), 2.dp.toPx())
                    val h = 9.dp.toPx(); val w = 4.dp.toPx(); val s = 1.5.dp.toPx()
                    drawLine(t.fg, Offset(x - w, y - h), Offset(x - w, y + h), s)
                    drawLine(t.fg, Offset(x + w, y - h), Offset(x + w, y + h), s)
                },
        )
    }
}
