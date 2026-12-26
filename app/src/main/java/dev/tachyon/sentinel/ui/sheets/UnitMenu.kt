package dev.tachyon.sentinel.ui.sheets

import dev.tachyon.sentinel.ui.picked
import dev.tachyon.sentinel.ui.onPicked

import dev.tachyon.sentinel.data.togglePrivate
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.readableAccent
import dev.tachyon.sentinel.ui.softEdge
import dev.tachyon.sentinel.ui.softBorder
import dev.tachyon.sentinel.ui.softFill
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.SoftSquare
import dev.tachyon.sentinel.ui.LitIcon
import dev.tachyon.sentinel.ui.home.AppIcon
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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

/**
 * Hold menu for one unit, in the 1.3 look: its icon and name, its own actions, label, type and folder, then the moves as tiles:
 * favorite, dock, icon, hide, private, app info and uninstall.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnitMenu(
    app: AppEntry, s: Settings, onUpdate: ((Settings) -> Settings) -> Unit, onInfo: () -> Unit, onUninstall: () -> Unit, onClose: () -> Unit, onIcon: () -> Unit = {},
    shortcuts: List<AppShortcut> = emptyList(), icon: ((String) -> ImageBitmap?)? = null, onShortcut: (String) -> Unit = {},
) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    var renaming by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf(cleanLabel(app.label(s))) }
    var note by remember { mutableStateOf<String?>(null) }
    val fav = app.key in s.favs; val docked = app.key in s.dockKeys; val hidden = app.key in s.hidden; val secret = app.key in s.privateApps
    val field = RoundedCornerShape(16.dp)

    Sheet(onClose, edge = softEdge(), scroll = true) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
            if (icon != null) AppIcon(app.key, s, icon, 46.dp) else LitIcon(Icons.APP, 46.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HudText(app.label(s), size = 16.sp, display = true, spacing = 0.04.em, raw = true)
                HudText(app.pkg, size = 9.sp, color = t.mute, spacing = 0.em)
            }
            SoftSquare(Icons.CLOSE, "Close", onClose, Modifier.testTag("menuClose"))
        }
        // the app's own actions first: a chat, a camera mode, a new note
        if (shortcuts.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Label("SHORTCUTS")
            shortcuts.forEach { cut ->
                HudButton({ onShortcut(cut.id) }, Modifier.fillMaxWidth().softPanel(16.dp).testTag("shortcut"), label = cut.label) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                        LitIcon(Lucide.ARROW_UP_RIGHT, 28.dp); HudText(cut.label, Modifier.weight(1f), size = 10.sp, spacing = 0.12.em)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(58.dp).softPanel(16.dp).padding(start = 14.dp, end = 6.dp), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
            if (!renaming) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) { HudText("LABEL", size = 7.sp, color = t.dim, spacing = 0.2.em); HudText(app.label(s), size = 13.sp, display = true, spacing = 0.em, raw = true) }
                Pill("RENAME") { renaming = true }
            } else {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    HudText("NEW LABEL · MAX 12", size = 7.sp, color = t.dim, spacing = 0.2.em)
                    BasicTextField(draft, { draft = cleanLabel(it) }, Modifier.fillMaxWidth().testTag("labelField"), singleLine = true,
                        textStyle = TextStyle(color = t.fg, fontSize = 15.sp, fontFamily = LocalDisplayFont.current), cursorBrush = SolidColor(t.fg),
                        keyboardOptions = KeyboardOptions(KeyboardCapitalization.Characters))
                }
                Pill("SAVE", solid = true) { onUpdate { it.withLabel(app.key, draft) }; renaming = false }
            }
        }
        // type: automatic unless the user picks one; AUTO goes back to the automatic guess
        val type = app.type(s); val manual = app.key in s.categories
        Row(Modifier.fillMaxWidth().height(50.dp).softPanel(16.dp).padding(horizontal = 6.dp), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
            fun pick(d: Int) = onUpdate { it.copy(categories = it.categories + (app.key to AppCategory.entries[Math.floorMod(type.ordinal + d, AppCategory.entries.size)])) }
            HudButton({ pick(-1) }, Modifier.size(38.dp), label = "Previous type") { LineIcon(Icons.LEFT, size = 14.dp, stroke = 2f) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                HudText("TYPE", size = 7.sp, color = t.dim, spacing = 0.2.em); HudText(if (manual) type.title else "${type.title} · AUTO", size = 10.sp, spacing = 0.12.em)
            }
            HudButton({ pick(1) }, Modifier.size(38.dp), label = "Next type") { LineIcon(Icons.RIGHT, size = 14.dp, stroke = 2f) }
            if (manual) Pill("AUTO") { onUpdate { it.copy(categories = it.categories - app.key) } }
        }
        // folder: none, one of yours, or a new one by name
        val folder = s.folderOf(app.key)
        var naming by remember { mutableStateOf(false) }
        var folderName by remember { mutableStateOf("") }
        Label("FOLDER")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip("NONE", folder == null) { onUpdate { it.putInFolder(app.key, null) } }
            s.folders.keys.forEach { f -> Chip(f, folder == f) { onUpdate { it.putInFolder(app.key, f) } } }
            Chip("+ NEW", naming, Modifier.testTag("newFolder")) { naming = !naming }
        }
        if (naming) Row(Modifier.fillMaxWidth().height(50.dp).softPanel(16.dp).padding(start = 14.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(folderName, { folderName = it.uppercase().take(14) }, Modifier.weight(1f).testTag("folderName"), singleLine = true,
                textStyle = TextStyle(color = t.fg, fontSize = 14.sp, fontFamily = LocalDisplayFont.current), cursorBrush = SolidColor(t.fg),
                keyboardOptions = KeyboardOptions(KeyboardCapitalization.Characters),
                decorationBox = { f -> Box(contentAlignment = Alignment.CenterStart) { if (folderName.isEmpty()) HudText("FOLDER NAME", size = 12.sp, color = t.mute); f() } })
            Pill("ADD", solid = true, modifier = Modifier.testTag("folderSave")) { if (folderName.isNotBlank()) { onUpdate { it.putInFolder(app.key, folderName) }; naming = false; folderName = "" } }
        }
        // the moves, as tiles that fill in while they are on
        Label("UNIT")
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
            Move(if (fav) "FAVORITE" else "+ FAVORITE", Lucide.STAR, fav, Modifier.weight(1f)) { onUpdate { it.toggleFav(app.key) } }
            Move(if (docked) "IN DOCK" else "+ DOCK", Lucide.DOCK, docked, Modifier.weight(1f)) {
                if (s.layoutLock) note = "LAYOUT LOCKED // UNLOCK IN SETTINGS › HOME"
                else if (!docked && s.toggleDock(app.key) == s) note = "DOCK FULL // $MAX_DOCK MAX · REMOVE ONE FIRST" else onUpdate { it.toggleDock(app.key) }
            }
            Move("ICON", Lucide.IMAGE, false, Modifier.weight(1f), onClick = onIcon)
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
            Move(if (hidden) "UNHIDE" else "HIDE", if (hidden) Lucide.EYE else Lucide.EYE_OFF, hidden, Modifier.weight(1f)) {
                onUpdate { it.copy(hidden = if (hidden) it.hidden - app.key else it.hidden + app.key) }; onClose()
            }
            Move(if (secret) "PRIVATE" else "+ PRIVATE", Icons.LOCK, secret, Modifier.weight(1f).testTag("toPrivate")) { onUpdate { it.togglePrivate(app.key) }; onClose() }
            Move("APP INFO", Lucide.INFO, false, Modifier.weight(1f), onClick = onInfo)
        }
        HudButton(onUninstall, Modifier.fillMaxWidth().height(48.dp).clip(field).background(accent.copy(alpha = .14f)), label = "Uninstall ${app.label(s)}") {
            Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                LineIcon(Lucide.TRASH, size = 14.dp, color = readableAccent(), stroke = 2f); HudText("UNINSTALL", size = 9.sp, color = readableAccent(), spacing = 0.2.em)
            }
        }
        note?.let { Caption(it) }
    }
}

@Composable
private fun Label(text: String) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth().padding(top = 2.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Box(Modifier.width(3.dp).height(11.dp).clip(RoundedCornerShape(2.dp)).background(LocalAccent.current))
        HudText(text, size = 9.sp, color = t.dim, spacing = 0.28.em)
        Box(Modifier.weight(1f).height(1.dp).background(t.line(.09f)))
    }
}

@Composable
private fun Pill(text: String, solid: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val t = LocalTokens.current
    HudButton(onClick, modifier.height(38.dp).clip(RoundedCornerShape(12.dp)).background(if (solid) t.fg else t.line(.08f)), label = text) {
        HudText(text, Modifier.padding(horizontal = 14.dp), size = 9.sp, color = if (solid) t.bg else t.fg, spacing = 0.2.em)
    }
}

@Composable
private fun Chip(text: String, on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val t = LocalTokens.current; val shape = RoundedCornerShape(11.dp)
    HudButton(onClick, modifier.height(32.dp).clip(shape).background(if (on) picked() else softFill()).then(if (on) Modifier else Modifier.softBorder(shape)), label = text) {
        HudText(text, Modifier.padding(horizontal = 12.dp), size = 8.sp, color = if (on) onPicked() else t.fg, spacing = 0.16.em)
    }
}

/** A move on the unit: its icon over its name, filled while it is on. */
@Composable
private fun Move(text: String, path: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val t = LocalTokens.current; val shape = RoundedCornerShape(16.dp)
    HudButton(onClick, modifier.height(64.dp).clip(shape).background(if (on) picked() else softFill()).then(if (on) Modifier else Modifier.softBorder(shape)), label = text) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
            LineIcon(path, size = 16.dp, color = if (on) onPicked() else LocalAccent.current, stroke = 2f)
            HudText(text, size = 7.sp, color = if (on) onPicked() else t.fg, spacing = 0.14.em)
        }
    }
}
