package dev.tachyon.sentinel.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.DockLabel
import dev.tachyon.sentinel.data.DockStyle
import dev.tachyon.sentinel.data.IconSize
import dev.tachyon.sentinel.data.MAX_DOCK
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.dockApps
import dev.tachyon.sentinel.data.dockKeys
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.data.moveInDock
import dev.tachyon.sentinel.data.replaceInDock
import dev.tachyon.sentinel.data.toggleDock
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.home.AppIcon
import dev.tachyon.sentinel.ui.home.LocalAppIcon
import dev.tachyon.sentinel.ui.settings.OptionGroup
import dev.tachyon.sentinel.ui.settings.RowLabel
import dev.tachyon.sentinel.ui.settings.SettingRow
import dev.tachyon.sentinel.ui.settings.choices
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** The dock's apps, then its look. Shared by quick and full config. */
@Composable
fun DockEditor(s: Settings, apps: List<AppEntry>, onUpdate: Update) {
    DockApps(s, apps, onUpdate)
    DockLook(s, apps, onUpdate)
}

/** How the dock looks: its style as little docks, then labels and icon size. */
@Composable
fun DockLook(s: Settings, apps: List<AppEntry>, onUpdate: Update) {
    val few = dockApps(apps, s).take(4)
    SettingRow {
        RowLabel("DOCK STYLE")
        listOf(DockStyle.BRACKETS to DockStyle.RAIL, DockStyle.MINIMAL to DockStyle.TRAY).forEach { (a, b) ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                for (style in listOf(a, b)) StyleTile(style, s.dockStyle == style, few, s, Modifier.weight(1f)) { onUpdate { it.copy(dockStyle = style) } }
            }
        }
    }
    OptionGroup("DOCK LABELS", choices(s.dockLabel, DockLabel.BOTH to "BOTH", DockLabel.ICON to "ICON", DockLabel.NAME to "NAME") { v -> onUpdate { it.copy(dockLabel = v) } }, 3)
    OptionGroup("ICON SIZE", choices(s.iconSize, IconSize.S to "SMALL", IconSize.M to "MEDIUM", IconSize.L to "LARGE", IconSize.XL to "HUGE") { v -> onUpdate { it.copy(iconSize = v) } }, 4)
}

/** One dock style drawn small with the first apps of the dock. */
@Composable
private fun StyleTile(style: DockStyle, on: Boolean, apps: List<AppEntry>, s: Settings, modifier: Modifier, pick: () -> Unit) {
    val t = LocalTokens.current; val load = LocalAppIcon.current
    val shape = RoundedCornerShape(14.dp)
    HudButton(pick, modifier.clip(shape).background(t.line(.06f)).border(if (on) 2.dp else 1.dp, if (on) t.fg else t.line(.12f), shape).padding(Gap.M), label = style.name) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            val row = when (style) {
                DockStyle.RAIL -> Modifier.border(1.dp, t.line(.3f))
                DockStyle.TRAY -> Modifier.clip(RoundedCornerShape(10.dp)).background(t.line(.1f))
                else -> Modifier
            }
            Row(row.padding(5.dp), Arrangement.spacedBy(5.dp)) {
                apps.forEach { a ->
                    val cell = if (style == DockStyle.BRACKETS) Modifier.brackets(t.fg, 4.dp).padding(3.dp) else Modifier
                    Box(cell) { AppIcon(a.key, s, { load(it, s) }, 18.dp) }
                }
            }
            HudText(style.name, size = 9.sp, color = if (on) t.fg else t.dim, spacing = 0.2.em)
        }
    }
}

