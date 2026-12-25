package dev.tachyon.sentinel.ui.sheets

import dev.tachyon.sentinel.ui.picked
import dev.tachyon.sentinel.ui.onPicked

import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import dev.tachyon.sentinel.system.readout
import dev.tachyon.sentinel.ui.settings.SourceTag
import androidx.compose.foundation.horizontalScroll
import dev.tachyon.sentinel.ui.settings.Tile
import dev.tachyon.sentinel.ui.theme.favorites
import dev.tachyon.sentinel.data.MAX_CITIES
import dev.tachyon.sentinel.data.WorldCities
import dev.tachyon.sentinel.data.toggleCity
import dev.tachyon.sentinel.system.WeatherSource
import androidx.compose.foundation.background
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import kotlinx.coroutines.launch

import dev.tachyon.sentinel.ui.settings.HudSlider
import dev.tachyon.sentinel.ui.settings.OptionGrid
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.mutableStateOf
import dev.tachyon.sentinel.data.MediaMode
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.QuickTab
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.BlockLayout
import dev.tachyon.sentinel.data.WordsStyle
import dev.tachyon.sentinel.data.DateFmt
import dev.tachyon.sentinel.data.Face
import dev.tachyon.sentinel.data.MAX_DOCK
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Theme
import dev.tachyon.sentinel.data.Wallpaper
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.data.move
import dev.tachyon.sentinel.data.toggleFav
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.settings.Opt
import dev.tachyon.sentinel.ui.settings.OptionStrip
import dev.tachyon.sentinel.ui.settings.Note
import androidx.compose.foundation.shape.RoundedCornerShape
import dev.tachyon.sentinel.ui.settings.OptionGroup
import dev.tachyon.sentinel.ui.settings.Pair2
import dev.tachyon.sentinel.ui.settings.choices
import dev.tachyon.sentinel.ui.settings.ToggleRow
import dev.tachyon.sentinel.ui.settings.Panel
import dev.tachyon.sentinel.ui.settings.SettingRow
import dev.tachyon.sentinel.ui.settings.RowLabel
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import dev.tachyon.sentinel.data.faceScale
import kotlinx.coroutines.delay
import java.time.LocalTime
import androidx.compose.runtime.produceState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.offset
import dev.tachyon.sentinel.ui.theme.motion
import androidx.compose.animation.core.animateDpAsState
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.Hatch

typealias Update = ((Settings) -> Settings) -> Unit

/** Quick config sheet: hold on home or tap the clock. Its four tabs are icon tiles, and each leads with something live. */
@Composable
fun QuickConfig(tab: QuickTab, s: Settings, apps: List<AppEntry>, onTab: (QuickTab) -> Unit, onUpdate: Update, onFull: () -> Unit, onClose: () -> Unit) {
    val t = LocalTokens.current
    Sheet(onClose) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HudText("QUICK CONFIG", size = 16.sp, display = true, spacing = 0.05.em)
                Hatch(Modifier.width(60.dp))
            }
            HudButton(onClose, Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(t.fg), label = "Done") { LineIcon(Icons.CHECK, color = t.bg) }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
            QuickTab.entries.forEach { q -> TabTile(q, q == tab, Modifier.weight(1f)) { onTab(q) } }
        }
        Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Gap.M)) {
            when (tab) {
                QuickTab.CHRONO -> QuickChrono(s, onUpdate)
                QuickTab.VIEW -> QuickView(s, onUpdate)
                QuickTab.SLOTS -> QuickSlots(s, onUpdate)
                QuickTab.DOCK -> Panel { DockEditor(s, apps, onUpdate) }
            }
            HudButton(onFull, Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(t.line(.05f)).testTag("fullConfig"), label = "Full system config") {
                Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                    Lit(Lucide.SYSTEM, 30.dp)
                    HudText("FULL SYSTEM CONFIG", Modifier.weight(1f), size = 10.sp, spacing = 0.18.em)
                    LineIcon(Lucide.CHEVRON_RIGHT, size = 14.dp, color = t.dim, stroke = 2f)
                }
            }
        }
    }
}

