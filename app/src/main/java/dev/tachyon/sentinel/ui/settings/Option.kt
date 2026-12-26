package dev.tachyon.sentinel.ui.settings

import dev.tachyon.sentinel.ui.picked
import dev.tachyon.sentinel.ui.onPicked

import dev.tachyon.sentinel.ui.theme.LocalPt
import dev.tachyon.sentinel.data.tr
import dev.tachyon.sentinel.data.sentence
import dev.tachyon.sentinel.ui.theme.FreshPalettes
import androidx.compose.foundation.shape.CircleShape
import dev.tachyon.sentinel.ui.theme.LocalAccent2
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
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import dev.tachyon.sentinel.ui.theme.Tokens
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.data.searchMatches
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.motion
import dev.tachyon.sentinel.ui.theme.contrast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import dev.tachyon.sentinel.ui.Hatch
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.brackets

/** One choice in a segmented group. [swatch] adds a color square, [font] previews a typeface. */
data class Opt(val text: String, val selected: Boolean, val swatch: Color? = null, val font: FontFamily? = null, val onClick: () -> Unit)

/** One option: a rounded chip on its own, or a plain cell when [joined] into a strip that draws the edge. */
@Composable
fun OptionButton(o: Opt, modifier: Modifier = Modifier, joined: Boolean = false) {
    val t = LocalTokens.current
    // picking an option fills it in over a moment instead of snapping
    val fill by animateColorAsState(if (o.selected) t.fg else if (joined) Color.Transparent else t.panel, motion(), label = "option")
    val edge by animateColorAsState(if (o.selected) t.fg else t.line(.22f), motion(), label = "option")
    val ink by animateColorAsState(if (o.selected) t.bg else t.soft, motion(), label = "option")
    val shape = RoundedCornerShape(if (joined) 0.dp else 5.dp)
    HudButton(o.onClick, modifier.height(44.dp).clip(shape).background(fill).then(if (joined) Modifier else Modifier.border(1.dp, edge, shape)), label = o.text) {
        Row(Modifier.padding(horizontal = Gap.S), horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
            o.swatch?.let { Box(Modifier.size(8.dp).background(it)) }
            HudText(o.text, size = 10.sp, color = ink, spacing = if (o.font != null) 0.02.em else 0.12.em,
                style = if (o.font != null) TextStyle(fontFamily = o.font) else TextStyle.Default)
        }
    }
}

/** Options in rows of [columns] equal cells: one joined strip when they all fit a row, rounded chips when they wrap. */
@Composable
fun OptionGrid(options: List<Opt>, columns: Int, modifier: Modifier = Modifier) {
    if (options.size <= columns) return OptionStrip(options, modifier)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
        for (row in options.chunked(columns)) Row(horizontalArrangement = Arrangement.spacedBy(Gap.Xs)) {
            row.forEach { OptionButton(it, Modifier.weight(1f)) }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** Options as one strip with a rounded edge and hairlines between them; the picked one fills solid. */
@Composable
fun OptionStrip(options: List<Opt>, modifier: Modifier = Modifier) {
    val t = LocalTokens.current; val shape = RoundedCornerShape(6.dp)
    Row(modifier.fillMaxWidth().clip(shape).background(t.panel).border(1.dp, t.line(.22f), shape)) {
        options.forEachIndexed { i, o ->
            val divider = if (i > 0 && !o.selected && !options[i - 1].selected) Modifier.drawBehind { drawLine(t.line(.16f), Offset(0f, 0f), Offset(0f, size.height), 1.dp.toPx()) } else Modifier
            OptionButton(o, Modifier.weight(1f).then(divider), joined = true)
        }
    }
}

/** Block header: accent tick, label, hairline to the edge. */
@Composable
fun GroupLabel(text: String) {
    val t = LocalTokens.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Gap.S)) {
        Box(Modifier.size(2.dp, 10.dp).background(LocalAccent2.current ?: LocalAccent.current))
        Caption(text)
        Box(Modifier.weight(1f).height(1.dp).background(t.line(.12f)))
    }
}

