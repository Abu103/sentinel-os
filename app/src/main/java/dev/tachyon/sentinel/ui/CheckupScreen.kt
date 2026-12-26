package dev.tachyon.sentinel.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.CheckCard
import dev.tachyon.sentinel.data.CheckState
import dev.tachyon.sentinel.data.checkupSummary
import dev.tachyon.sentinel.system.readCheckup
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Checks the phone off the main thread once for every CHECKUP surface. */
@Composable
internal fun rememberCheckup(): State<List<CheckCard>?> {
    val ctx = LocalContext.current
    return produceState<List<CheckCard>?>(null, ctx) {
        value = withContext(Dispatchers.IO) { runCatching { readCheckup(ctx) }.getOrDefault(emptyList()) }
    }
}

/** The summary and the four CHECKUP cards shared by the full screen and the side page. */
@Composable
internal fun CheckupCards(cards: List<CheckCard>?) {
    val t = LocalTokens.current
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val list = cards
    Column(Modifier.fillMaxWidth().softPanel(24.dp).padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Caption("YOUR PHONE")
        HudText(list?.let(::checkupSummary) ?: "CHECKING…", size = 26.sp, display = true, spacing = 0.02.em)
        HudText(list?.let { "${it.count { c -> c.state == CheckState.GOOD }} OF ${it.size} LOOK FINE · TAP A CARD FOR ITS TIP" } ?: "", size = 9.sp, color = t.dim, spacing = 0.14.em)
    }
    list?.forEach { c -> Card(c, open == c.code) { open = if (open == c.code) null else c.code } }
}

/** CHECKUP: a health check for the phone, a summary on top and four cards that each open to a tip. */
@Composable
fun CheckupScreen(onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val t = LocalTokens.current
    val cards by rememberCheckup()
    Column(Modifier.fillMaxSize().background(t.bg).safeDrawingPadding().testTag("checkup")) {
        Row(Modifier.fillMaxWidth().padding(horizontal = Gap.Page, vertical = Gap.L), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
            SoftSquare(Icons.LEFT, "Back", onClose)
            SoftTitle("CHECKUP", Modifier.weight(1f))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Gap.Page).padding(bottom = Gap.Xl), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CheckupCards(cards)
        }
    }
}

@Composable
private fun Card(c: CheckCard, open: Boolean, onTap: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val watch = c.state == CheckState.WATCH
    val icon = when (c.code) { "BATTERY" -> Lucide.BATTERY; "STORAGE" -> Lucide.DATA; "TEMPERATURE" -> Lucide.THERMOMETER; else -> Lucide.SYSTEM }
    HudButton(onTap, Modifier.fillMaxWidth().testTag("check_${c.code}"), label = c.code) {
        Column(Modifier.fillMaxWidth().softPanel(20.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                LitIcon(icon, 34.dp, hot = watch)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HudText(c.code, size = 9.sp, color = t.dim, spacing = 0.2.em)
                    HudText(c.value, size = 15.sp, display = true, spacing = 0.em, raw = true)
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(if (watch) accent else t.fg.copy(alpha = .35f)))
                        HudText(if (watch) "LOOK" else "FINE", size = 8.sp, color = if (watch) accent else t.dim, spacing = 0.18.em)
                    }
                    HudText(c.note, size = 8.sp, color = t.dim, spacing = 0.12.em, raw = true)
                }
            }
            if (open) Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(t.bg).padding(14.dp)) {
                Text(c.tip, color = t.fg, fontSize = 12.sp, fontFamily = LocalTextFont.current, lineHeight = 17.sp)
            }
        }
    }
}