private val tabIcons = mapOf(QuickTab.CHRONO to Lucide.CLOCK, QuickTab.VIEW to Lucide.PALETTE, QuickTab.SLOTS to Lucide.GAUGE, QuickTab.DOCK to Lucide.DOCK)

/** A tab as a tile: its icon in the accent over its name; the open one fills in and lifts a little. */
@Composable
private fun TabTile(tab: QuickTab, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val lift by animateDpAsState(if (on) (-2).dp else 0.dp, motion(220), label = "lift")
    HudButton(onClick, modifier.offset(y = lift).height(58.dp).clip(RoundedCornerShape(16.dp)).background(if (on) picked() else t.line(.05f)).testTag("qtab_${tab.name}"), label = tab.name) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            LineIcon(tabIcons.getValue(tab), size = 17.dp, color = if (on) onPicked() else accent, stroke = 2f)
            HudText(tab.name, size = 7.sp, color = if (on) onPicked() else t.fg, spacing = 0.16.em)
        }
    }
}

/** An icon on a soft tile in the accent, like the settings tiles. */
@Composable
private fun Lit(icon: String, size: androidx.compose.ui.unit.Dp) {
    val accent = LocalAccent.current
    Box(Modifier.size(size).clip(RoundedCornerShape(size * .32f)).background(accent.copy(alpha = .16f)), Alignment.Center) { LineIcon(icon, size = size * .52f, color = accent, stroke = 2f) }
}

/** A small tile in a row of choices: filled when picked. */
@Composable
private fun Pick(label: String, on: Boolean, modifier: Modifier, tag: String? = null, height: androidx.compose.ui.unit.Dp = 62.dp, onClick: () -> Unit, top: @Composable (Color) -> Unit) {
    val t = LocalTokens.current
    HudButton(onClick, modifier.height(height).clip(RoundedCornerShape(16.dp)).background(if (on) picked() else t.line(.05f)).then(if (tag != null) Modifier.testTag(tag) else Modifier), label = label) {
        Column(Modifier.fillMaxSize().padding(10.dp), Arrangement.SpaceBetween) {
            top(if (on) onPicked() else t.fg)
            HudText(label, size = 7.sp, color = if (on) onPicked() else t.fg, spacing = 0.16.em, maxLines = 1)
        }
    }
}

@Composable
private fun Label(text: String) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Row(Modifier.padding(top = Gap.S), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Box(Modifier.width(3.dp).height(11.dp).clip(RoundedCornerShape(2.dp)).background(accent))
        HudText(text, size = 9.sp, color = t.dim, spacing = 0.28.em)
        Box(Modifier.weight(1f).height(1.dp).background(t.line(.09f)))
    }
}