/** A choice: its name, then the options; in a [Group] the picked one is named at the end when the options wrap. */
@Composable
fun OptionGroup(label: String, options: List<Opt>, columns: Int, modifier: Modifier = Modifier, hint: String? = null) =
    if (LocalSeat.current != Seat.GROUP) Column(modifier, verticalArrangement = Arrangement.spacedBy(Gap.S)) { GroupLabel(label); OptionGrid(options, columns); hint?.let { Note(it) } }
    else SettingRow(hint, modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RowLabel(label, Modifier.weight(1f))
            if (options.size > columns) options.firstOrNull { it.selected }?.let { Picked(it.text) }
        }
        OptionGrid(options, columns)
    }

/** Where a setting sits: on its own, straight in a [Group] (where it draws as one row of the card), or inside such a row. */
enum class Seat { ALONE, GROUP, ROW }
val LocalSeat = compositionLocalOf { Seat.ALONE }

/** Settings that belong together on a section's page: a label, then one card with a hairline between each two rows. */
@Composable
fun Group(label: String?, content: @Composable ColumnScope.() -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
    val t = LocalTokens.current
    label?.let { GroupLabel(it) }
    // every row draws a hairline over itself; the rows sit one hairline higher, so the first one hides under the card's edge
    Column(Modifier.fillMaxWidth().card(t.panel, t.line(.14f), true, true).clip(RoundedCornerShape(6.dp)).layout { m, c ->
        val p = m.measure(c); val h = 1.dp.roundToPx()
        layout(p.width, (p.height - h).coerceAtLeast(0)) { p.place(0, -h) }
    }) { CompositionLocalProvider(LocalSeat provides Seat.GROUP) { content() } }
}

/** One setting. In a [Group] it is a padded row with a hairline above; elsewhere a plain column. [hint] is a dim line of help under it. */
@Composable
fun SettingRow(hint: String? = null, modifier: Modifier = Modifier, gap: Dp = Gap.S, content: @Composable ColumnScope.() -> Unit) {
    val t = LocalTokens.current; val seat = LocalSeat.current
    val row = if (seat == Seat.GROUP) Modifier.fillMaxWidth().hairline(t.line(.08f)).padding(14.dp, Gap.M) else Modifier
    Column(modifier.then(row), verticalArrangement = Arrangement.spacedBy(gap)) {
        // what a row holds never becomes a row of its own
        CompositionLocalProvider(LocalSeat provides if (seat == Seat.ALONE) seat else Seat.ROW) { content() }
        hint?.let { Note(it) }
    }
}

/** The hairline along the top of a row. */
fun Modifier.hairline(color: Color) = drawBehind { drawRect(color, size = Size(size.width, 1.dp.toPx())) }

/** A setting's name: plain ink in a [Group], the dim caption elsewhere. */
@Composable
fun RowLabel(text: String, modifier: Modifier = Modifier) =
    if (LocalSeat.current != Seat.ALONE) HudText(text, modifier, size = 10.sp, spacing = 0.24.em, maxLines = 2) else Caption(text, modifier)

/** What is picked, at the end of a setting's name. */
@Composable
fun Picked(text: String) = HudText(text, size = 12.sp, display = true, spacing = 0.04.em)

/** A setting stepped through with arrows: its name, then ‹ value ›. */
@Composable
fun CycleRow(label: String, value: String, step: (Int) -> Unit) = SettingRow {
    val t = LocalTokens.current; val key = RoundedCornerShape(5.dp)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
        RowLabel(label, Modifier.weight(1f))
        HudButton({ step(-1) }, Modifier.size(40.dp).border(1.dp, t.line(.25f), key), label = "Previous $label") { LineIcon(Icons.LEFT, size = 14.dp) }
        Box(Modifier.width(76.dp), Alignment.Center) { Picked(value) }
        HudButton({ step(1) }, Modifier.size(40.dp).border(1.dp, t.line(.25f), key), label = "Next $label") { LineIcon(Icons.RIGHT, size = 14.dp) }
    }
}

/** Blocks 24 dp apart in one card: the pages that keep their own look, and the quick config. */
@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val t = LocalTokens.current
    Column(modifier.fillMaxWidth().card(t.panel, t.line(.14f), true, true).padding(Gap.L), verticalArrangement = Arrangement.spacedBy(Gap.Xl), content = content)
}

/** A button's face in a settings row: rounded, solid ink when [solid], else outlined. */
fun Modifier.face(t: Tokens, solid: Boolean = false, edge: Color = t.line(.3f)): Modifier {
    val shape = RoundedCornerShape(5.dp)
    return fillMaxWidth().height(44.dp).clip(shape).then(if (solid) Modifier.background(t.fg) else Modifier.border(1.dp, edge, shape))
}

