package dev.tachyon.sentinel.ui.index

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.system.WorkProfile
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.home.AppIcon
import dev.tachyon.sentinel.ui.home.SoftLabel
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** RECENT ROW: the apps opened last, newest first, in one row at the top of the INDEX. */
@Composable
internal fun RecentRow(recent: List<AppEntry>, s: Settings, icon: (String) -> ImageBitmap?, launch: (String) -> Unit, hold: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SoftLabel("RECENT")
        Row(Modifier.fillMaxWidth().testTag("recentRow"), Arrangement.SpaceBetween) {
            recent.forEach { a ->
                HudButton({ launch(a.key) }, Modifier.width(64.dp).testTag("recent_${a.key}"), label = a.label(s), onLongClick = { hold(a.key) }) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AppIcon(a.key, s, icon, s.iconSize.dp.dp)
                        HudText(a.label(s), size = 7.sp, color = LocalTokens.current.dim, spacing = 0.1.em, raw = true)
                    }
                }
            }
        }
    }
}

/** PERSONAL or WORK, and the switch that pauses work apps (they grey out and stay quiet until it's off). */
@Composable
internal fun WorkTabs(work: Boolean, userId: Int, pick: (Boolean) -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val ctx = LocalContext.current
    var paused by remember { mutableStateOf(false) }
    LaunchedEffect(userId) { paused = WorkProfile.paused(ctx, userId) }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        listOf("PERSONAL" to false, "WORK" to true).forEach { (word, on) ->
            val lit = work == on
            HudButton({ pick(on) }, Modifier.height(32.dp).clip(RoundedCornerShape(11.dp)).background(if (lit) t.fg else t.line(.06f)).testTag("tab_$word"), label = word) {
                Row(Modifier.padding(horizontal = 12.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                    if (on) LineIcon(Lucide.BRIEFCASE, size = 13.dp, color = if (lit) t.bg else t.fg, stroke = 2f)
                    HudText(word, size = 8.sp, color = if (lit) t.bg else t.fg, spacing = 0.16.em)
                }
            }
        }
        if (work) HudButton({ if (WorkProfile.pause(ctx, userId, !paused)) paused = !paused }, Modifier.height(32.dp).testTag("pauseWork"),
            label = if (paused) "Turn work apps on" else "Pause work apps") {
            HudText(if (paused) "PAUSED · TAP TO RESUME" else "PAUSE WORK", Modifier.padding(horizontal = 8.dp), size = 8.sp, color = if (paused) accent else t.dim, spacing = 0.16.em)
        }
    }
}
