package dev.tachyon.sentinel.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Wallpaper
import dev.tachyon.sentinel.data.key
import dev.tachyon.sentinel.data.schedulesLooks
import dev.tachyon.sentinel.ui.Backdrop
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.sheets.Update
import dev.tachyon.sentinel.ui.theme.DarkTokens
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Palettes

/** SCHEDULED LOOKS: different palette and wallpaper for the day and for the night, on the night clock. */
@Composable
fun ScheduledLooksSection(s: Settings, onUpdate: Update) {
    val on = s.schedulesLooks()
    Group("SCHEDULED LOOKS") {
        ToggleRow("SCHEDULED LOOKS", on, Modifier.testTag("scheduledLooks"), hint = if (on) "PALETTE AND WALLPAPER FOLLOW THE NIGHT CLOCK"
            else "OFF · DAY AND NIGHT KEEP THE SAME PALETTE AND WALLPAPER") { v ->
            if (v) {
                onUpdate {
                    val day = it.palette.takeIf { name -> Palettes.any { p -> p.name == name } || it.myPalettes.any { m -> m.key == name } } ?: "SENTINEL"
                    it.copy(dayPalette = day, nightPalette = day, dayWallpaper = it.wallpaper, nightWallpaper = it.wallpaper)
                }
            } else {
                onUpdate { it.copy(dayPalette = "", nightPalette = "", dayWallpaper = Wallpaper.NONE, nightWallpaper = Wallpaper.NONE) }
            }
        }
        if (on) {
            val choices = remember(s.myPalettes) { paletteChoices(s) }
            SettingRow {
                RowLabel("DAY PALETTE")
                PaletteRail(choices, s.dayPalette, "schedDayPalette") { name -> onUpdate { it.copy(dayPalette = name) } }
            }
            SettingRow {
                RowLabel("NIGHT PALETTE")
                PaletteRail(choices, s.nightPalette, "schedNightPalette") { name -> onUpdate { it.copy(nightPalette = name) } }
            }
            SettingRow {
                RowLabel("DAY WALLPAPER")
                WallpaperRail(s, s.dayWallpaper, "schedDayWallpaper") { w -> onUpdate { it.copy(dayWallpaper = w) } }
            }
            SettingRow {
                RowLabel("NIGHT WALLPAPER")
                WallpaperRail(s, s.nightWallpaper, "schedNightWallpaper") { w -> onUpdate { it.copy(nightWallpaper = w) } }
            }
        }
    }
}

private data class LookPalette(val name: String, val bg: Color, val fg: Color, val accent: Color)

private fun paletteChoices(s: Settings): List<LookPalette> =
    Palettes.map { p ->
        val side = p.dark ?: DarkTokens
        LookPalette(p.name, side.bg, side.fg, Color(p.colors.first().second or 0xFF000000))
    } + s.myPalettes.map { m -> LookPalette(m.key, Color(m.dark.bg or 0xFF000000), Color(m.dark.text or 0xFF000000), Color(m.dark.accent or 0xFF000000)) }

@Composable
private fun PaletteRail(choices: List<LookPalette>, current: String, tag: String, onPick: (String) -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        item(key = "CURRENT") { PaletteChoice("CURRENT", current.isEmpty(), tag, "", t.bg, t.fg, accent) { onPick("") } }
        items(choices, key = { it.name }) { p -> PaletteChoice(p.name, current == p.name, tag, p.name, p.bg, p.fg, p.accent) { onPick(p.name) } }
    }
}

@Composable
private fun PaletteChoice(label: String, on: Boolean, tag: String, value: String, bg: Color, fg: Color, accent: Color, onPick: () -> Unit) {
    val t = LocalTokens.current; val shape = RoundedCornerShape(8.dp)
    HudButton(onPick, Modifier.width(74.dp).testTag("${tag}_${value.ifEmpty { "CURRENT" }}"), label = "Use $label") {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(Modifier.clip(shape).then(if (on) Modifier.border(2.dp, t.fg, shape).padding(2.dp) else Modifier.padding(4.dp))) {
                Tile(bg, fg, accent, 34.dp)
            }
            HudText(label, size = 6.sp, color = if (on) t.fg else t.dim, spacing = 0.08.em, maxLines = 1)
        }
    }
}

@Composable
private fun WallpaperRail(s: Settings, current: Wallpaper, tag: String, onPick: (Wallpaper) -> Unit) {
    val t = LocalTokens.current
    val walls = remember { listOf<Wallpaper?>(null) + Wallpaper.entries.filter { it != Wallpaper.NONE && it != Wallpaper.CUSTOM } }
    LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(walls, key = { it?.name ?: "CURRENT" }) { w ->
            val value = w ?: Wallpaper.NONE
            val on = current == value
            val shape = RoundedCornerShape(9.dp)
            HudButton({ onPick(value) }, Modifier.width(58.dp).testTag("${tag}_${w?.name ?: "CURRENT"}"), label = if (w == null) "Use the hand-picked wallpaper" else "Use ${w.name}") {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(48.dp, 62.dp).clip(shape).border(if (on) 2.dp else 1.dp, if (on) t.fg else t.line(.18f), shape)) {
                        if (w == null) Box(Modifier.fillMaxSize().background(t.line(.06f)), Alignment.Center) { HudText("CURRENT", size = 5.5.sp, color = t.dim, spacing = 0.08.em) }
                        else Backdrop(s.copy(wallpaper = w, wpDim = 0f, wpBlur = 0), null, 0)
                    }
                    HudText(if (w == null) "CURRENT" else w.name, size = 5.5.sp, color = if (on) t.fg else t.dim, spacing = 0.08.em, maxLines = 1)
                }
            }
        }
    }
}