fun <T> choices(current: T, vararg options: Pair<T, String>, set: (T) -> Unit) = options.map { (v, text) -> Opt(text, current == v) { set(v) } }

/**
 * An ON/OFF switch: a rounded-square track with a square knob that slides across; the track fills with ink when on.
 * Tap anywhere on its row to flip it.
 */
@Composable
fun HudSwitch(on: Boolean, modifier: Modifier = Modifier) {
    val t = LocalTokens.current
    // an unhurried slide, so the knob is seen travelling across
    val x by animateFloatAsState(if (on) 1f else 0f, motion(380), label = "switch")
    val track by animateColorAsState(if (on) picked() else t.line(.16f).compositeOver(t.bg), motion(380), label = "track")
    Canvas(modifier.size(50.dp, 28.dp)) {
        val pad = 3.dp.toPx(); val knob = size.height - 2 * pad
        drawRoundRect(track, cornerRadius = CornerRadius(6.dp.toPx()))
        if (!on) drawRoundRect(t.line(.15f), cornerRadius = CornerRadius(6.dp.toPx()), style = Stroke(1.dp.toPx()))
        // the knob takes whichever of text or background stands out on the track
        drawRoundRect(switchRing(track, t.fg, t.bg), Offset(pad + (size.width - 2 * pad - knob) * x, pad), Size(knob, knob), CornerRadius(4.dp.toPx()))
    }
}

/** A sentence under a setting: small and dim, wrapping onto more lines instead of running off the edge. */
@Composable
fun Note(text: String, modifier: Modifier = Modifier, color: Color = LocalTokens.current.dim) =
    HudText(sentence(if (LocalPt.current) tr(text) else text), modifier, size = 11.sp, color = color, spacing = 0.02.em, maxLines = 4)

/** The switch knob's color on [track]: [light] or [dark], whichever contrasts more. */
fun switchRing(track: Color, light: Color, dark: Color): Color = if (contrast(light, track) >= contrast(dark, track)) light else dark

/** A setting that is either on or off: its name, and a switch at the end of the row. */
@Composable
fun ToggleRow(label: String, on: Boolean, modifier: Modifier = Modifier, hint: String? = null, tag: String? = null, onChange: (Boolean) -> Unit) {
    val t = LocalTokens.current; val rows = LocalSeat.current != Seat.ALONE
    HudButton({ onChange(!on) }, modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { stateDescription = if (on) "On" else "Off" }
        .testTag(tag ?: ("toggle_" + label.substringBefore(" ·"))), label = label) {
        SettingRow(hint) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                Row(Modifier.weight(1f), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
                    if (!rows) Box(Modifier.size(2.dp, 10.dp).background(LocalAccent2.current ?: LocalAccent.current))
                    HudText(label, size = 10.sp, color = if (on || rows) t.fg else t.dim, spacing = if (rows) 0.24.em else 0.3.em, maxLines = 2)
                }
                HudSwitch(on)
            }
        }
    }
}

/** Which settings page is open (null for the list of sections), and how to open or close one. */
data class SettingsNav(val open: String? = null, val go: (String?) -> Unit = {})
val LocalSettingsNav = compositionLocalOf { SettingsNav() }

/**
 * Numbered settings section. In the list it is one row of its group's card: an icon, "01 DISPLAY" and a description;
 * tapping it opens the section on its own page, its settings in labelled [Group]s, or calls [onOpen] instead.
 */
@Composable
fun Section(num: String, title: String, desc: String, onOpen: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit = {}) {
    val nav = LocalSettingsNav.current
    if (nav.open == title) return SectionPage(num, title, desc, { nav.go(null) }, content)
    if (nav.open != null) return
    // the settings search keeps only the sections that match, each on its own
    val query = LocalSettingsSearch.current.trim()
    // the list itself is SectionTiles; sections draw themselves as rows only for the search
    if (query.isEmpty()) return
    // in Portuguese the section answers to its Portuguese name and description too
    if (!searchMatches(query, "$title $desc ${sectionWords[title].orEmpty()} ${tr(title)} ${tr(desc)}")) return
    val place = sectionGroups.entries.firstNotNullOfOrNull { (group, titles) -> titles.indexOf(title).takeIf { it >= 0 }?.let { Triple(group, it == 0, it == titles.lastIndex) } }
    val (group, first, last) = if (query.isEmpty() && place != null) place else Triple("", true, true)
    SectionRow(num, title, desc, group.takeIf { first && it.isNotEmpty() }, first, last) { if (onOpen != null) onOpen() else nav.go(title) }
}

