package dev.tachyon.sentinel.ui.settings

import dev.tachyon.sentinel.ui.AdaptivePage
import dev.tachyon.sentinel.ui.FavMark
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.FontId
import dev.tachyon.sentinel.data.FontKind
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.data.dropPair
import dev.tachyon.sentinel.data.savePair
import dev.tachyon.sentinel.data.toggleFontFav
import dev.tachyon.sentinel.data.fontGroups
import dev.tachyon.sentinel.data.fontLabel
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.sheets.Update
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.fontFamily
import kotlinx.coroutines.launch
import java.io.File

/**
 * TYPEFACE as its own page. Two tiles show what's in use (the clock and titles, and labels and readouts); tap one to set it.
 * Pairs that work come next, then the fonts for that slot, one kind at a time, each drawn in itself.
 */
@Composable
fun FontPicker(s: Settings, onUpdate: Update, onUpload: () -> Unit, customFont: File?, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val t = LocalTokens.current
    var clock by rememberSaveable { mutableStateOf(true) }
    val groups = remember(clock) { fontGroups(clock) }
    val current = if (clock) s.font else s.body
    val inUse = groups.entries.firstOrNull { (_, fonts) -> fonts.any { it.id == current } }?.key
    var kind by rememberSaveable(clock) { mutableStateOf(inUse ?: groups.keys.first()) }
    var favsOnly by rememberSaveable(clock) { mutableStateOf(false) }
    val favs = groups.values.flatten().filter { it.id in s.fontFavs }
    val slot = if (clock) "display" else "text"
    val sample = if (clock) "16:46" else "PWR 63%"
    val size = if (clock) 26 else 16
    val pick = { id: FontId -> onUpdate { if (clock) it.copy(font = id) else it.copy(body = id) } }
    AdaptivePage(t.bg, paneTag = "fontPane") { _ ->
        Row(Modifier.fillMaxWidth().padding(Gap.Page, Gap.L), Arrangement.spacedBy(Gap.L), Alignment.CenterVertically) {
            HudButton(onClose, Modifier.size(44.dp).brackets(t.fg), label = "Back to settings") { LineIcon(Icons.LEFT) }
            Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                HudText("TYPEFACE", size = 18.sp, display = true, spacing = 0.08.em)
                Caption("ONE FONT FOR THE CLOCK, ONE FOR THE LABELS")
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Gap.Page, end = Gap.Page, bottom = Gap.Xl), verticalArrangement = Arrangement.spacedBy(Gap.L)) {
            val display = fontFamily(s.font, customFont); val text = fontFamily(s.body, customFont)
            Group("IN USE") {
                SettingRow("TAP ONE · THE FONTS BELOW CHANGE IT") {
                    Row(Modifier.fillMaxWidth().testTag("fontBoth"), Arrangement.spacedBy(Gap.S)) {
                        LiftTile("CLOCK", clock, { clock = true }, Modifier.weight(1f), height = 118.dp, sub = fontLabel(s.font), tag = "slot_display") { Sample("16:46", display, 40, t.fg) }
                        LiftTile("LABELS", !clock, { clock = false }, Modifier.weight(1f), height = 118.dp, sub = fontLabel(s.body), tag = "slot_text") {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                for (v in listOf("PWR 63%", "NET 5G", "24° RAIN")) Box(Modifier.clip(RoundedCornerShape(7.dp)).background(t.line(.08f)).padding(10.dp, 3.dp)) { Sample(v, text, 13, t.fg) }
                            }
                        }
                    }
                }
            }
            Group("YOUR PAIRS") {
                SettingRow(if (s.fontPairs.isEmpty()) "PICK A CLOCK AND A LABEL FONT, THEN SAVE THE PAIR TO COME BACK TO IT" else null) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(Gap.S)) {
                        if ((s.font to s.body) !in s.fontPairs) HudButton({ onUpdate { it.savePair() } }, Modifier.width(118.dp).clip(RoundedCornerShape(16.dp)).border(1.5.dp, t.line(.22f), RoundedCornerShape(16.dp)).testTag("savePair"), label = "Save this pair") {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Sample("16:46", display, 24, t.fg.copy(alpha = .55f)); Sample("PWR 63%", text, 11, t.fg.copy(alpha = .55f))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { LineIcon(Lucide.PLUS, size = 10.dp); HudText("SAVE THIS PAIR", size = 7.sp, spacing = 0.14.em) }
                            }
                        }
                        s.fontPairs.forEachIndexed { i, pair -> PairCard(pair, s, customFont, "mypair_$i", onUpdate) { onUpdate { it.dropPair(pair) } } }
                    }
                }
            }
            Group("PAIRS THAT WORK") {
                SettingRow {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(Gap.S)) {
                        PAIRS.forEach { pair -> PairCard(pair, s, customFont, "pair_${pair.first.name}_${pair.second.name}", onUpdate) }
                    }
                }
            }
            Group(if (clock) "FONTS FOR THE CLOCK" else "FONTS FOR LABELS") {
                SettingRow(if (favsOnly && favs.isEmpty()) "TAP THE STAR ON ANY FONT TO KEEP IT HERE" else "TAP THE STAR TO FAVORITE A FONT · THE DOT MARKS THE GROUP OF THE FONT IN USE") {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(Gap.S)) {
                        Chip("FAVORITES  ${favs.size}", favsOnly, "jump_FAVORITES", fav = true) { favsOnly = true }
                        groups.forEach { (k, fonts) -> Chip("${k.title}  ${fonts.size}${if (k == inUse) "  •" else ""}", !favsOnly && k == kind, "jump_${k.name}") { kind = k; favsOnly = false } }
                    }
                    (if (favsOnly) favs else groups[kind].orEmpty()).chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                            pair.forEach { f -> FontCard(f.name, sample, size, fontFamily(f.id, customFont), f.new, f.id == current, Modifier.weight(1f), "font_${f.id.name}_$slot", f.id in s.fontFavs, { onUpdate { it.toggleFontFav(f.id) } }) { pick(f.id) } }
                            if (pair.size == 1) Box(Modifier.weight(1f))
                        }
                    }
                }
            }
            Group("YOUR OWN · TTF OTF WOFF") {
                SettingRow("IT JOINS BOTH LISTS") {
                    if (customFont != null) FontCard("YOUR FONT", sample, size, fontFamily(FontId.CUSTOM, customFont), false, current == FontId.CUSTOM, Modifier.fillMaxWidth(), "font_CUSTOM_$slot") { pick(FontId.CUSTOM) }
                    HudButton(onUpload, Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).border(1.5.dp, t.line(.22f), RoundedCornerShape(16.dp)).testTag("uploadFont"), label = "Upload a font file") {
                        Row(Modifier.fillMaxWidth().padding(14.dp), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(t.line(.09f)), Alignment.Center) { HudText("Aa", size = 16.sp, display = true) }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                HudText(if (customFont != null) "REPLACE FONT FILE" else "UPLOAD A FONT FILE", size = 10.sp, spacing = 0.2.em)
                                HudText("TTF, OTF OR WOFF", size = 9.sp, color = t.dim, spacing = 0.1.em)
                            }
                            LineIcon(Icons.UPLOAD, size = 15.dp)
                        }
                    }
                }
            }
        }
    }
}

