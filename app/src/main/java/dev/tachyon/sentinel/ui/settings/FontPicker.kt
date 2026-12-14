package dev.tachyon.sentinel.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.FontId
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.sheets.Update
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.fontFamily
import androidx.compose.ui.graphics.Color
import java.io.File

/**
 * TYPEFACE as its own page: one list for the display type (the clock and titles) and one for the text type (labels and
 * readouts), each name drawn in its own typeface with a sample. A tap sets it at once; your own font file joins both lists.
 */
@Composable
fun FontPicker(s: Settings, onUpdate: Update, onUpload: () -> Unit, customFont: File?, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val t = LocalTokens.current
    val mine = { list: List<Pair<FontId, String>> -> if (customFont != null) list + (FontId.CUSTOM to "YOUR FONT") else list }
    Column(Modifier.fillMaxSize().background(t.bg).safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(Gap.Page, Gap.L), Arrangement.spacedBy(Gap.L), Alignment.CenterVertically) {
            HudButton(onClose, Modifier.size(44.dp).brackets(t.fg), label = "Back to settings") { LineIcon(Icons.LEFT) }
            Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                HudText("TYPEFACE", size = 18.sp, display = true, spacing = 0.08.em)
                Caption("${fontLabel(s.font)} · ${fontLabel(s.body)}")
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Gap.Page, end = Gap.Page, bottom = Gap.Xl), verticalArrangement = Arrangement.spacedBy(Gap.L)) {
            Group("CLOCK AND TITLES") {
                mine(displayFonts).forEach { (id, name) -> FontRow(id, name, "19:28", id == s.font, customFont, "font_${id.name}_display") { onUpdate { it.copy(font = id) } } }
            }
            Group("LABELS AND READOUTS") {
                mine(textFonts).forEach { (id, name) -> FontRow(id, name, "PWR 63%", id == s.body, customFont, "font_${id.name}_text") { onUpdate { it.copy(body = id) } } }
            }
            Group("YOUR OWN · TTF OTF WOFF") {
                SettingRow("IT JOINS BOTH LISTS") {
                    HudButton(onUpload, Modifier.face(t).testTag("uploadFont")) {
                        Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                            LineIcon(Icons.UPLOAD, size = 14.dp); HudText(if (customFont != null) "REPLACE FONT FILE" else "UPLOAD FONT FILE", size = 10.sp, spacing = 0.2.em)
                        }
                    }
                }
            }
        }
    }
}

/** One typeface: its name in itself, where it comes from, a sample, and a tick on the one in use. */
@Composable
private fun FontRow(id: FontId, name: String, sample: String, on: Boolean, customFont: File?, tag: String, pick: () -> Unit) {
    val t = LocalTokens.current; val family = fontFamily(id, customFont)
    HudButton(pick, Modifier.fillMaxWidth().testTag(tag), label = name) {
        SettingRow {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Sample(name, family, 15, t.fg)
                    HudText(when (id) { FontId.SYSTEM -> "SYSTEM FONT"; FontId.CUSTOM -> "YOUR FILE"; else -> "BUILT IN" }, size = 8.sp, color = t.dim, spacing = 0.14.em)
                }
                Sample(sample, family, 18, if (on) t.fg else t.dim)
                Box(Modifier.size(18.dp), Alignment.Center) { if (on) LineIcon(Icons.CHECK, size = 16.dp) }
            }
        }
    }
}

/** A line set in the font being shown, not the one in use. */
@Composable
private fun Sample(text: String, family: FontFamily, size: Int, color: Color) =
    Text(text, color = color, fontFamily = family, fontSize = size.sp, maxLines = 1, lineHeight = (size * 1.2).sp, letterSpacing = 0.04.em)

fun fontLabel(id: FontId) = (displayFonts + textFonts).firstOrNull { it.first == id }?.second ?: if (id == FontId.CUSTOM) "YOUR FONT" else id.name