/** The groups the sections sit in, in order; each group is one card in the list. */
val sectionGroups = linkedMapOf(
    "LOOK" to listOf("DISPLAY", "PALETTE", "CHRONO", "TYPEFACE", "ICONS", "WALLPAPER", "APPEARANCE"),
    "HOME" to listOf("ATMOS", "HOME", "READOUTS", "DOCK", "VISUALIZER"),
    "APPS" to listOf("GESTURES", "INDEX", "HIDDEN UNITS", "SIGNALS"),
    "SYSTEM" to listOf("SYSTEM", "IDENTITY", "BACKUP", "ACCESS", "LANGUAGE"),
)

internal val sectionIcons = mapOf(
    "DISPLAY" to Lucide.DISPLAY, "PALETTE" to Lucide.PALETTE, "CHRONO" to Lucide.CLOCK, "TYPEFACE" to Lucide.TYPE, "ICONS" to Lucide.SHAPES, "WALLPAPER" to Lucide.IMAGE, "APPEARANCE" to Lucide.GRID,
    "ATMOS" to Lucide.ATMOS, "HOME" to Lucide.HOME, "READOUTS" to Lucide.GAUGE, "DOCK" to Lucide.DOCK, "VISUALIZER" to Lucide.VISUALIZER,
    "GESTURES" to Lucide.HAND, "INDEX" to Lucide.LIST, "HIDDEN UNITS" to Lucide.EYE_OFF, "SIGNALS" to Lucide.BELL,
    "SYSTEM" to Lucide.SYSTEM, "IDENTITY" to Lucide.USER, "BACKUP" to Lucide.ARCHIVE, "ACCESS" to Lucide.SHIELD, "LANGUAGE" to Lucide.LANGUAGES,
)

/** One section in the list: a row of its group's card, with the group's label above the first row. */
@Composable
private fun SectionRow(num: String, title: String, desc: String, group: String?, first: Boolean, last: Boolean, onOpen: () -> Unit) {
    val t = LocalTokens.current
    Column(Modifier.padding(top = if (group != null) Gap.L else if (first) Gap.S else 0.dp), verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        group?.let { GroupLabel(it) }
        HudButton(onOpen, Modifier.fillMaxWidth().card(t.panel, t.line(.14f), first, last).testTag("section_$title"), label = "Open $title") {
            Row(Modifier.fillMaxWidth().padding(horizontal = Gap.M, vertical = Gap.M), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).border(1.5.dp, t.line(.2f), RoundedCornerShape(4.dp)), Alignment.Center) {
                    sectionIcons[title]?.let { LineIcon(it, size = 17.dp, stroke = 2f) }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Gap.S)) {
                        HudText(num, size = 9.sp, color = t.mute)
                        HudText(title, size = 13.sp, display = true, spacing = 0.06.em)
                    }
                    HudText(sentence(desc), size = 10.sp, color = t.dim, spacing = 0.02.em, maxLines = 1)
                }
                LineIcon(Lucide.NEXT, size = 15.dp, color = t.mute, stroke = 2f)
            }
        }
    }
}

/** A section on its own page: the back brackets, "01 DISPLAY", its description, the hatch, then its groups. */
@Composable
private fun SectionPage(num: String, title: String, desc: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val t = LocalTokens.current
    Column(Modifier.fillMaxWidth().padding(bottom = Gap.Xl), verticalArrangement = Arrangement.spacedBy(Gap.L)) {
        Row(Modifier.fillMaxWidth().padding(top = Gap.L), Arrangement.spacedBy(Gap.L), Alignment.CenterVertically) {
            HudButton(onBack, Modifier.size(44.dp).brackets(t.fg).testTag("sectionBack"), label = "Back to all settings") { LineIcon(Icons.LEFT) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Gap.S)) {
                    HudText(num, size = 11.sp, color = LocalAccent2.current ?: LocalAccent.current)
                    HudText(title, size = 18.sp, display = true, spacing = 0.06.em)
                }
                HudText(sentence(desc), size = 11.sp, color = t.dim, spacing = 0.02.em, maxLines = 3)
            }
        }
        Hatch(Modifier.width(88.dp), height = 6.dp)
        content()
    }
}