/** Pairs that read well together: the clock font, then the label font. */
private val PAIRS = listOf(
    FontId.ORBITRON to FontId.SHARE, FontId.ARCHIVO to FontId.JET, FontId.MICHROMA to FontId.GEISTMONO,
    FontId.NUNITO to FontId.QUICKSAND, FontId.DOTO to FontId.VT323, FontId.GEIST to FontId.GEISTMONO,
)

/** A clock + label pair as a card drawn in its fonts; tap to wear it, × (when given) to delete it. */
@Composable
private fun PairCard(pair: Pair<FontId, FontId>, s: Settings, customFont: File?, tag: String, onUpdate: Update, onDelete: (() -> Unit)? = null) {
    val t = LocalTokens.current; val (a, b) = pair
    val on = s.font == a && s.body == b; val shape = RoundedCornerShape(16.dp)
    HudButton({ onUpdate { it.copy(font = a, body = b) } }, Modifier.width(118.dp).clip(shape).background(t.line(if (on) .1f else .055f))
        .border(if (on) 2.dp else 0.dp, if (on) t.fg else Color.Transparent, shape).testTag(tag), label = "${fontLabel(a)} with ${fontLabel(b)}") {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Sample("16:46", fontFamily(a, customFont), 24, t.fg)
            Sample("PWR 63%", fontFamily(b, customFont), 11, t.fg)
            HudText("${fontLabel(a)} + ${fontLabel(b)}", size = 7.sp, color = t.dim, spacing = 0.14.em, maxLines = 2)
        }
        if (onDelete != null) HudButton(onDelete, Modifier.align(Alignment.TopEnd).size(32.dp).testTag("un$tag"), label = "Delete this pair") { LineIcon(Icons.CLOSE, size = 12.dp, color = t.dim) }
    }
}

/** One font as a card: the sample drawn in it, its name and NEW; a ring on the one in use. */
@Composable
private fun FontCard(name: String, sample: String, size: Int, family: FontFamily, new: Boolean, on: Boolean, modifier: Modifier, tag: String,
    starred: Boolean = false, onStar: (() -> Unit)? = null, pick: () -> Unit) {
    val t = LocalTokens.current; val shape = RoundedCornerShape(16.dp)
    HudButton(pick, modifier.height(76.dp).clip(shape).background(t.line(if (on) .1f else .055f)).border(if (on) 2.dp else 0.dp, if (on) t.fg else Color.Transparent, shape).testTag(tag), label = name) {
        Column(Modifier.fillMaxSize().padding(12.dp, 11.dp), Arrangement.SpaceBetween) {
            Sample(sample, family, size, t.fg)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                HudText(name, size = 7.sp, color = if (on) t.fg else t.dim, spacing = 0.16.em)
                if (new) Box(Modifier.clip(RoundedCornerShape(4.dp)).background(LocalAccent.current).padding(4.dp, 1.dp)) { HudText("NEW", size = 6.sp, color = Color.White, spacing = 0.12.em) }
            }
        }
        if (onStar != null) HudButton(onStar, Modifier.align(Alignment.TopEnd).size(36.dp).testTag("fav_$tag"), label = if (starred) "Unfavorite $name" else "Favorite $name") {
            FavMark(starred, size = 15.dp)
        }
    }
}

@Composable
private fun Chip(text: String, on: Boolean, tag: String, fav: Boolean = false, onClick: () -> Unit) {
    val t = LocalTokens.current; val shape = RoundedCornerShape(50)
    // the pill stays slim; the button around it keeps the 44 dp touch area
    HudButton(onClick, Modifier.testTag(tag), label = text) {
        Row(Modifier.clip(shape).background(if (on) t.line(.1f) else Color.Transparent).border(1.dp, if (on) t.fg else t.line(.2f), shape).padding(12.dp, 7.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            if (fav) FavMark(true, size = 11.dp)
            HudText(text, size = 10.sp, spacing = 0.16.em)
        }
    }
}

/** A line set in the font being shown, not the one in use. */
@Composable
private fun Sample(text: String, family: FontFamily, size: Int, color: Color) =
    Text(text, color = color, fontFamily = family, fontSize = size.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, lineHeight = (size * 1.2).sp, letterSpacing = 0.04.em)