/** CHRONO: the clock at its size with the size under it in one card, the worn face (switched by holding the clock on home), then the format and date as tiles. */
@Composable
private fun QuickChrono(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current
    val now by produceState(LocalTime.now()) { while (true) { value = LocalTime.now(); delay(1000) } }
    val hour = if (s.h24) now.hour else (now.hour % 12).let { if (it == 0) 12 else it }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(t.line(.05f)).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        HudText("%02d:%02d".format(hour, now.minute) + if (s.secs) ":%02d".format(now.second) else "", size = ((if (s.secs) 30 else 38) * s.faceScale).sp, display = true, spacing = 0.02.em, maxLines = 1)
        Row(Modifier.testTag("faceHint"), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            HudText(s.face.name, size = 8.sp, spacing = 0.18.em)
            HudText("· HOLD THE CLOCK ON HOME TO SWITCH", size = 7.sp, color = t.dim, spacing = 0.14.em, maxLines = 1)
        }
        SoftSlider("SIZE", s.faceSizes[s.face] ?: 100, 70..130, 5) { v -> onUpdate { it.copy(faceSizes = it.faceSizes + (it.face to v)) } }
    }
    Label("FORMAT")
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        Pick("24H", s.h24, Modifier.weight(1f), "q24", onClick = { onUpdate { it.copy(h24 = !it.h24) } }) { c -> HudText(if (s.h24) "24" else "12", size = 13.sp, color = c, display = true) }
        Pick("SECONDS", s.secs, Modifier.weight(1f), "qSecs", onClick = { onUpdate { it.copy(secs = !it.secs) } }) { c -> HudText(":%02d".format(now.second), size = 13.sp, color = c, display = true) }
        Pick("MOTION", s.motion, Modifier.weight(1f), "qMotion", onClick = { onUpdate { it.copy(motion = !it.motion) } }) { c -> HudText(if (s.motion) "ON" else "OFF", size = 13.sp, color = c, display = true) }
    }
    Label("DATE")
    val today = java.time.LocalDate.now()
    Picks(listOf(DateFmt.DMY to "D.M.Y", DateFmt.ISO to "ISO", DateFmt.OFF to "OFF"), s.date, "qDate", { v -> onUpdate { it.copy(date = v) } }) { v, c ->
        HudText(when (v) { DateFmt.DMY -> "%02d.%02d".format(today.dayOfMonth, today.monthValue); DateFmt.ISO -> "%02d-%02d".format(today.monthValue, today.dayOfMonth); else -> "—" }, size = 13.sp, color = c, display = true)
    }
    if (s.face == Face.BLOCK) { Label("BLOCK LAYOUT"); Picks(listOf(BlockLayout.STACK to "STACKED", BlockLayout.ROW to "IN A ROW"), s.block, "qBlock", { v -> onUpdate { it.copy(block = v) } }) }
    if (s.face == Face.WORDS) { Label("WORDS"); Picks(listOf(WordsStyle.PHRASE to "PHRASE", WordsStyle.POSTER to "POSTER", WordsStyle.EXACT to "EXACT"), s.words, "qWords", { v -> onUpdate { it.copy(words = v) } }) }
    if (s.face == Face.ROLL) Panel {
        ToggleRow("WORLD TIMES", s.showWorld) { v -> onUpdate { it.copy(showWorld = v) } }
        if (s.showWorld) SettingRow { WorldTimes(s, onUpdate) }
    }
}

/** One choice of several as a row of tiles; the picked one fills in. */
@Composable
private fun <T> Picks(options: List<Pair<T, String>>, picked: T, tag: String, onPick: (T) -> Unit, top: @Composable (T, Color) -> Unit = { _, _ -> }) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        options.forEach { (v, name) -> Pick(name, v == picked, Modifier.weight(1f), "${tag}_$name", 54.dp, { onPick(v) }) { c -> top(v, c) } }
    }
}

/** The soft slider of the cards: a thick rounded track filled up to a rounded knob, its name and value above. */
@Composable
private fun SoftSlider(label: String, value: Int, range: IntRange, step: Int, onChange: (Int) -> Unit) {
    val t = LocalTokens.current
    val change by rememberUpdatedState(onChange)
    val span = (range.last - range.first).toFloat()
    fun at(x: Float, width: Int) = (range.first + (x / width).coerceIn(0f, 1f) * span).let { (it / step).roundToInt() * step }.coerceIn(range)
    Column(Modifier.fillMaxWidth().padding(top = Gap.S), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth()) {
            HudText(label, Modifier.weight(1f), size = 7.sp, color = t.dim, spacing = 0.18.em)
            HudText("$value%", size = 7.sp, color = t.dim, spacing = 0.12.em)
        }
        Box(Modifier.fillMaxWidth().height(28.dp).testTag("quickSize")
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), range.first.toFloat()..range.last.toFloat(), range.count() / step - 1)
                setProgress { v -> change(((v / step).roundToInt() * step).coerceIn(range)); true }
            }
            .pointerInput(range, step) { detectTapGestures { change(at(it.x, size.width)) } }
            .pointerInput(range, step) { detectHorizontalDragGestures { c, _ -> c.consume(); change(at(c.position.x, size.width)) } }
            .drawBehind {
                val h = 6.dp.toPx(); val y = (size.height - h) / 2; val kw = 30.dp.toPx(); val kh = 24.dp.toPx()
                val x = ((value - range.first) / span * size.width).coerceIn(kw / 2, size.width - kw / 2)
                drawRoundRect(t.line(.12f), Offset(0f, y), Size(size.width, h), CornerRadius(h / 2))
                drawRoundRect(t.fg, Offset(0f, y), Size(x, h), CornerRadius(h / 2))
                drawRoundRect(t.fg, Offset(x - kw / 2, (size.height - kh) / 2), Size(kw, kh), CornerRadius(9.dp.toPx()))
            })
    }
}

