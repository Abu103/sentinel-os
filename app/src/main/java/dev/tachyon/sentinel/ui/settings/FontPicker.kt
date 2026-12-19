package dev.tachyon.sentinel.ui.settings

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
 * TYPEFACE as its own page. A switch picks what you're setting (the clock and titles, or labels and readouts), a strip shows
 * both picks together, and the fonts come grouped by kind; the chips jump to a group and light up for the one in view.
 */
@Composable
fun FontPicker(s: Settings, onUpdate: Update, onUpload: () -> Unit, customFont: File?, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val t = LocalTokens.current
    var clock by rememberSaveable { mutableStateOf(true) }
    val groups = remember(clock) { fontGroups(clock) }
    val scroll = rememberScrollState(); val scope = rememberCoroutineScope()
    // where each group starts in the list, and the last one whose start has scrolled up to the top
    val tops = remember { mutableStateMapOf<FontKind, Int>() }
    val inView by remember(groups) { derivedStateOf { groups.keys.lastOrNull { (tops[it] ?: Int.MAX_VALUE) <= scroll.value + 40 } ?: groups.keys.first() } }
    Column(Modifier.fillMaxSize().background(t.bg).safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(Gap.Page, Gap.L), Arrangement.spacedBy(Gap.L), Alignment.CenterVertically) {
            HudButton(onClose, Modifier.size(44.dp).brackets(t.fg), label = "Back to settings") { LineIcon(Icons.LEFT) }
            Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                HudText("TYPEFACE", size = 18.sp, display = true, spacing = 0.08.em)
                Caption("${fontLabel(s.font)} · ${fontLabel(s.body)}")
            }
        }
        Column(Modifier.padding(horizontal = Gap.Page), verticalArrangement = Arrangement.spacedBy(Gap.M)) {
            Both(fontFamily(s.font, customFont), fontFamily(s.body, customFont))
            OptionGrid(choices(clock, true to "CLOCK + TITLES", false to "LABELS + READOUTS") { if (it != clock) { clock = it; scope.launch { scroll.scrollTo(0) } } }, 2)
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Gap.Page, vertical = Gap.Xs), Arrangement.spacedBy(Gap.S)) {
            groups.filterKeys { it != FontKind.SYSTEM }.forEach { (kind, fonts) ->
                Chip("${kind.title}  ${fonts.size}", kind == inView, "jump_${kind.name}") { scope.launch { scroll.animateScrollTo(tops[kind] ?: 0) } }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(scroll).padding(start = Gap.Page, end = Gap.Page, bottom = Gap.Xl), verticalArrangement = Arrangement.spacedBy(Gap.L)) {
            val pick = { id: FontId -> onUpdate { if (clock) it.copy(font = id) else it.copy(body = id) } }
            val slot = if (clock) "display" else "text"
            val sample = if (clock) "19:28" else "PWR 63%"
            val current = if (clock) s.font else s.body
            groups.forEach { (kind, fonts) ->
                Box(Modifier.onGloballyPositioned { tops[kind] = it.positionInParent().y.toInt() }) {
                    Group("${kind.title} · ${fonts.size}") {
                        fonts.forEach { f -> FontRow(f.id, f.name, sample, f.new, f.id == current, customFont, "font_${f.id.name}_$slot") { pick(f.id) } }
                    }
                }
            }
            Group("YOUR OWN · TTF OTF WOFF") {
                if (customFont != null) FontRow(FontId.CUSTOM, "YOUR FONT", sample, false, current == FontId.CUSTOM, customFont, "font_CUSTOM_$slot") { pick(FontId.CUSTOM) }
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

/** Both picks at once: the clock in the display type, two readouts in the text type. */
@Composable
private fun Both(display: FontFamily, text: FontFamily) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Row(Modifier.fillMaxWidth().card(t.panel, t.line(.14f), true, true).padding(18.dp, 14.dp).testTag("fontBoth"), verticalAlignment = Alignment.Bottom) {
        Text(buildAnnotatedString { append("19"); withStyle(SpanStyle(color = accent)) { append(":") }; append("28") },
            Modifier.weight(1f), color = t.fg, fontFamily = display, fontSize = 40.sp, lineHeight = 44.sp, maxLines = 1)
        Column(horizontalAlignment = Alignment.End) {
            for ((k, v) in listOf("PWR" to "63%", "NET" to "4.2M")) Text(buildAnnotatedString { withStyle(SpanStyle(color = t.dim)) { append("$k ") }; append(v) },
                color = t.fg, fontFamily = text, fontSize = 13.sp, letterSpacing = 0.1.em, maxLines = 1)
        }
    }
}

@Composable
private fun Chip(text: String, on: Boolean, tag: String, onClick: () -> Unit) {
    val t = LocalTokens.current; val shape = RoundedCornerShape(50)
    // the pill stays slim; the button around it keeps the 44 dp touch area
    HudButton(onClick, Modifier.testTag(tag), label = text) {
        Box(Modifier.clip(shape).background(if (on) t.line(.1f) else Color.Transparent).border(1.dp, if (on) t.fg else t.line(.2f), shape).padding(12.dp, 7.dp)) {
            HudText(text, size = 10.sp, spacing = 0.16.em)
        }
    }
}

/** One typeface: its name in itself, where it comes from, a sample, and a tick on the one in use. */
@Composable
private fun FontRow(id: FontId, name: String, sample: String, new: Boolean, on: Boolean, customFont: File?, tag: String, pick: () -> Unit) {
    val t = LocalTokens.current; val family = fontFamily(id, customFont)
    HudButton(pick, Modifier.fillMaxWidth().testTag(tag), label = name) {
        SettingRow {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Sample(name, family, 14, t.fg)
                    Row(horizontalArrangement = Arrangement.spacedBy(Gap.S)) {
                        HudText(when (id) { FontId.SYSTEM -> "SYSTEM FONT"; FontId.CUSTOM -> "YOUR FILE"; else -> "BUILT IN" }, size = 8.sp, color = t.dim, spacing = 0.14.em)
                        if (new) HudText("NEW", size = 8.sp, color = LocalAccent.current, spacing = 0.14.em)
                    }
                }
                Sample(sample, family, 16, if (on) t.fg else t.dim)
                Box(Modifier.size(18.dp), Alignment.Center) { if (on) LineIcon(Icons.CHECK, size = 16.dp) }
            }
        }
    }
}

/** A line set in the font being shown, not the one in use. */
@Composable
private fun Sample(text: String, family: FontFamily, size: Int, color: Color) =
    Text(text, color = color, fontFamily = family, fontSize = size.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, lineHeight = (size * 1.2).sp, letterSpacing = 0.04.em)