/**
 * One piece of a rounded card: filled, with the card's edge and rounded corners only at its [first] and [last] ends.
 * Pieces stacked one under another share their edges, so a column of them reads as one card with hairlines between.
 */
fun Modifier.card(fill: Color, edge: Color, first: Boolean, last: Boolean): Modifier = drawBehind {
    val r = 6.dp.toPx(); val top = CornerRadius(if (first) r else 0f); val bottom = CornerRadius(if (last) r else 0f)
    val shape = RoundRect(0f, 0f, size.width, size.height, top, top, bottom, bottom)
    drawPath(Path().apply { addRoundRect(shape) }, fill)
    // a piece below another leaves out its top edge, so the two never draw a double line
    clipRect { drawPath(Path().apply { addRoundRect(shape.copy(top = if (first) 0.5.dp.toPx() else -2.dp.toPx(), bottom = size.height - 0.5.dp.toPx())) }, edge, style = Stroke(1.dp.toPx())) }
}

/** What the settings search box holds; empty shows every section. */
val LocalSettingsSearch = compositionLocalOf { "" }

/** Words for the settings inside each section, so the search finds a section by what it changes. */
val sectionWords = mapOf(
    "DISPLAY" to "dark mode light mode brightness eyes bedtime sleep night mode red dim schedule scheduled looks slots look palette wallpaper day night theme dark light auto motion animation feel snappy smooth calm speed paper look grain film noise text size bigger high contrast accessibility readable battery saver save power stripped down oled pure black open from icon behind a sheet blur blurred sheets frosted glass",
    "PALETTE" to "colours look skin style palette palettes favorite favourite favorites star starred my own custom new editor yours built-in accent color colour catppuccin dracula nord tokyo rose pine solarized everforest herb oxocarbon kanagawa moonfly poimandres ayu vitesse everblush hex material you dynamic wallpaper colors",
    "CHRONO" to "time hours minutes clock face watch radar sweep blips contacts block orbit dial tape words phrase poster exact binary segment terminal matrix roll slab world times cities zones 24h 12h seconds date format size bigger smaller scale",
    "ATMOS" to "rain sun climate weather temperature celsius fahrenheit city location forecast source provider model accuracy agreement ecmwf gfs icon page swipe week cities places big sky cards",
    "APPEARANCE" to "aparencia aparência style styles estilo estilos layout home index classic signal deck poster brief bands columns no dock match the home combinar inicio início arsenal accent album art cover music song widgets widget cards weather",
    "HOME" to "home screen main screen meeting appointment schedule media player music dock bar style classic cover slim clock tab expand header minimal full off hint readouts next event calendar agenda daily briefing morning summary tap targets clock app calendar app date weather app layout lock swap dock drag month swipe left search button magnifier beside joined quick note note memo reminder day line ruled today",
    "VISUALIZER" to "visualiser music spectrum equalizer eq bars mirror wave ring pulse dots beat live audio microphone sensitivity color colour preview player classic immerse console vinyl tape orbit tiles peaks led scope bloom cascade",
    "READOUTS" to "direction north percent battery level slots battery power pwr charging net network wifi speed notif notifications steps wx weather storage alarm next calendar heading compass hdg rain uv sunscreen air quality pollution aqi moon phase day passed temp temperature hot ram memory screen time usage style lines pills rings",
    "DOCK" to "favorites favourites dock style brackets rail minimal tray slots icon size labels names swipe action gesture",
    "GESTURES" to "shortcut shortcuts actions swipe up down double tap hold lock signals quick swipe left swipe right side page weather page month agenda page system page checkup page dock swipe across the dock base",
    "INDEX" to "app list all apps find folders folder group app icons list apps drawer half sheet sheet bottom pull handle over home search sort packages keyboard focus enter launch filters remember alphabet letters scroll strip focus search letter auto launch open automatically unique match pause immediate anywhere smart recent recents latest launched history work profile work apps tab",
    "HIDDEN UNITS" to "hide hidden apps unhide",
    "SIGNALS" to "dont disturb focus silence stealth unread messages alerts notifications badges dots preview text silent run do not disturb dnd mute quiet glow edge light flash new signal arrive",
    "SYSTEM" to "vibrate click beep noise noises audio intro splash upgrade newer download update updates check github new version beta haptics vibration sound sounds ui tap animation status bar navigation nav bar boot sequence start startup focus mode focus timer lock apps checkup battery storage temperature",
    "WALLPAPER" to "picture react pulse beat bass music lock screen android home screen accent pattern image photo background backdrop dots lines grid dim blur",
    "TYPEFACE" to "writing lettering font fonts typeface type display text letters upload custom google sans archivo plex michroma orbitron mono round rounded sans geist manrope jakarta figtree onest instrument hanken nunito quicksand comfortaa varela fredoka dosis rubik zen maru martian fira code red hat azeret kode sometype major doto pixel dots",
    "ICONS" to "icon pack packs app icons color colour monochrome nova lawnchair icons icon symbols glyphs keyline stroke outline two-tone duotone fill filled solid sharp rounded corners line weight thin bold custom set themed shape round squircle square",
    "IDENTITY" to "rename title unit id name subtitle status live word seconds counter hatch bar header reset defaults replay tour what's new whats new",
    "BACKUP" to "transfer new phone move theme code share copy paste look backup export import restore save zip file folder copy auto automatic daily schedule",
    "LANGUAGE" to "idioma lingua portugues português portuguese brazil brasil english ingles translation translate locale",
    "ACCESS" to "allow grant privacy default launcher permissions home app notification access lock accessibility calendar location mobile network restricted",
)

