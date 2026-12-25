package dev.tachyon.sentinel.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.BuildConfig
import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.data.Release
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.UpdateChannel
import dev.tachyon.sentinel.data.checkupRows
import dev.tachyon.sentinel.data.dataText
import dev.tachyon.sentinel.data.fuelText
import dev.tachyon.sentinel.data.spanText
import dev.tachyon.sentinel.data.updateTip
import dev.tachyon.sentinel.data.uptimeText
import dev.tachyon.sentinel.system.Battery
import dev.tachyon.sentinel.system.RamInfo
import dev.tachyon.sentinel.system.StorageInfo
import dev.tachyon.sentinel.system.UpdateCheck
import dev.tachyon.sentinel.system.mobileData
import dev.tachyon.sentinel.system.monthStart
import dev.tachyon.sentinel.system.network
import dev.tachyon.sentinel.system.ramInfo
import dev.tachyon.sentinel.system.screenTime
import dev.tachyon.sentinel.system.storageInfo
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.LitIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** One live reading of the phone's state for the SYSTEM page. */
data class SystemSnapshot(
    val storage: StorageInfo, val ram: RamInfo, val net: String, val dataBytes: Long?, val screenMinutes: Long?,
    val uptimeMs: Long, val version: String, val update: Release?, val updateOff: Boolean,
)

/** Reads the phone's stats off the main thread and follows the battery; refreshed every minute while a page shows it. */
@Composable
internal fun rememberSystemSnapshot(s: Settings): SystemSnapshot {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { Battery.start(ctx) }
    val tick by produceState(0, s.updates) { while (true) { delay(60_000); value = value + 1 } }
    val snapshot by produceState(
        SystemSnapshot(StorageInfo(0, 0, 0), RamInfo(0, 0, 0), "--", null, null, 0L, BuildConfig.VERSION_NAME, null, s.updates == UpdateChannel.OFF),
        tick, s.updates,
    ) {
        val update = try { UpdateCheck.check(ctx, s.updates, BuildConfig.VERSION_NAME) } catch (_: Exception) { null }
        value = withContext(Dispatchers.IO) {
            SystemSnapshot(storageInfo(), ramInfo(ctx), network(ctx), mobileData(ctx, monthStart()), screenTime(ctx)?.sum()?.div(60_000),
                android.os.SystemClock.elapsedRealtime(), BuildConfig.VERSION_NAME, update, s.updates == UpdateChannel.OFF)
        }
    }
    return snapshot
}

/** SYSTEM: the phone's live stats in the 1.3 look, with a page switch to the other side pages. */
@Composable
fun SystemPage(s: Settings, onClose: () -> Unit, onPage: (Action) -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val snap = rememberSystemSnapshot(s)
    val battery by Battery.state.collectAsState()
    BackHandler(onBack = onClose)
    val updateLine = updateTip(snap.update?.tag, !snap.updateOff)
    val checks = checkupRows(battery?.level, battery?.charging == true, battery?.tempC, snap.storage.usedPct, snap.version, snap.update?.tag, !snap.updateOff)
    val warnCount = checks.count { it.warn }
    Column(Modifier.fillMaxSize().background(t.bg).testTag("systemPage")) {
        SidePageHeader(Action.SYSTEM, "SYSTEM", onClose, onPage)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Gap.Page).padding(bottom = Gap.Xl), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionLabel("POWER")
            StatRow(if (battery?.charging == true) Lucide.BATTERY_CHARGING else Lucide.BATTERY, "BATTERY",
                battery?.let { "${it.level}%" } ?: "--", battery?.let { fuelText(it.minutes, it.charging) } ?: "", warn = battery?.let { !it.charging && it.level <= 15 } == true)
            SectionLabel("STORAGE")
            StatRow(Lucide.DRIVE, "STORAGE", "${snap.storage.usedPct}%", listOf(dataText(snap.storage.freeBytes), "FREE").joinToString(" · "), warn = snap.storage.usedPct >= 90)
            SectionLabel("MEMORY")
            StatRow(Lucide.GAUGE, "RAM", "${snap.ram.usedPct}%", listOf(dataText(snap.ram.usedBytes), "USED").joinToString(" · "), warn = snap.ram.usedPct >= 90)
            SectionLabel("NETWORK")
            StatRow(Lucide.WIFI, "NETWORK", snap.net, snap.dataBytes?.let { listOf(dataText(it), "USED", "THIS MONTH").joinToString(" · ") } ?: "NO DATA ACCESS", warn = false)
            SectionLabel("SCREEN TIME")
            StatRow(Lucide.CLOCK, "TODAY", snap.screenMinutes?.let { spanText(it) } ?: "--", if (snap.screenMinutes == null) "NEEDS USAGE ACCESS" else "", warn = false)
            SectionLabel("PHONE")
            StatRow(Lucide.ARCHIVE, "UPTIME", uptimeText(snap.uptimeMs), "", warn = false)
            StatRow(Lucide.REFRESH, "UPDATES", "v${snap.version}", updateLine, warn = snap.update != null && !snap.updateOff)
            SectionLabel("CHECKUP")
            Column(Modifier.fillMaxWidth().softPanel(20.dp).padding(14.dp).testTag("checkupSummary"), verticalArrangement = Arrangement.spacedBy(Gap.M)) {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                    LitIcon(Lucide.SHIELD, 30.dp, hot = warnCount > 0)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        HudText(if (warnCount == 0) "ALL CLEAR" else "$warnCount TO CHECK", size = 9.sp, color = if (warnCount > 0) accent else t.fg, spacing = 0.16.em)
                        HudText("BATTERY · STORAGE · UPDATES · TEMPERATURE", size = 7.sp, color = t.dim, spacing = 0.14.em)
                    }
                }
                HudButton({ onPage(Action.CHECKUP) }, Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(13.dp)).background(t.fg).testTag("openCheckup"), label = "Open the checkup") {
                    HudText("OPEN CHECKUP", size = 9.sp, color = t.bg, spacing = 0.22.em)
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth().padding(top = Gap.M, bottom = 2.dp), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
        Box(Modifier.size(3.dp, 11.dp).background(LocalAccent.current, RoundedCornerShape(2.dp)))
        HudText(text, size = 8.sp, color = t.dim, spacing = 0.28.em)
    }
}

@Composable
private fun StatRow(icon: String, label: String, value: String, line: String, warn: Boolean) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Row(Modifier.fillMaxWidth().softPanel(18.dp).padding(horizontal = 12.dp, vertical = 10.dp).testTag("systemStat_$label"), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
        LitIcon(icon, 30.dp, hot = warn)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            HudText(label, size = 7.5.sp, color = if (warn) accent else t.dim, spacing = 0.2.em)
            HudText(value, size = 16.sp, display = true, spacing = 0.02.em)
            if (line.isNotEmpty()) HudText(line, size = 7.5.sp, color = t.dim, spacing = 0.14.em, maxLines = 1)
        }
    }
}
