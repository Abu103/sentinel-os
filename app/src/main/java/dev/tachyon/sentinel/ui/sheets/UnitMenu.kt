package dev.tachyon.sentinel.ui.sheets

import dev.tachyon.sentinel.data.dockKeys
import dev.tachyon.sentinel.data.toggleDock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppCategory
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.AppShortcut
import dev.tachyon.sentinel.data.type
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import dev.tachyon.sentinel.data.MAX_DOCK
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.cleanLabel
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.data.withLabel
import dev.tachyon.sentinel.data.folderOf
import dev.tachyon.sentinel.data.putInFolder
import dev.tachyon.sentinel.ui.settings.Opt
import dev.tachyon.sentinel.ui.settings.OptionButton
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import dev.tachyon.sentinel.data.toggleFav
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap

/** Hold menu for one app: its shortcuts, label, favorite, hide, app info, uninstall. */
@Composable
fun UnitMenu(
    app: AppEntry, s: Settings, onUpdate: ((Settings) -> Settings) -> Unit, onInfo: () -> Unit, onUninstall: () -> Unit, onClose: () -> Unit, onIcon: () -> Unit = {},
    shortcuts: List<AppShortcut> = emptyList(), onShortcut: (String) -> Unit = {},
) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    var renaming by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf(cleanLabel(app.label(s))) }
    var note by remember { mutableStateOf<String?>(null) }
    val fav = app.key in s.favs; val docked = app.key in s.dockKeys; val hidden = app.key in s.hidden

    Sheet(onClose, edge = accent) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                HudText("UNIT // ${app.label(s)}", size = 15.sp, display = true, spacing = 0.08.em)
                HudText(app.pkg, size = 10.sp, color = t.mute, spacing = 0.em)
            }
            HudButton(onClose, Modifier.brackets(t.fg).testTag("menuClose")) { HudText("CLOSE", Modifier.padding(horizontal = Gap.L), color = t.soft, spacing = 0.25.em) }
        }
        // the app's own actions first: a chat, a camera mode, a new note
        if (shortcuts.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
            Caption("SHORTCUTS")
            shortcuts.forEach { cut ->
                HudButton({ onShortcut(cut.id) }, Modifier.fillMaxWidth().height(44.dp).border(1.dp, t.line(.3f)).testTag("shortcut")) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = Gap.L), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
                        HudText("›", color = accent); HudText(cut.label, Modifier.weight(1f), spacing = 0.1.em)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(60.dp).border(1.dp, t.line(.2f)).padding(start = Gap.L), verticalAlignment = Alignment.CenterVertically) {
            if (!renaming) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) { Caption("LABEL"); HudText(app.label(s), size = 16.sp, display = true, spacing = 0.em) }
                HudButton({ renaming = true }, Modifier.height(58.dp)) { HudText("RENAME", Modifier.padding(horizontal = Gap.L), spacing = 0.25.em) }
            } else {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                    Caption("NEW LABEL · MAX 12")
                    BasicTextField(draft, { draft = cleanLabel(it) }, Modifier.fillMaxWidth().testTag("labelField"), singleLine = true,
                        textStyle = TextStyle(color = t.fg, fontSize = 16.sp, fontFamily = LocalDisplayFont.current), cursorBrush = SolidColor(t.fg),
                        keyboardOptions = KeyboardOptions(KeyboardCapitalization.Characters))
                }
                HudButton({ onUpdate { it.withLabel(app.key, draft) }; renaming = false }, Modifier.height(58.dp).background(t.fg)) {
                    HudText("SAVE", Modifier.padding(horizontal = Gap.L), color = t.bg, spacing = 0.25.em)
                }
            }
        }
        // type: automatic unless the user picks one; AUTO goes back to the automatic guess
        val type = app.type(s); val manual = app.key in s.categories
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.Xs), Alignment.CenterVertically) {
            Caption("TYPE", Modifier.width(44.dp))
            fun pick(d: Int) = onUpdate { it.copy(categories = it.categories + (app.key to AppCategory.entries[Math.floorMod(type.ordinal + d, AppCategory.entries.size)])) }
            HudButton({ pick(-1) }, Modifier.size(44.dp).border(1.dp, t.line(.3f)), label = "Previous type") { LineIcon(Icons.LEFT, size = 14.dp) }
            Box(Modifier.weight(1f).height(44.dp).border(1.dp, t.line(.3f)), Alignment.Center) { HudText(if (manual) type.title else "${type.title} · AUTO") }
            HudButton({ pick(1) }, Modifier.size(44.dp).border(1.dp, t.line(.3f)), label = "Next type") { LineIcon(Icons.RIGHT, size = 14.dp) }
            if (manual) HudButton({ onUpdate { it.copy(categories = it.categories - app.key) } }, Modifier.height(44.dp).border(1.dp, t.line(.3f))) {
                HudText("AUTO", Modifier.padding(horizontal = Gap.M), size = 10.sp)
            }
        }
        // folder: none, one of yours, or a new one by name
        val folder = s.folderOf(app.key)
        var naming by remember { mutableStateOf(false) }
        var folderName by remember { mutableStateOf("") }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.Xs), Alignment.CenterVertically) {
            Caption("FOLDER", Modifier.width(44.dp))
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), Arrangement.spacedBy(Gap.Xs)) {
                OptionButton(Opt("NONE", folder == null) { onUpdate { it.putInFolder(app.key, null) } })
                s.folders.keys.forEach { f -> OptionButton(Opt(f, folder == f) { onUpdate { it.putInFolder(app.key, f) } }) }
                OptionButton(Opt("+ NEW", naming) { naming = !naming }, Modifier.testTag("newFolder"))
            }
        }
        if (naming) Row(Modifier.fillMaxWidth().height(48.dp).border(1.dp, t.line(.2f)).padding(start = Gap.L), verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(folderName, { folderName = it.uppercase().take(14) }, Modifier.weight(1f).testTag("folderName"), singleLine = true,
                textStyle = TextStyle(color = t.fg, fontSize = 14.sp, fontFamily = LocalDisplayFont.current), cursorBrush = SolidColor(t.fg),
                keyboardOptions = KeyboardOptions(KeyboardCapitalization.Characters),
                decorationBox = { f -> Box(contentAlignment = Alignment.CenterStart) { if (folderName.isEmpty()) HudText("FOLDER NAME", size = 12.sp, color = t.mute); f() } })
            HudButton({ if (folderName.isNotBlank()) { onUpdate { it.putInFolder(app.key, folderName) }; naming = false; folderName = "" } },
                Modifier.height(46.dp).background(t.fg).testTag("folderSave")) { HudText("ADD", Modifier.padding(horizontal = Gap.L), color = t.bg, spacing = 0.25.em) }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
            @Composable fun action(text: String, color: androidx.compose.ui.graphics.Color = t.fg, edge: androidx.compose.ui.graphics.Color = t.line(.3f), go: () -> Unit) =
                HudButton(go, Modifier.weight(1f).height(44.dp).border(1.dp, edge)) { HudText(text, size = 10.sp, color = color) }
            action(if (fav) "− FAV" else "+ FAV") { onUpdate { it.toggleFav(app.key) } }
            action(if (docked) "− DOCK" else "+ DOCK") {
                if (!docked && s.toggleDock(app.key) == s) note = "DOCK FULL // $MAX_DOCK MAX · REMOVE ONE FIRST" else onUpdate { it.toggleDock(app.key) }
            }
            action("ICON", go = onIcon)
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
            @Composable fun action(text: String, color: androidx.compose.ui.graphics.Color = t.fg, edge: androidx.compose.ui.graphics.Color = t.line(.3f), go: () -> Unit) =
                HudButton(go, Modifier.weight(1f).height(44.dp).border(1.dp, edge)) { HudText(text, size = 10.sp, color = color) }
            action(if (hidden) "UNHIDE" else "HIDE") { onUpdate { it.copy(hidden = if (hidden) it.hidden - app.key else it.hidden + app.key) }; onClose() }
            action("APP INFO", go = onInfo)
            action("UNINSTALL", accent, accent, onUninstall)
        }
        note?.let { Caption(it) }
    }
}
