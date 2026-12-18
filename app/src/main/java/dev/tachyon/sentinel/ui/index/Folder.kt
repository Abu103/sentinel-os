package dev.tachyon.sentinel.ui.index

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.ui.Badge
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.theme.fold
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.unfold

/** A folder in the INDEX: its name and count, opening in place to list its apps. */
@Composable
fun FolderRow(
    name: String, apps: List<AppEntry>, s: Settings, alerts: Map<String, Int>, onLaunch: (String) -> Unit, onHold: (String) -> Unit,
    icon: ((String) -> ImageBitmap?)?,
) {
    val t = LocalTokens.current
    var open by rememberSaveable(name) { mutableStateOf(false) }
    Column {
        HudButton({ open = !open }, Modifier.fillMaxWidth().height(52.dp).testTag("folder_$name"), label = "${if (open) "Close" else "Open"} folder $name") {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                Box(Modifier.size(28.dp).border(1.dp, t.line(.5f)), Alignment.Center) { HudText("${apps.size}", size = 10.sp, spacing = 0.em) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    HudText(name, size = 14.sp, display = true, spacing = 0.06.em)
                    Caption(apps.take(3).joinToString(" · ") { it.label(s) } + if (apps.size > 3) " …" else "")
                }
                apps.sumOf { alerts[it.key] ?: 0 }.takeIf { it > 0 }?.let { Badge(it) }
                LineIcon(if (open) Icons.UP else Icons.DOWN, size = 14.dp, color = t.dim)
            }
        }
        AnimatedVisibility(open, enter = unfold(), exit = fold()) {
            Column(Modifier.padding(start = Gap.L)) { apps.forEachIndexed { i, a -> IndexRow(a, i, s, alerts[a.key] ?: 0, onLaunch, onHold, null, icon) } }
        }
    }
}