/** VIEW: the theme as three little screens, your favorite palettes as cards in their own colors, the player as tiles. */
@Composable
private fun QuickView(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        listOf(Theme.DARK to "DARK", Theme.LIGHT to "LIGHT", Theme.AUTO to "AUTO").forEach { (theme, name) ->
            Pick(name, s.theme == theme, Modifier.weight(1f), "qTheme_$name", 74.dp, { onUpdate { it.copy(theme = theme) } }) { c ->
                val dark = Color(0xFF050505); val light = Color(0xFFECEBE6)
                Row(Modifier.size(30.dp, 20.dp).clip(RoundedCornerShape(6.dp)).border(1.dp, c.copy(alpha = .25f), RoundedCornerShape(6.dp))) {
                    when (theme) { Theme.DARK -> Box(Modifier.fillMaxSize().background(dark)); Theme.LIGHT -> Box(Modifier.fillMaxSize().background(light))
                        else -> { Box(Modifier.weight(1f).fillMaxHeight().background(dark)); Box(Modifier.weight(1f).fillMaxHeight().background(light)) } }
                }
            }
        }
    }
    Label("FAVORITE PALETTES")
    FavoritePalettes(s, onUpdate)
    Label("MEDIA PLAYER")
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        listOf(Triple(MediaMode.OFF, "OFF", Icons.CLOSE), Triple(MediaMode.BAR, "DOCK BAR", Lucide.DOCK), Triple(MediaMode.TAB, "CLOCK TAB", Lucide.CLOCK)).forEach { (mode, name, icon) ->
            Pick(name, s.media == mode, Modifier.weight(1f), "qMedia_${mode.name}", onClick = { onUpdate { it.copy(media = mode) } }) { c -> LineIcon(icon, size = 15.dp, color = c, stroke = 2f) }
        }
    }
    Label("HOME")
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        Pick(if (s.layoutLock) "LAYOUT LOCKED" else "LAYOUT LOCK", s.layoutLock, Modifier.weight(1f), "qLayoutLock", onClick = { onUpdate { it.copy(layoutLock = !it.layoutLock) } }) { c ->
            LineIcon(if (s.layoutLock) Icons.LOCK else Lucide.LOCK_OPEN, size = 15.dp, color = c, stroke = 2f)
        }
    }
    Label("WALLPAPER")
    Chips(Wallpaper.entries.filter { it != Wallpaper.CUSTOM }, s.wallpaper, "qWall") { v -> onUpdate { it.copy(wallpaper = v) } }
}

