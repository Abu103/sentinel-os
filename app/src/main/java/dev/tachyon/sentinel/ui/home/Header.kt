package dev.tachyon.sentinel.ui.home

import dev.tachyon.sentinel.ui.launch.spot
import dev.tachyon.sentinel.ui.theme.LocalAccent2
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.silentAt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.blink
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap

/** Top row: unit id, live seconds and status. HEADER off leaves it out of home. */
@Composable
fun Header(s: Settings, seconds: () -> String) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Top) {
        Column(Modifier.spot("unit"), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
            HudText("UNIT // ${s.unitId}")
            if (s.unitSub.isNotBlank()) HudText(s.unitSub, color = t.dim)
        }
        // the settings button moved to the end of the INDEX
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                if (s.headerSecs) HudText("T+${seconds()}", color = t.dim)
                if (s.headerStatus) Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).alpha(blink()).background(LocalAccent2.current ?: LocalAccent.current))
                    val quiet = s.silentAt(java.time.LocalTime.now().hour)
                    HudText(if (s.silent) "SILENT RUN" else if (quiet) "QUIET HOURS" else s.statusWord, color = if (quiet) LocalAccent.current else t.dim)
                }
        }
    }
}
