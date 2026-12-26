package dev.tachyon.sentinel.ui.settings

import dev.tachyon.sentinel.ui.sheets.Update
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import dev.tachyon.sentinel.data.LookSlot
import dev.tachyon.sentinel.data.SaverLook
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Theme
import dev.tachyon.sentinel.data.Wallpaper
import dev.tachyon.sentinel.data.fromLoadout
import dev.tachyon.sentinel.data.key
import dev.tachyon.sentinel.data.loadoutCode
import dev.tachyon.sentinel.data.lookPaletteChoices
import dev.tachyon.sentinel.data.lookWallpaperChoices
import dev.tachyon.sentinel.data.nextLookPalette
import dev.tachyon.sentinel.data.nextLookWallpaper
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.MATERIAL_YOU
import dev.tachyon.sentinel.ui.theme.Palettes

/** A small chip that moves its value on with each tap. */
@Composable
private fun LaterChip(text: String, modifier: Modifier = Modifier, on: Boolean = false, onClick: () -> Unit) {
    val t = LocalTokens.current
    HudButton(onClick, modifier.height(38.dp).clip(RoundedCornerShape(12.dp)).background(if (on) t.fg else t.line(.08f)), label = text) {
        HudText(text, Modifier.align(Alignment.Center).padding(horizontal = 10.dp), size = 8.sp, color = if (on) t.bg else t.fg, spacing = 0.12.em)
    }
}

/** DISPLAY's later groups: SCHEDULED LOOKS, the BATTERY SAVER LOOK, how sheets sit over what's behind, and apps growing out of their icons. */
@Composable
fun ColumnScope.LaterDisplay(s: Settings, onUpdate: Update) {
    val names = lookPaletteChoices(Palettes.map { it.name }, s.myPalettes.map { it.key }, MATERIAL_YOU)
    val walls = lookWallpaperChoices()
    Group("SCHEDULE") {
        SettingRow("THE LOOK CHANGES ON ITS OWN THROUGH THE DAY · UP TO 4 · TAP A VALUE TO CHANGE IT") {
            s.lookSlots.sortedBy { it.hour }.forEach { slot ->
                fun swap(next: LookSlot) = onUpdate { st -> st.copy(lookSlots = st.lookSlots.map { if (it == slot) next else it }) }
                Column(Modifier.fillMaxWidth().testTag("slot_${slot.hour}"), verticalArrangement = Arrangement.spacedBy(Gap.S)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
                        LaterChip("%02d:00".format(slot.hour)) { swap(slot.copy(hour = (slot.hour + 1) % 24)) }
                        LaterChip(slot.palette.ifEmpty { "SENTINEL" }, Modifier.weight(1f)) {
                            swap(slot.copy(palette = nextLookPalette(slot.palette, names)))
                        }
                        LaterChip(if (slot.theme == Theme.LIGHT) "LIGHT" else "DARK") { swap(slot.copy(theme = if (slot.theme == Theme.LIGHT) Theme.DARK else Theme.LIGHT)) }
                        LaterChip("×") { onUpdate { st -> st.copy(lookSlots = st.lookSlots - slot) } }
                    }
                    LaterChip("WALLPAPER · ${if (slot.wallpaper == Wallpaper.NONE) "KEPT" else slot.wallpaper.name}", Modifier.fillMaxWidth().testTag("slotWall_${slot.hour}")) {
                        swap(slot.copy(wallpaper = nextLookWallpaper(slot.wallpaper, walls)))
                    }
                }
            }
            if (s.lookSlots.size < 4) LaterChip("ADD THE CURRENT LOOK", Modifier.fillMaxWidth().testTag("addSlot")) {
                onUpdate { st ->
                    val hour = (st.lookSlots.maxOfOrNull { it.hour }?.plus(3) ?: java.time.LocalTime.now().hour) % 24
                    st.copy(lookSlots = st.lookSlots + LookSlot(hour, st.palette, if (st.theme == Theme.LIGHT) Theme.LIGHT else Theme.DARK, st.wallpaper))
                }
            }
        }
    }
    Group("BATTERY SAVER") {
        OptionGroup("STRIPPED-DOWN LOOK", choices(s.saverLook, SaverLook.OFF to "OFF", SaverLook.AT_20 to "AT 20%", SaverLook.WITH_ANDROID to "WITH ANDROID'S") { v -> onUpdate { it.copy(saverLook = v) } }, 3,
            hint = "PURE BLACK · NO WALLPAPER, ANIMATION OR VISUALIZER")
    }
    Group("SHEETS") {
        OptionGroup("BEHIND A SHEET", choices(s.blurSheets, false to "DIM", true to "BLUR") { v -> onUpdate { it.copy(blurSheets = v) } }, 2)
        ToggleRow("OPEN FROM THE ICON", s.openFromIcon, hint = "AN APP GROWS OUT OF THE ICON YOU TAPPED") { v -> onUpdate { it.copy(openFromIcon = v) } }
    }
}

