package dev.tachyon.sentinel.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.HomeStyle
import dev.tachyon.sentinel.data.IndexStyle
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.dockless
import dev.tachyon.sentinel.data.index
import dev.tachyon.sentinel.data.indexNow
import dev.tachyon.sentinel.data.matchHome
import dev.tachyon.sentinel.data.pickHome
import dev.tachyon.sentinel.data.pickIndex
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.LitIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.SoftSquare
import dev.tachyon.sentinel.ui.SoftTitle
import dev.tachyon.sentinel.ui.home.LocalAppIcon
import dev.tachyon.sentinel.ui.home.SoftLabel
import dev.tachyon.sentinel.ui.home.StyledHome
import dev.tachyon.sentinel.ui.home.previewKit
import dev.tachyon.sentinel.ui.index.IndexScreen
import dev.tachyon.sentinel.ui.onColor
import dev.tachyon.sentinel.ui.sheets.Update
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** APPEARANCE (07), a page of its own like TYPEFACE: the home and the INDEX each as live previews you swipe through and tap. */
@Composable
fun AppearancePage(s: Settings, apps: List<AppEntry>, onUpdate: Update, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val t = LocalTokens.current; val load = LocalAppIcon.current
    val icon = remember(s, load) { { key: String -> load(key, s) } }
    Column(Modifier.fillMaxSize().background(t.bg).safeDrawingPadding().testTag("appearance")) {
        Row(Modifier.fillMaxWidth().padding(horizontal = Gap.Page, vertical = Gap.L), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
            SoftSquare(Icons.LEFT, "Back to settings", onClose)
            SoftTitle("APPEARANCE", Modifier.weight(1f))
        }
        SettingsLivePreview(s, apps)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = Gap.Xl), verticalArrangement = Arrangement.spacedBy(Gap.M)) {
            SoftLabel("HOME STYLE", Modifier.padding(horizontal = Gap.Page), end = s.homeStyle.name)
            LazyRow(contentPadding = PaddingValues(horizontal = Gap.Page), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(HomeStyle.entries) { h ->
                    // a tag row over every home, empty on most, so the previews stay lined up
                    Thumb(h.name, s.homeStyle == h, if (h.dockless) "NO DOCK" else "", "", Modifier.testTag("pickHome_${h.name}"), { onUpdate { it.pickHome(h) } }) {
                        StyledHome(previewKit(s.copy(homeStyle = h), apps, icon))
                    }
                }
            }
            if (s.homeStyle.dockless) Row(Modifier.padding(horizontal = Gap.Page).fillMaxWidth().softPanel(20.dp).padding(12.dp), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                LitIcon(Lucide.DOCK)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HudText("DOCK", size = 9.sp, spacing = 0.16.em)
                    HudText("OFF · ${s.homeStyle.name} HAS NO DOCK · THE UNITS HANDLE STAYS", size = 7.5.sp, color = t.dim, spacing = 0.14.em)
                }
            }
            Box(Modifier.padding(horizontal = Gap.Page)) {
                ToggleRow("DECK WIDGETS", s.deckWidgets, hint = if (s.deckWidgets) "WEATHER, PLAYER AND READOUT CARDS ON THE DECK HOME" else "OFF · DECK SHOWS ITS READOUT PILLS ALONE") { v -> onUpdate { it.copy(deckWidgets = v) } }
            }
            SoftLabel("INDEX STYLE", Modifier.padding(start = Gap.Page, end = Gap.Page, top = Gap.S), end = s.indexNow.name)
            Box(Modifier.padding(horizontal = Gap.Page)) {
                ToggleRow("MATCH THE HOME", s.matchIndex, Modifier.testTag("matchHome"), hint = if (s.matchIndex) "THE INDEX CHANGES WITH THE HOME STYLE" else "YOUR PICK STAYS WHEN THE HOME CHANGES") { v -> onUpdate { it.matchHome(v) } }
            }
            LazyRow(contentPadding = PaddingValues(horizontal = Gap.Page), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(IndexStyle.entries) { i ->
                    Thumb(i.name, s.indexNow == i, null, if (s.homeStyle.index == i) "MADE FOR ${s.homeStyle.name}" else "", Modifier.testTag("pickIndex_${i.name}"), { onUpdate { it.pickIndex(i) } }) {
                        IndexScreen(apps, s, emptyMap(), icon, {}, {}, {}, {}, style = i, preview = true)
                    }
                }
            }
            Box(Modifier.padding(horizontal = Gap.Page)) {
                OptionGroup("SEARCH BAR", choices(s.searchBottom, false to "TOP", true to "BOTTOM") { v -> onUpdate { it.copy(searchBottom = v) } }, 2,
                    hint = "AT THE BOTTOM THE SEARCH SITS IN THUMB REACH, AND EACH INDEX'S FILTERS COME WITH IT")
            }
            Box(Modifier.padding(horizontal = Gap.Page)) {
                Group("TEXT AND CONTRAST") {
                    OptionGroup("TEXT SIZE", choices(s.textScale, 1f to "NORMAL", 1.15f to "BIG", 1.3f to "BIGGER") { v -> onUpdate { it.copy(textScale = v) } }, 3,
                        hint = when (s.textScale) {
                            1.15f -> "15% BIGGER TEXT EVERYWHERE"
                            1.3f -> "30% BIGGER TEXT EVERYWHERE"
                            else -> "THE USUAL TEXT SIZE"
                        })
                    ToggleRow("HIGH CONTRAST", s.highContrast, hint = if (s.highContrast) "BRIGHTER TEXT AND CLEARER LINES" else "OFF · THE USUAL CONTRAST") { v -> onUpdate { it.copy(highContrast = v) } }
                }
            }
            Box(Modifier.padding(horizontal = Gap.Page)) {
                Group("OPENING APPS") {
                    ToggleRow("OPEN FROM THE ICON", s.openFromIcon, hint = if (s.openFromIcon) "APPS GROW OUT OF THE SPOT YOU TAPPED" else "OFF · THE USUAL LAUNCH TRANSITION") { v -> onUpdate { it.copy(openFromIcon = v) } }
                }
            }
            Box(Modifier.padding(horizontal = Gap.Page)) {
                Group("SHEETS") {
                    ToggleRow("BLURRED SHEETS", s.blurSheets, hint = if (s.blurSheets) "SHEETS SIT OVER A FROSTED SCREEN · OFF WITH MOTION OFF" else "OFF · SHEETS SIT OVER A DIM SCREEN") { v -> onUpdate { it.copy(blurSheets = v) } }
                }
            }
            Box(Modifier.padding(horizontal = Gap.Page)) { ScheduledLooksSection(s, onUpdate) }
            Box(Modifier.padding(horizontal = Gap.Page)) {
                Group("ALBUM ART") {
                    ToggleRow("ACCENT FROM ALBUM ART", s.accentFromArt, Modifier.testTag("accentFromArt"), hint = if (s.accentFromArt) "THE ACCENT FOLLOWS THE COVER WHILE A SONG PLAYS · YOURS COMES BACK WHEN IT STOPS"
                        else "OFF · YOUR PICKED ACCENT STAYS") { v -> onUpdate { it.copy(accentFromArt = v) } }
                }
            }
            Box(Modifier.padding(horizontal = Gap.Page)) { SaverSection(s, onUpdate) }
        }
    }
}

