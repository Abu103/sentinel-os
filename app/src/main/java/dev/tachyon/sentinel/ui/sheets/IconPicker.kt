package dev.tachyon.sentinel.ui.sheets

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.AppsRepository
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.iconRef
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.system.IconPacks
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.settings.Opt
import dev.tachyon.sentinel.ui.settings.OptionGrid
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import dev.tachyon.sentinel.ui.theme.Gap

/** Pick any icon from any installed icon pack for one app; search narrows the grid by the icon's name. */
@Composable
fun IconPicker(app: AppEntry, s: Settings, repo: AppsRepository, onUpdate: ((Settings) -> Settings) -> Unit, onClose: () -> Unit) {
    val t = LocalTokens.current; val ctx = LocalContext.current
    val packs = remember { IconPacks.installed(ctx) }
    var pack by remember { mutableStateOf(s.iconPack.ifEmpty { packs.firstOrNull()?.first.orEmpty() }) }
    var query by remember { mutableStateOf("") }
    val names by produceState(emptyList<String>(), pack) { value = withContext(Dispatchers.IO) { repo.packFor(pack)?.names.orEmpty() } }
    val shown = remember(names, query) { names.filter { it.replace('_', ' ').contains(query.trim(), ignoreCase = true) } }
    Sheet(onClose, edge = LocalAccent.current) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            HudText("ICON // ${app.label(s)}", size = 15.sp, display = true, spacing = 0.08.em, raw = true)
            HudButton(onClose, Modifier.height(44.dp).brackets(t.fg)) { HudText("CLOSE", Modifier.padding(horizontal = Gap.L), color = t.soft, spacing = 0.25.em) }
        }
        if (packs.isEmpty()) {
            Caption("NO ICON PACKS INSTALLED // PACKS MADE FOR NOVA OR LAWNCHAIR WORK HERE")
            return@Sheet
        }
        if (packs.size > 1) OptionGrid(packs.map { (pkg, name) -> Opt(name.uppercase(), pack == pkg) { pack = pkg; query = "" } }, 2)
        BasicTextField(
            query, { query = it }, Modifier.fillMaxWidth().height(40.dp).testTag("iconSearch"), singleLine = true,
            textStyle = TextStyle(color = t.fg, fontSize = 13.sp, letterSpacing = 0.12.em, fontFamily = LocalTextFont.current), cursorBrush = SolidColor(t.fg),
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Characters),
            decorationBox = { field ->
                Box(Modifier.fillMaxSize(), Alignment.CenterStart) {
                    if (query.isEmpty()) HudText("SEARCH ${names.size} ICONS", size = 13.sp, color = t.mute, spacing = 0.12.em)
                    field()
                    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(1.dp).background(t.line(.35f)))
                }
            },
        )
        LazyVerticalGrid(GridCells.Fixed(5), Modifier.fillMaxWidth().heightIn(max = 340.dp), horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            items(shown, key = { it }) { name ->
                val bmp by produceState<ImageBitmap?>(null, pack, name) { value = withContext(Dispatchers.IO) { repo.packIcon(pack, name) } }
                val picked = s.customIcons[app.key] == iconRef(pack, name)
                HudButton({ onUpdate { it.copy(customIcons = it.customIcons + (app.key to iconRef(pack, name))) }; onClose() },
                    Modifier.aspectRatio(1f).border(1.dp, if (picked) LocalAccent.current else t.line(.15f)), label = name.replace('_', ' ')) {
                    bmp?.let { Image(it, null, Modifier.fillMaxSize().padding(Gap.S)) }
                }
            }
        }
        if (app.key in s.customIcons) HudButton({ onUpdate { it.copy(customIcons = it.customIcons - app.key) }; onClose() }, Modifier.fillMaxWidth().height(44.dp).border(1.dp, t.line(.3f))) {
            HudText("BACK TO THE AUTOMATIC ICON", size = 10.sp, spacing = 0.2.em)
        }
    }
}