/** Two option groups side by side. */
@Composable
fun Pair2(a: @Composable (Modifier) -> Unit, b: @Composable (Modifier) -> Unit) =
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M)) { a(Modifier.weight(1f)); b(Modifier.weight(1f)) }

/** A stepped slider: a thin track, the filled part in ink and a solid handle with grip lines. Drag or tap anywhere on it. */
@Composable
fun HudSlider(label: String, value: Int, range: IntRange, step: Int, unit: String = "", hint: String? = null, onChange: (Int) -> Unit) {
    val t = LocalTokens.current
    val change by rememberUpdatedState(onChange)
    val span = (range.last - range.first).toFloat()
    fun at(x: Float, width: Int) = (range.first + (x / width).coerceIn(0f, 1f) * span).let { (it / step).roundToInt() * step }.coerceIn(range)
    SettingRow(hint, gap = 2.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            RowLabel(label, Modifier.weight(1f))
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
                    drawLine(t.line(.3f), Offset(0f, y), Offset(size.width, y), 2.dp.toPx())
                    drawLine(t.fg, Offset(0f, y), Offset(x, y), 2.dp.toPx())
                    // the handle stays inside the track's ends
                    val w = 9.dp.toPx(); val h = 13.dp.toPx(); val cx = x.coerceIn(w, size.width - w)
                    drawRoundRect(t.fg, Offset(cx - w, y - h), Size(2 * w, 2 * h), CornerRadius(4.dp.toPx()))
                    val g = 2.dp.toPx(); val l = 5.dp.toPx()
                    for (dx in listOf(-g, g)) drawLine(t.bg, Offset(cx + dx, y - l), Offset(cx + dx, y + l), 1.5.dp.toPx())
                },
        )
    }
}

/**
 * Where a palette came from, as a small pill beside its name: SENTINEL (and NEW) for the ones that come with the launcher,
 * in a quiet outline, and CUSTOM for yours, in the accent with a dot, like REACTIVE on the wallpapers.
 */
@Composable
fun SourceTag(text: String, loud: Boolean = false) {
    val t = LocalTokens.current; val tint = if (loud) LocalAccent.current else t.dim
    Row(Modifier.border(1.dp, if (loud) tint else t.line(.3f), RoundedCornerShape(50)).padding(start = 5.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
        Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
        Box(Modifier.size(4.dp).background(tint, CircleShape))
        HudText(text, size = 7.sp, color = tint, spacing = 0.2.em)
    }
}

/** The tags for a palette: CUSTOM for one of yours, else SENTINEL, with NEW while it is fresh. */
@Composable
fun SourceTags(name: String, custom: Boolean) {
    if (custom) SourceTag("CUSTOM", loud = true)
    else { SourceTag("SENTINEL"); if (name in FreshPalettes) SourceTag("NEW") }
}
