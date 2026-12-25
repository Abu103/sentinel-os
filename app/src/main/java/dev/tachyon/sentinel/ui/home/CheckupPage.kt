package dev.tachyon.sentinel.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.checkupRows
import dev.tachyon.sentinel.system.Battery
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.LitIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** CHECKUP: battery, storage, updates and temperature, each with a tip from the state now. */
@Composable
fun CheckupPage(s: Settings, onClose: () -> Unit, onPage: (Action) -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val snap = rememberSystemSnapshot(s)
    val battery by Battery.state.collectAsState()
    BackHandler(onBack = onClose)
    val rows = checkupRows(battery?.level, battery?.charging == true, battery?.tempC, snap.storage.usedPct, snap.version, snap.update?.tag, !snap.updateOff)
    Column(Modifier.fillMaxSize().background(t.bg).testTag("checkupPage")) {
        SidePageHeader(Action.CHECKUP, "CHECKUP", onClose, onPage)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Gap.Page).padding(bottom = Gap.Xl), verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            rows.forEach { r ->
                Column(Modifier.fillMaxWidth().softPanel(20.dp).padding(14.dp).testTag("checkup_${r.area}"), verticalArrangement = Arrangement.spacedBy(Gap.S)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                        LitIcon(checkupIcon(r.area), 30.dp, hot = r.warn)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            HudText(r.area, size = 7.5.sp, color = if (r.warn) accent else t.dim, spacing = 0.2.em)
                            HudText(r.value, size = 17.sp, display = true, spacing = 0.02.em)
                        }
                    }
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (r.warn) accent.copy(alpha = .14f) else t.line(.06f)).padding(horizontal = 10.dp, vertical = 8.dp).testTag("checkupTip_${r.area}"), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
                        LineIcon(if (r.warn) Lucide.INFO else Icons.CHECK, size = 12.dp, color = if (r.warn) accent else t.dim, stroke = 2f)
                        HudText(r.tip, Modifier.weight(1f), size = 8.5.sp, color = if (r.warn) t.fg else t.dim, spacing = 0.12.em, maxLines = 2)
                    }
                }
            }
            HudText("CHECKUP TIPS FOLLOW THE PHONE'S STATE NOW", Modifier.align(Alignment.CenterHorizontally).padding(top = Gap.S), size = 7.sp, color = t.dim, spacing = 0.18.em)
        }
    }
}

private fun checkupIcon(area: String) = when (area) {
    "BATTERY" -> Lucide.BATTERY
    "STORAGE" -> Lucide.DRIVE
    "UPDATES" -> Lucide.REFRESH
    else -> Lucide.SUN
}
