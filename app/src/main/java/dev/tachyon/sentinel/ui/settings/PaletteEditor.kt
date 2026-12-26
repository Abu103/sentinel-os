package dev.tachyon.sentinel.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Colors5
import dev.tachyon.sentinel.data.MyPalette
import dev.tachyon.sentinel.data.key
import dev.tachyon.sentinel.data.savePalette
import dev.tachyon.sentinel.ui.AdaptivePage
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.sheets.Update
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.SENTINEL_RED
import dev.tachyon.sentinel.ui.theme.lightFrom
import dev.tachyon.sentinel.ui.theme.lowContrast

private val fields = listOf("BACKGROUND", "PANEL", "TEXT", "DIM TEXT", "ACCENT")
private fun Colors5.at(i: Int) = listOf(bg, panel, text, dim, accent)[i]
private fun Colors5.with(i: Int, v: Long) = when (i) { 0 -> copy(bg = v); 1 -> copy(panel = v); 2 -> copy(text = v); 3 -> copy(dim = v); else -> copy(accent = v) }
private fun Long.hex() = "#%06X".format(this and 0xFFFFFF)

/** Colors to tap, from near-black grounds to light ones and a few accents, as in the prototype. */
private val pool = listOf(0xFF050505, 0xFF0B0F0C, 0xFF121915, 0xFF1A1B26, 0xFF282A36, 0xFF140C10, 0xFFECEBE6, 0xFFFFFFFF,
    0xFFD7F5DD, 0xFF7FA48A, 0xFFE8E8E8, 0xFF9A9A9A, SENTINEL_RED, 0xFF38E07B, 0xFF3AD6E0, 0xFFFFB020)

/** A new palette starts dark green, as in the prototype, ready to change. */
val NewPalette = MyPalette("NIGHT OPS", Colors5(0xFF0B0F0C, 0xFF121915, 0xFFD7F5DD, 0xFF7FA48A, 0xFF38E07B))

/** A hex color from what was typed: "#38E07B", "38e07b" or "#3E7"; null until it is one. */
fun parseHex(text: String): Long? {
    val h = text.trim().removePrefix("#").let { if (it.length == 3) it.map { c -> "$c$c" }.joinToString("") else it }
    return h.takeIf { it.length == 6 }?.toLongOrNull(16)?.let { it or 0xFF000000 }
}

/**
 * The palette editor: a live preview, the five colors (tap one, then a swatch or type its hex), a contrast check,
 * and SAVE, LIGHT VERSION and DELETE. Saving puts the palette in use.
 */
