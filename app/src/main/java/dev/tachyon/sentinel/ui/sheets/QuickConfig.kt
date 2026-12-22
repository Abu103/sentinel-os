package dev.tachyon.sentinel.ui.sheets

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

typealias Update = ((Settings) -> Settings) -> Unit

/** Quick config sheet: hold on home or tap the clock. */
@Composable
fun QuickConfig(tab: QuickTab, s: Settings, apps: List<AppEntry>, onTab: (QuickTab) -> Unit, onUpdate: Update, onFull: () -> Unit, onClose: () -> Unit) {
    val t = LocalTokens.current
    Sheet(onClose) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
            OptionStrip(QuickTab.entries.map { Opt(it.name, it == tab) { onTab(it) } }, Modifier.weight(1f))
            HudButton(onClose, Modifier.size(44.dp).brackets(t.fg), label = "Done") { LineIcon(Icons.CHECK) }
        }
        Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Gap.L)) {
            Panel { when (tab) {
                QuickTab.CHRONO -> {
                    ChronoFace(s, onUpdate)
                    ChronoFormat(s, onUpdate)
                    ToggleRow("MOTION", s.motion) { v -> onUpdate { it.copy(motion = v) } }
                }
                QuickTab.VIEW -> {
                    OptionGroup("THEME", choices(s.theme, Theme.DARK to "DARK", Theme.LIGHT to "LIGHT", Theme.AUTO to "AUTO") { v -> onUpdate { it.copy(theme = v) } }, 3)
                    FavoritePalettes(s, onUpdate)
                    OptionGroup("MEDIA PLAYER", choices(s.media, MediaMode.OFF to "OFF", MediaMode.BAR to "DOCK BAR", MediaMode.TAB to "CLOCK TAB") { v -> onUpdate { it.copy(media = v) } }, 3)
                    OptionGroup("WALLPAPER", choices(s.wallpaper, *Wallpaper.entries.filter { it != Wallpaper.CUSTOM }.map { it to it.name }.toTypedArray()) { v -> onUpdate { it.copy(wallpaper = v) } }, 4)
                }
                QuickTab.SLOTS -> {
                    Caption("READOUTS UNDER THE CLOCK")
                    s.slots.forEachIndexed { i, r ->
                        Cycler("SLOT 0${i + 1}", r.name, { d -> onUpdate { it.copy(slots = it.slots.toMutableList().apply { this[i] = Readout.entries[Math.floorMod(r.ordinal + d, Readout.entries.size)] }) } })
                    }
                }
                QuickTab.DOCK -> DockEditor(s, apps, onUpdate)
            } }
            HudButton(onFull, Modifier.fillMaxWidth().border(1.dp, t.line(.3f), RoundedCornerShape(6.dp))) { HudText("FULL SYSTEM CONFIG →", size = 10.sp, color = t.soft, spacing = 0.25.em) }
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

@Composable
private fun Cycler(label: String, value: String, step: (Int) -> Unit) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.Xs), Alignment.CenterVertically) {
        Caption(label, Modifier.width(72.dp))
        HudButton({ step(-1) }, Modifier.size(44.dp).border(1.dp, t.line(.3f), RoundedCornerShape(5.dp)), label = "Previous") { LineIcon(Icons.LEFT, size = 14.dp) }
        Box(Modifier.weight(1f).height(44.dp).border(1.dp, t.line(.3f)), Alignment.Center) { HudText(value) }
        HudButton({ step(1) }, Modifier.size(44.dp).border(1.dp, t.line(.3f), RoundedCornerShape(5.dp)), label = "Next") { LineIcon(Icons.RIGHT, size = 14.dp) }
    }
}

/** The starred palettes as tiles: one tap wears a palette with its first accent. */
@Composable
private fun FavoritePalettes(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current; val favs = favorites(s)
    Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        Caption("FAVORITE PALETTES")
        if (favs.isEmpty()) Note("STAR PALETTES IN SETTINGS › PALETTE TO SWITCH BETWEEN THEM HERE")
        else Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(Gap.S)) {
            favs.forEach { f ->
                HudButton({ onUpdate(f.wear) }, Modifier.width(76.dp).testTag("quickFav_${f.key}"), label = "Wear ${f.name}") {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.then(if (f.worn) Modifier.border(2.dp, t.fg, RoundedCornerShape(8.dp)).padding(4.dp) else Modifier.padding(4.dp))) {
                            Tile(f.bg, f.fg, if (f.worn) LocalAccent.current else f.accent, 44.dp)
                        }
                        HudText(f.name, size = 7.sp, color = if (f.worn) t.fg else t.dim, spacing = 0.12.em)
                        if (f.custom) SourceTag("CUSTOM", loud = true) else SourceTag("SENTINEL")
                    }
                }
            }
        }
    }
}
