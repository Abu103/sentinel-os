package dev.tachyon.sentinel.ui.index

import dev.tachyon.sentinel.ui.readableAccent
import androidx.compose.foundation.layout.padding
import dev.tachyon.sentinel.ui.soft
import dev.tachyon.sentinel.ui.FavMark
import dev.tachyon.sentinel.ui.Badge

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppEntry
import androidx.compose.ui.graphics.ImageBitmap
import dev.tachyon.sentinel.ui.home.AppIcon
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap

@Composable
fun IndexRow(
    a: AppEntry, i: Int, s: Settings, alert: Int, onLaunch: (String) -> Unit, onHold: (String) -> Unit, onMove: ((String, Int) -> Unit)?,
    icon: ((String) -> ImageBitmap?)? = null,
) {
    val t = LocalTokens.current; val fav = a.key in s.favs; val name = a.label(s)
    Row(
        Modifier.fillMaxWidth().then(if (s.soft) Modifier else Modifier.drawBehind { drawLine(t.line(.1f), Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) })
            .then(if (a.key in s.hidden) Modifier.alpha(.45f) else Modifier),
        Arrangement.spacedBy(Gap.Xs), Alignment.CenterVertically,
    ) {
        HudButton({ onLaunch(a.key) }, Modifier.weight(1f).heightIn(min = 58.dp), label = name, onLongClick = { onHold(a.key) }) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                // 1.3 keeps the number and moves the star to the end of the row
                Box(Modifier.width(if (s.soft) 22.dp else 30.dp), Alignment.CenterStart) { if (fav && !s.soft) FavMark(true, Modifier.testTag("favMark"), 15.dp) else HudText((i + 1).toString().padStart(2, '0'), color = t.dim) }
                // APP ICONS: the same icon the dock shows, as big as the row allows (rows are at least 58 dp, and grow with HUGE icons)
                if (icon != null) Box(Modifier.size(s.iconSize.dp.dp).testTag("rowIcon"), Alignment.Center) { AppIcon(a.key, s, icon, s.iconSize.dp.dp) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                        HudText(name, Modifier.weight(1f, fill = false).testTag("rowLabel"), size = 13.sp, display = true, spacing = 0.06.em)
                        if (alert > 0) Badge(alert)
                    }
                    if (s.showPkg) HudText(a.pkg, size = 10.sp, color = t.mute, spacing = 0.em)
                }
                if (fav && s.soft) FavMark(true, Modifier.padding(end = Gap.S).testTag("favMark"), 15.dp, readableAccent(t.bg))
            }
        }
        if (onMove != null) for ((dir, icon, word) in listOf(Triple(-1, Icons.UP, "up"), Triple(1, Icons.DOWN, "down")))
            HudButton({ onMove(a.key, dir) }, Modifier.size(44.dp).border(1.dp, t.line(.3f)), label = "Move $name $word") { LineIcon(icon, size = 14.dp) }
    }
}