/** The dock itself, editable: tap an app to pick its slot (move, change, remove), tap the free slot to add one. Removing keeps the favorite. */
@Composable
fun DockApps(s: Settings, apps: List<AppEntry>, onUpdate: Update) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val load = LocalAppIcon.current
    val docked = dockApps(apps, s)
    var picked by remember { mutableStateOf<String?>(null) }
    var filling by remember { mutableStateOf<Int?>(null) } // the slot the search fills
    val pick = docked.firstOrNull { it.key == picked }
    SettingRow(gap = Gap.M) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(t.line(.06f)).padding(12.dp), Arrangement.spacedBy(8.dp)) {
            for (i in 0 until MAX_DOCK) {
                val a = docked.getOrNull(i)
                val on = a != null && a.key == picked
                val lift by animateDpAsState(if (on) (-5).dp else 0.dp, label = "lift")
                val cell = Modifier.weight(1f).aspectRatio(1f).offset(y = lift)
                when {
                    a != null -> HudButton({ picked = if (on) null else a.key; filling = null }, cell.then(if (on) Modifier.border(2.dp, accent, RoundedCornerShape(16.dp)).padding(4.dp) else Modifier), label = "Pick ${a.label(s)}") {
                        AppIcon(a.key, s, { load(it, s) }, 40.dp)
                    }
                    i == docked.size -> HudButton({ picked = null; filling = i }, cell.dashed(if (filling == i) accent else t.line(.35f)), label = "Add to slot ${i + 1}") {
                        LineIcon(Lucide.PLUS, size = 16.dp, color = if (filling == i) accent else t.dim)
                    }
                    else -> Box(cell.dashed(t.line(.12f)))
                }
            }
        }
        if (pick != null) {
            val i = docked.indexOf(pick); val name = pick.label(s)
            Caption("SLOT ${i + 1} · $name", color = t.fg)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                Tool("Move $name left", Modifier.weight(1f), i > 0) { onUpdate { it.moveInDock(pick.key, -1) } }
                Tool("Move $name right", Modifier.weight(1f), i < docked.lastIndex, icon = Icons.RIGHT) { onUpdate { it.moveInDock(pick.key, 1) } }
                Tool("Change $name", Modifier.weight(2f), text = "CHANGE", tint = if (filling == i) accent else null) { filling = if (filling == i) null else i }
                Tool("Remove $name", Modifier.weight(2f), text = "REMOVE", tint = accent) { onUpdate { it.toggleDock(pick.key) }; picked = null; filling = null }
            }
        }
        Caption("${docked.size} OF $MAX_DOCK · TAP AN APP TO PICK IT", color = t.mute)
        AnimatedVisibility(filling != null) {
            val slot = filling ?: return@AnimatedVisibility
            val old = docked.getOrNull(slot)
            Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
                Caption(old?.let { "SLOT ${slot + 1} · IN PLACE OF ${it.label(s)}" } ?: "SLOT ${slot + 1} · ADD AN APP")
                AppSearch(apps.filter { it.key !in s.dockKeys && it.key !in s.hidden }, s) { a ->
                    onUpdate { if (old != null) it.replaceInDock(old.key, a.key) else it.toggleDock(a.key) }
                    picked = old?.let { a.key }; filling = null
                }
            }
        }
    }
}

/** A search field and its first matches; tapping one hands it to [onPick]. */
@Composable
private fun AppSearch(apps: List<AppEntry>, s: Settings, onPick: (AppEntry) -> Unit) {
    val t = LocalTokens.current; val load = LocalAppIcon.current
    var query by remember { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    BasicTextField(
        query, { query = it }, Modifier.fillMaxWidth().height(44.dp).focusRequester(focus).testTag("dockSearch"), singleLine = true,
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
    if (query.isBlank()) return
    val matches = apps.filter { it.label(s).contains(query.trim(), ignoreCase = true) }.sortedBy { it.label(s) }.take(6)
    if (matches.isEmpty()) Caption("NO MATCH")
    for (a in matches) {
        val name = a.label(s)
        HudButton({ onPick(a); query = ""; keyboard?.hide() }, Modifier.fillMaxWidth().height(48.dp).border(1.dp, t.line(.2f), RoundedCornerShape(12.dp)).padding(horizontal = Gap.M), label = "Add $name") {
            Row(Modifier.fillMaxSize(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                AppIcon(a.key, s, { load(it, s) }, 28.dp)
                HudText(name, Modifier.weight(1f))
                LineIcon(Lucide.PLUS, size = 14.dp)
            }
        }
    }
}

/** A button under the dock: an arrow, or a word. Dimmed and inert when [enabled] is false. */
@Composable
private fun Tool(label: String, modifier: Modifier, enabled: Boolean = true, icon: String = Icons.LEFT, text: String? = null, tint: Color? = null, onClick: () -> Unit) {
    val t = LocalTokens.current
    val color = if (!enabled) t.line(.25f) else tint ?: t.fg
    HudButton({ if (enabled) onClick() }, modifier.height(44.dp).clip(RoundedCornerShape(12.dp)).background(if (tint != null) tint.copy(alpha = .12f) else t.line(.08f)), label = label) {
        if (text != null) HudText(text, size = 10.sp, color = color, spacing = 0.2.em) else LineIcon(icon, size = 14.dp, color = color)
    }
}

private fun Modifier.dashed(color: Color) = drawBehind {
    drawRoundRect(color, cornerRadius = CornerRadius(14.dp.toPx()), style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))))
}