/** SLOTS: the three readouts as tiles with what they show now; pick one, then any readout below. */
@Composable
private fun QuickSlots(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current; val ctx = LocalContext.current
    var pick by remember { mutableStateOf(0) }
    val values by produceState(emptyMap<Readout, String>()) { value = withContext(Dispatchers.IO) { Readout.entries.associateWith { readout(it, ctx) } } }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(t.line(.05f)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
            s.slots.forEachIndexed { i, r ->
                Pick(r.name, pick == i, Modifier.weight(1f), "qSlot_$i", 76.dp, { pick = i }) { c ->
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HudText("SLOT 0${i + 1}", size = 6.sp, color = c.copy(alpha = .6f), spacing = 0.16.em)
                        HudText(values[r] ?: "--", size = 13.sp, color = c, display = true, maxLines = 1)
                    }
                }
            }
        }
        Caption("READOUTS UNDER THE CLOCK", Modifier.align(Alignment.CenterHorizontally))
        HudText("PICK WHAT SLOT 0${pick + 1} SHOWS", Modifier.align(Alignment.CenterHorizontally), size = 8.sp, color = LocalAccent.current, spacing = 0.16.em)
    }
    Label("READOUTS")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Readout.entries.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                row.forEach { r ->
                    Pick(r.name, s.slots[pick] == r, Modifier.weight(1f), "qRead_${r.name}", 58.dp, { onUpdate { it.copy(slots = it.slots.toMutableList().apply { this[pick] = r }) } }) { c ->
                        HudText(values[r] ?: "--", size = 11.sp, color = c, display = true, maxLines = 1)
                    }
                }
                repeat(4 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

/** Many choices as small rounded chips that wrap; the picked one fills in. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T : Enum<T>> Chips(options: List<T>, picked: T, tag: String, onPick: (T) -> Unit) {
    val t = LocalTokens.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { v ->
            val on = v == picked
            HudButton({ onPick(v) }, Modifier.height(34.dp).clip(RoundedCornerShape(12.dp)).background(if (on) picked() else t.line(.05f)).testTag("${tag}_${v.name}"), label = v.name) {
                HudText(v.name, Modifier.padding(horizontal = 12.dp), size = 8.sp, color = if (on) onPicked() else t.fg, spacing = 0.16.em)
            }
        }
    }
}

/** The worn face and how it sits: its size, and what only some faces have. */
@Composable
fun ChronoFace(s: Settings, onUpdate: Update) {
    // faces are switched on home by holding the clock, so this only says which one is worn
    SettingRow("SWITCH IT ON HOME · HOLD THE CLOCK", Modifier.fillMaxWidth().testTag("faceHint")) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            RowLabel("FACE", Modifier.weight(1f))
            HudText(s.face.name, size = 13.sp, display = true, spacing = 0.06.em)
        }
    }
    HudSlider("SIZE · ${s.face.name}", s.faceSizes[s.face] ?: 100, 70..130, 5, "%") { v -> onUpdate { it.copy(faceSizes = it.faceSizes + (it.face to v)) } }
    if (s.face == Face.BLOCK) OptionGroup("BLOCK LAYOUT", choices(s.block, BlockLayout.STACK to "STACKED", BlockLayout.ROW to "IN A ROW") { v -> onUpdate { it.copy(block = v) } }, 2)
    if (s.face == Face.ROLL) {
        ToggleRow("WORLD TIMES", s.showWorld) { v -> onUpdate { it.copy(showWorld = v) } }
        if (s.showWorld) SettingRow { WorldTimes(s, onUpdate) }
    }
    if (s.face == Face.WORDS) OptionGroup("WORDS", choices(s.words, WordsStyle.PHRASE to "PHRASE", WordsStyle.POSTER to "POSTER", WordsStyle.EXACT to "EXACT") { v -> onUpdate { it.copy(words = v) } }, 3)
}

/** How the time reads: 24 or 12 hours, seconds and the date. */
@Composable
fun ChronoFormat(s: Settings, onUpdate: Update) {
    OptionGroup("FORMAT", choices(s.h24, true to "24H", false to "12H") { v -> onUpdate { it.copy(h24 = v) } }, 2)
    ToggleRow("SECONDS", s.secs) { v -> onUpdate { it.copy(secs = v) } }
    OptionGroup("DATE", choices(s.date, DateFmt.DMY to "D.M.Y", DateFmt.ISO to "ISO", DateFmt.OFF to "OFF") { v -> onUpdate { it.copy(date = v) } }, 3)
}

