package dev.tachyon.sentinel.ui.index

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.data.recentKeys
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.home.AppIcon
import dev.tachyon.sentinel.ui.soft
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** The recent keys mapped to their installed apps, newest first. */
fun recentApps(lasts: Map<String, Long>, s: Settings, apps: List<AppEntry>): List<AppEntry> {
    val byKey = apps.associateBy { it.key }
    return recentKeys(lasts, s, byKey.keys).mapNotNull { byKey[it] }
}

/** The apps launched last, at the top of the INDEX: an icon and a name, one tap to open. */
@Composable
fun RecentRow(apps: List<AppEntry>, s: Settings, icon: (String) -> ImageBitmap?, onLaunch: (String) -> Unit, modifier: Modifier = Modifier) {
    val t = LocalTokens.current
    val shape = RoundedCornerShape(16.dp)
    val tile = if (s.soft) Modifier.softPanel(16.dp) else Modifier.clip(shape).background(t.line(.05f)).border(1.dp, t.line(.14f), shape)
    Column(modifier.fillMaxWidth().padding(bottom = Gap.S).testTag("recentRow")) {
        HudText("RECENT", Modifier.padding(start = 2.dp, bottom = Gap.S), size = 8.sp, color = t.dim, spacing = 0.2.em)
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
            apps.forEach { a ->
                HudButton({ onLaunch(a.key) }, Modifier.weight(1f).height(58.dp).then(tile).testTag("recent_${a.key}"), label = "Recent: ${a.label(s)}") {
                    Column(Modifier.padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AppIcon(a.key, s, icon, 26.dp)
                        HudText(a.label(s), size = 7.sp, spacing = 0.08.em, raw = true)
                    }
                }
            }
            repeat((4 - apps.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
        }
    }
}
