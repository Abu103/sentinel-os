package dev.tachyon.sentinel.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import java.io.File

/**
 * TYPEFACE as its own page: a row of cards for the display type (the clock and titles) and one for the text type (labels
 * and readouts), each drawn in its own typeface. A tap sets it at once; your own font file joins both rows.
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
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Gap.Xl)) {
            FontRow("DISPLAY · THE CLOCK AND TITLES", mine(displayFonts), s.font, customFont) { id -> onUpdate { it.copy(font = id) } }
            FontRow("TEXT · LABELS AND READOUTS", mine(textFonts), s.body, customFont, text = true) { id -> onUpdate { it.copy(body = id) } }
            Column(Modifier.padding(horizontal = Gap.Page), verticalArrangement = Arrangement.spacedBy(Gap.S)) {
                GroupLabel("YOUR OWN FONT · TTF OTF WOFF")
                HudButton(onUpload, Modifier.fillMaxWidth().padding(bottom = Gap.L).border(1.dp, t.line(.35f)).testTag("uploadFont")) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                        LineIcon(Icons.UPLOAD, size = 14.dp); HudText(if (customFont != null) "REPLACE FONT FILE" else "UPLOAD FONT FILE", size = 10.sp, spacing = 0.2.em)
                    }
                }
            }
        }
    }
}

@Composable
private fun FontRow(label: String, fonts: List<Pair<FontId, String>>, current: FontId, customFont: File?, text: Boolean = false, pick: (FontId) -> Unit) {
    val t = LocalTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        Box(Modifier.padding(horizontal = Gap.Page)) { GroupLabel(label) }
        LazyRow(contentPadding = PaddingValues(horizontal = Gap.Page), horizontalArrangement = Arrangement.spacedBy(Gap.S)) {
            items(fonts, key = { it.first }) { (id, name) ->
                val family = fontFamily(id, customFont); val on = id == current
                HudButton({ pick(id) }, Modifier.size(150.dp, 132.dp).border(if (on) 2.dp else 1.dp, if (on) t.fg else t.line(.25f)).testTag("font_${id.name}_${if (text) "text" else "display"}"), label = name) {
                    Column(Modifier.fillMaxSize().padding(Gap.M), verticalArrangement = Arrangement.SpaceBetween) {
                        if (text) {
                            Sample("PWR 63% · NOTIF 00", family, 12, t.fg)
                            Sample("HOLD A UNIT FOR OPTIONS", family, 10, t.dim)
                        } else {
                            Sample("UNIT // ${s.unitId}", family, 9, t.dim)
                            Sample("19:28", family, 34, t.fg)
                        }
                        HudText(name, size = 9.sp, color = if (on) t.fg else t.dim, spacing = 0.2.em)
                    }
                }
            }
        }
    }
}

/** A line set in the font being shown, not the one in use. */
@Composable
private fun Sample(text: String, family: FontFamily, size: Int, color: androidx.compose.ui.graphics.Color) =
    Text(text, color = color, fontFamily = family, fontSize = size.sp, maxLines = 2, lineHeight = (size * 1.2).sp, letterSpacing = 0.04.em)

fun fontLabel(id: FontId) = (displayFonts + textFonts).firstOrNull { it.first == id }?.second ?: if (id == FontId.CUSTOM) "YOUR FONT" else id.name