/**
 * One style as a small live phone: the real screen drawn at phone size and scaled down, a cover over it taking the tap so nothing
 * inside it opens. [tag] is the row over the preview (null leaves it out); [sub] the line under the name.
 */
@Composable
private fun Thumb(name: String, on: Boolean, tag: String?, sub: String, modifier: Modifier, onPick: () -> Unit, content: @Composable () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val shape = RoundedCornerShape(16.dp)
    Column(modifier.width(100.dp).semantics { selected = on }) {
        if (tag != null) Box(Modifier.height(28.dp), Alignment.TopStart) {
            if (tag.isNotEmpty()) Box(Modifier.clip(RoundedCornerShape(7.dp)).background(t.fg).padding(horizontal = 7.dp, vertical = 4.dp)) {
                HudText(tag, size = 6.5.sp, color = t.bg, spacing = 0.16.em)
            }
        }
        Box(Modifier.size(100.dp, 217.dp).clip(shape).background(t.bg).border(if (on) 2.dp else 1.dp, if (on) accent else t.line(.14f), shape)) {
            Box(Modifier.fillMaxSize().layout { m, c ->
                val w = 360.dp.roundToPx(); val h = 780.dp.roundToPx()
                val p = m.measure(Constraints.fixed(w, h))
                layout(c.maxWidth, c.maxHeight) { p.placeWithLayer(0, 0) { scaleX = c.maxWidth / w.toFloat(); scaleY = scaleX; transformOrigin = TransformOrigin(0f, 0f) } }
            }) { content() }
            HudButton(onPick, Modifier.fillMaxSize(), label = name) {}
            if (on) Box(Modifier.align(Alignment.TopEnd).padding(7.dp).size(22.dp).clip(RoundedCornerShape(8.dp)).background(accent), Alignment.Center) {
                LineIcon(Icons.CHECK, size = 12.dp, color = onColor(accent), stroke = 3f)
            }
        }
        HudText(name, Modifier.padding(top = 9.dp), size = 8.5.sp, spacing = 0.16.em, raw = true)
        HudText(sub, Modifier.padding(top = 3.dp), size = 7.sp, color = if (on) accent else t.dim, spacing = 0.14.em)
    }
}