/** ROLL's places: a row showing them that opens a search for any city plus a few quick picks; up to four, in the order added. */
@Composable
private fun WorldTimes(s: Settings, onUpdate: Update) {
    var open by remember { mutableStateOf(false) }
    val t = LocalTokens.current
    HudButton({ open = !open }, Modifier.fillMaxWidth().height(44.dp).border(1.dp, if (open) LocalAccent.current else t.line(.3f), RoundedCornerShape(6.dp)).testTag("worldTimes"), label = "World times") {
        Row(Modifier.fillMaxWidth().padding(horizontal = Gap.M), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
            Caption("WORLD TIMES")
            HudText(s.worldTimes.joinToString(" · ") { it.name }, Modifier.weight(1f), size = 10.sp, spacing = 0.1.em)
            LineIcon(if (open) Icons.UP else Icons.DOWN, size = 14.dp, color = t.dim)
        }
    }
    if (open) CitySearch(s, onUpdate)
}

/** A search for any city plus a few quick picks; up to four, in the order added. */
@Composable
internal fun CitySearch(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current; val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("TYPE ANY CITY · UP TO $MAX_CITIES · TAP ONE TO TAKE IT OFF") }
    fun add() {
        val name = query.trim().takeIf { it.isNotEmpty() } ?: return
        if (s.worldTimes.size >= MAX_CITIES) { note = "FULL // $MAX_CITIES MAX · TAKE ONE OFF FIRST"; return }
        note = "LOOKING UP $name…"
        scope.launch {
            val city = WeatherSource.city(name)
            note = if (city == null) "NOT FOUND // CHECK THE NAME OR THE CONNECTION" else "ADDED // ${city.name}"
            if (city != null) { onUpdate { it.toggleCity(city) }; query = "" }
        }
    }
    Row(Modifier.fillMaxWidth().height(44.dp).border(1.dp, t.line(.3f)), verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(query, { query = it }, Modifier.weight(1f).padding(horizontal = Gap.M).testTag("cityField"), singleLine = true,
            textStyle = TextStyle(color = t.fg, fontSize = 13.sp, letterSpacing = 0.1.em, fontFamily = LocalTextFont.current), cursorBrush = SolidColor(t.fg),
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Characters, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { add() }),
            decorationBox = { field -> Box(contentAlignment = Alignment.CenterStart) { if (query.isEmpty()) HudText("CITY NAME", size = 13.sp, color = t.mute, spacing = 0.1.em); field() } })
        HudButton(::add, Modifier.height(44.dp).background(t.fg)) { HudText("ADD", Modifier.padding(horizontal = Gap.L), color = t.bg, spacing = 0.25.em) }
    }
    Caption(note)
    // the places shown first, then quick picks not yet in use
    val options = s.worldTimes + WorldCities.filter { c -> s.worldTimes.none { it.name == c.name } }
    OptionGrid(options.map { c -> Opt(c.name, c in s.worldTimes) { onUpdate { it.toggleCity(c) } } }, 3)
}


/** The starred palettes as cards in their own colors, four across: one tap wears a palette with its first accent. */
@Composable
private fun FavoritePalettes(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current; val favs = favorites(s)
    if (favs.isEmpty()) Note("STAR PALETTES IN SETTINGS › PALETTE TO SWITCH BETWEEN THEM HERE")
    else Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        favs.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                row.forEach { f ->
                    val shape = RoundedCornerShape(16.dp)
                    HudButton({ onUpdate(f.wear) }, Modifier.weight(1f).height(72.dp).clip(shape).background(f.bg).border(if (f.worn) 2.dp else 1.dp, if (f.worn) t.fg else t.line(.12f), shape).testTag("quickFav_${f.key}"), label = "Wear ${f.name}") {
                        Column(Modifier.fillMaxSize().padding(9.dp), Arrangement.SpaceBetween) {
                            HudText("Aa", size = 15.sp, color = f.fg, display = true, spacing = 0.em)
                            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(3.dp)) { Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(2.dp)).background(f.accent)); Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(2.dp)).background(f.fg.copy(alpha = .5f))) }
                            HudText(f.name, size = 6.sp, color = f.fg, spacing = 0.12.em, maxLines = 1)
                        }
                    }
                }
                repeat(4 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}