/** SIGNALS' later rows: the edge glow and Sunday's report. */
@Composable
fun ColumnScope.LaterSignals(s: Settings, onUpdate: Update) {
    Group("MORE") {
        ToggleRow("NOTIFICATION GLOW", s.glow, hint = "A SOFT GLOW ROUND THE EDGE IN THE APP'S COLOR · NEVER IN SILENT RUN") { v -> onUpdate { it.copy(glow = v) } }
        ToggleRow("WEEKLY REPORT", s.weeklyReport, hint = "SUNDAY EVENING: SCREEN TIME AND TOP APPS, PINNED HERE · NEEDS USAGE ACCESS") { v -> onUpdate { it.copy(weeklyReport = v) } }
    }
}

/** CHRONO's later groups: BEDTIME and TRAVEL MODE. */
@Composable
fun ColumnScope.LaterChrono(s: Settings, onUpdate: Update) {
    Group("BEDTIME") {
        ToggleRow("WIND DOWN", s.bedtime, hint = "HOME DIMS AND SHOWS THE SLEEP WINDOW · SWIPE UP STILL OPENS EVERYTHING") { v -> onUpdate { it.copy(bedtime = v) } }
        if (s.bedtime) {
            SettingRow {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                    LaterChip("FROM %02d:00".format(s.bedFrom), Modifier.weight(1f)) { onUpdate { it.copy(bedFrom = if (it.bedFrom >= 23) 20 else it.bedFrom + 1) } }
                    LaterChip("UNTIL %02d:00".format(s.bedTo), Modifier.weight(1f)) { onUpdate { it.copy(bedTo = if (it.bedTo >= 9) 5 else it.bedTo + 1) } }
                }
            }
            ToggleRow("SILENT RUN", s.bedSilent) { v -> onUpdate { it.copy(bedSilent = v) } }
            ToggleRow("NIGHT RED", s.bedRed) { v -> onUpdate { it.copy(bedRed = v) } }
        }
    }
    Group("TRAVEL MODE") {
        ToggleRow("HOME TIME WHEN AWAY", s.travel, hint = "IN ANOTHER TIME ZONE, HOME'S TIME SITS ON HOME · GONE ONCE YOU'RE BACK") { v -> onUpdate { it.copy(travel = v) } }
    }
}

private fun qr(text: String): ImageBitmap {
    val m = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0)
    val bmp = android.graphics.Bitmap.createBitmap(m.width, m.height, android.graphics.Bitmap.Config.ARGB_8888)
    for (y in 0 until m.height) for (x in 0 until m.width) bmp.setPixel(x, y, if (m[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
    return bmp.asImageBitmap()
}

/** LOADOUT: the whole setup as one code or QR, and a pasted code shown before it's applied. */
@Composable
fun ColumnScope.LoadoutGroup(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val ctx = LocalContext.current
    val clip = LocalClipboardManager.current
    var showQr by remember { mutableStateOf(false) }
    var pasted by remember { mutableStateOf<Settings?>(null) }
    var failed by remember { mutableStateOf(false) }
    Group("LOADOUT") {
        SettingRow("HOME, INDEX, DOCK, READOUTS, GESTURES, LOOK, PALETTE, FONTS · APPS THE OTHER PHONE LACKS ARE SKIPPED") {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                LaterChip("COPY CODE", Modifier.weight(1f).testTag("copyLoadout")) { dev.tachyon.sentinel.system.copyText(ctx, "Sentinel loadout", loadoutCode(s)) }
                LaterChip("QR", Modifier.weight(1f), on = showQr) { showQr = !showQr }
                LaterChip("PASTE", Modifier.weight(1f).testTag("pasteLoadout")) {
                    pasted = clip.getText()?.text?.let { fromLoadout(it, s) }; failed = pasted == null
                }
            }
            if (showQr) {
                val code = remember(s) { runCatching { qr(loadoutCode(s)) }.getOrNull() }
                code?.let { Box(Modifier.fillMaxWidth(), Alignment.Center) { Image(it, "Loadout QR code", Modifier.size(220.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(8.dp), filterQuality = FilterQuality.None) } }
            }
            if (failed) Note("NO LOADOUT CODE ON THE CLIPBOARD", color = accent)
            pasted?.let { p ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(t.line(.06f)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HudText("PREVIEW", size = 8.sp, color = t.dim, spacing = 0.16.em)
                    HudText("${p.homeStyle.name} HOME · ${p.palette.ifEmpty { "DEFAULT" }} · ${p.dock?.size ?: 0} IN THE DOCK", size = 9.sp, spacing = 0.12.em, maxLines = 2)
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                        LaterChip("APPLY", Modifier.weight(1f), on = true) { onUpdate { p }; pasted = null }
                        LaterChip("CANCEL", Modifier.weight(1f)) { pasted = null }
                    }
                }
            }
        }
    }
}