@Composable
fun PaletteEditor(start: MyPalette, isNew: Boolean, onUpdate: Update, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val t = LocalTokens.current
    var name by remember { mutableStateOf(start.name) }
    var dark by remember { mutableStateOf(start.dark) }
    var light by remember { mutableStateOf(start.light) }
    var onLight by remember { mutableStateOf(false) }
    var sel by remember { mutableStateOf(4) }
    val c = if (onLight) light ?: lightFrom(dark) else dark
    fun set(v: Long) { if (onLight) light = c.with(sel, v) else dark = dark.with(sel, v) }
    @Composable fun Basics() {
        Field("NAME", name, "paletteName") { name = it }
        Preview(c)
        Column {
            fields.forEachIndexed { i, label ->
                HudButton({ sel = i }, Modifier.fillMaxWidth().height(48.dp).background(if (i == sel) t.line(.08f) else Color.Transparent).testTag("color_$i"), label = "Edit $label") {
                    Row(Modifier.fillMaxWidth().padding(horizontal = Gap.M), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                        Box(Modifier.size(26.dp).background(Color(c.at(i))).border(1.dp, t.line(.3f)))
                        HudText(label, Modifier.weight(1f), size = 11.sp, spacing = 0.15.em)
                        HudText(c.at(i).hex(), size = 12.sp, color = t.dim, spacing = 0.1.em)
                    }
                }
            }
        }
    }
    @Composable fun EditPanel() {
        Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            Caption("EDITING · ${fields[sel]}")
            pool.chunked(8).forEach { row ->
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
                    row.forEach { hex -> HudButton({ set(hex) }, Modifier.weight(1f).height(32.dp).background(Color(hex)).border(1.dp, t.line(.2f)), label = hex.hex()) {} }
                }
            }
            Field("HEX", c.at(sel).hex(), "paletteHex") { typed -> parseHex(typed)?.let(::set) }
            val low = lowContrast(c)
            Note(if (low.isEmpty()) "CONTRAST OK · EVERY TEXT READS ON THE BACKGROUND" else "LOW CONTRAST ON THE BACKGROUND // ${low.joinToString(", ")}",
                color = if (low.isEmpty()) t.dim else Color(0xFFFFB020))
        }
    }
    AdaptivePage(t.bg, paneTag = "palettePane") { wide ->
        Row(Modifier.fillMaxWidth().padding(Gap.Page, Gap.L), Arrangement.spacedBy(Gap.L), Alignment.CenterVertically) {
            HudButton(onClose, Modifier.size(44.dp).brackets(t.fg), label = "Back to settings") { LineIcon(Icons.LEFT) }
            Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                HudText("PALETTE // ${name.uppercase()}", size = 16.sp, display = true, spacing = 0.08.em)
                Caption(if (onLight) "LIGHT SIDE · TAP A COLOR, THEN PICK OR TYPE ONE" else "TAP A COLOR, THEN PICK OR TYPE ONE")
            }
        }
        if (wide) Row(Modifier.weight(1f).padding(horizontal = Gap.Page), Arrangement.spacedBy(Gap.Xl)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Gap.L)) { Basics() }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Gap.L)) { EditPanel() }
        } else Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Gap.Page), verticalArrangement = Arrangement.spacedBy(Gap.L)) {
            Basics(); EditPanel()
        }
        Row(Modifier.fillMaxWidth().padding(Gap.Page, Gap.M), Arrangement.spacedBy(4.dp)) {
            HudButton({
                val p = MyPalette(name, dark, light)
                onUpdate { st ->
                    val (list, saved) = savePalette(st.myPalettes, p, if (isNew) null else start.name)
                    st.copy(myPalettes = list, palette = saved.key, accent = saved.dark.accent)
                }
                onClose()
            }, Modifier.weight(1f).height(44.dp).background(t.fg).testTag("paletteSave")) { HudText("SAVE", size = 10.sp, color = t.bg, spacing = 0.2.em) }
            HudButton({ if (light == null) light = lightFrom(dark); onLight = !onLight }, Modifier.weight(1f).height(44.dp).border(1.dp, t.line(.3f)).testTag("paletteLight")) {
                HudText(if (onLight) "DARK SIDE" else "LIGHT VERSION", size = 10.sp, spacing = 0.2.em)
            }
            if (!isNew) HudButton({
                onUpdate { st -> st.copy(myPalettes = st.myPalettes.filter { it.name != start.name }).let { if (it.palette == start.key) it.copy(palette = "", accent = SENTINEL_RED) else it } }
                onClose()
            }, Modifier.weight(1f).height(44.dp).border(1.dp, t.line(.3f)).testTag("paletteDelete")) { HudText("DELETE", size = 10.sp, color = t.dim, spacing = 0.2.em) }
        }
    }
}

/** The mockup's preview: header, clock and readouts drawn in the palette being edited. */
@Composable
private fun Preview(c: Colors5) {
    val bg = Color(c.bg); val text = Color(c.text); val dim = Color(c.dim); val accent = Color(c.accent)
    Column(Modifier.fillMaxWidth().height(170.dp).background(bg).border(1.dp, Color.White.copy(alpha = .2f)).padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            HudText("UNIT // USER-01", size = 9.sp, color = text)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(5.dp).background(accent)); HudText("LIVE", size = 9.sp, color = dim) }
        }
        HudText("14:09", Modifier.align(Alignment.CenterHorizontally), size = 34.sp, display = true, color = text, spacing = 0.em)
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
            listOf(Triple("PWR", "40%", text), Triple("NOTIF", "03", accent)).forEach { (l, v, col) ->
                Column(Modifier.weight(1f)) { HudText(l, size = 8.sp, color = dim, spacing = 0.2.em); HudText(v, size = 12.sp, color = col) }
            }
            Column(Modifier.weight(1f).background(Color(c.panel)).padding(horizontal = 6.dp, vertical = 2.dp)) { HudText("PANEL", size = 8.sp, color = dim, spacing = 0.2.em); HudText("SIGNALS", size = 12.sp, color = text) }
        }
    }
}
