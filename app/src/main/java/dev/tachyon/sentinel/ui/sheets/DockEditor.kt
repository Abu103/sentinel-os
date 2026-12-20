package dev.tachyon.sentinel.ui.sheets

import dev.tachyon.sentinel.ui.settings.Opt
import androidx.compose.ui.platform.LocalContext
import dev.tachyon.sentinel.system.IconPacks
import dev.tachyon.sentinel.data.IconStyle
import dev.tachyon.sentinel.data.IconSize
import dev.tachyon.sentinel.data.dockKeys
import dev.tachyon.sentinel.data.dockApps
import dev.tachyon.sentinel.ui.home.DockPreview
import dev.tachyon.sentinel.data.moveInDock
import dev.tachyon.sentinel.data.toggleDock
import dev.tachyon.sentinel.ui.settings.choices
import dev.tachyon.sentinel.ui.settings.OptionGroup
import dev.tachyon.sentinel.data.DockStyle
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.MAX_DOCK
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.data.move
import dev.tachyon.sentinel.data.toggleFav
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.settings.SettingRow
import dev.tachyon.sentinel.ui.settings.RowLabel

/** The dock's look, then its apps. Shared by quick and full config. */
@Composable
fun DockEditor(s: Settings, apps: List<AppEntry>, onUpdate: Update) {
    DockLook(s, apps, onUpdate)
    DockApps(s, apps, onUpdate)
}

/** How the dock looks: a live preview, then its style and the icons' color, pack and size. */
@Composable
fun DockLook(s: Settings, apps: List<AppEntry>, onUpdate: Update) {
    DockPreview(dockApps(apps, s), s, Modifier.padding(Gap.M))
    OptionGroup("DOCK STYLE", choices(s.dockStyle, DockStyle.BRACKETS to "BRACKETS", DockStyle.RAIL to "RAIL", DockStyle.MINIMAL to "MINIMAL", DockStyle.TRAY to "TRAY") { v -> onUpdate { it.copy(dockStyle = v) } }, 2)
    OptionGroup("ICON COLOR", choices(s.iconStyle, IconStyle.MONO to "MONOCHROME", IconStyle.COLOR to "COLOR") { v -> onUpdate { it.copy(iconStyle = v) } }, 2)
    val ctx = LocalContext.current
    val packs = remember { IconPacks.installed(ctx) }
    if (packs.isEmpty()) SettingRow("NONE INSTALLED · PACKS MADE FOR NOVA OR LAWNCHAIR WORK HERE") { RowLabel("ICON PACK") }
    else OptionGroup("ICON PACK", (listOf("" to "APP ICONS") + packs).map { (pkg, name) -> Opt(name.uppercase(), s.iconPack == pkg) { onUpdate { it.copy(iconPack = pkg) } } }, 2)
    OptionGroup("ICON SIZE", choices(s.iconSize, IconSize.S to "SMALL", IconSize.M to "MEDIUM", IconSize.L to "LARGE", IconSize.XL to "HUGE") { v -> onUpdate { it.copy(iconSize = v) } }, 4)
}

/** The dock in order (move left, remove), plus a search to add more. Removing keeps the favorite. */
@Composable
fun DockApps(s: Settings, apps: List<AppEntry>, onUpdate: Update) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val byKey = remember(apps) { apps.associateBy { it.key } }
    val docked = s.dockKeys.mapNotNull { byKey[it] }
    SettingRow {
        Caption("DOCK // ${docked.size} OF $MAX_DOCK · LEFT TO RIGHT")
        if (docked.isEmpty()) Caption("DOCK EMPTY // SEARCH BELOW TO ADD", color = t.mute)
        docked.forEachIndexed { i, a ->
            val name = a.label(s)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.Xs), Alignment.CenterVertically) {
                Caption("SLOT ${i + 1}", Modifier.width(56.dp))
                Box(Modifier.weight(1f).height(44.dp).border(1.dp, t.line(.2f)).padding(start = Gap.M), Alignment.CenterStart) { HudText(name) }
                HudButton({ onUpdate { it.moveInDock(a.key, -1) } }, Modifier.size(44.dp).border(1.dp, t.line(.3f)), label = "Move $name left") { LineIcon(Icons.LEFT, size = 14.dp) }
                HudButton({ onUpdate { it.toggleDock(a.key) } }, Modifier.size(44.dp).border(1.dp, accent), label = "Remove $name") { LineIcon(Icons.CLOSE, size = 14.dp, color = accent) }
            }
        }
        if (docked.count { it.key !in s.hidden } >= MAX_DOCK) { Caption("DOCK FULL // REMOVE ONE TO ADD ANOTHER"); return@SettingRow }

        var query by remember { mutableStateOf("") }
        val keyboard = LocalSoftwareKeyboardController.current
        Caption("ADD TO THE DOCK", Modifier.padding(top = Gap.M))
        BasicTextField(
            query, { query = it }, Modifier.fillMaxWidth().height(44.dp).testTag("dockSearch"), singleLine = true,
            textStyle = TextStyle(color = t.fg, fontSize = 14.sp, letterSpacing = 0.15.em, fontFamily = LocalTextFont.current), cursorBrush = SolidColor(t.fg),
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { keyboard?.hide() }),
            decorationBox = { field ->
                Box(Modifier.fillMaxSize(), Alignment.CenterStart) {
                    if (query.isEmpty()) HudText("SEARCH APPS", size = 14.sp, color = t.mute, spacing = 0.15.em)
                    field()
                    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(1.dp).background(t.line(.35f)))
                }
            },
        )
        if (query.isNotBlank()) {
            val matches = apps.filter { it.key !in s.dockKeys && it.key !in s.hidden && it.label(s).contains(query.trim(), ignoreCase = true) }.sortedBy { it.label(s) }.take(6)
            if (matches.isEmpty()) Caption("NO MATCH")
            for (a in matches) {
                val name = a.label(s)
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.Xs), Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).height(44.dp).border(1.dp, t.line(.2f)).padding(start = Gap.M), Alignment.CenterStart) { HudText(name) }
                    HudButton({ onUpdate { it.toggleDock(a.key) }; query = ""; keyboard?.hide() }, Modifier.size(44.dp).background(t.fg), label = "Add $name") {
                        HudText("+", size = 16.sp, color = t.bg)
                    }
                }
            }
        }
    }
}
