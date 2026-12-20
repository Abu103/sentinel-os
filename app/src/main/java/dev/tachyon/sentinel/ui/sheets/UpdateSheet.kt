package dev.tachyon.sentinel.ui.sheets

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.NoteGroup
import dev.tachyon.sentinel.data.Release
import dev.tachyon.sentinel.data.parseNotes
import dev.tachyon.sentinel.system.UpdateState
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.Hatch
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.home.Tool
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val EXTERNAL = "M15 3h6v6M10 14 21 3M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6"
private const val ARROW = "M5 12h14M12 5l7 7-7 7"
private const val DOWNLOAD = "M12 15V3M7 10l5 5 5-5M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"

/**
 * A new version, popping up from the bottom like the month peek: the jump from this version to it, its size, what's new
 * grouped by area, and LATER or INSTALL UPDATE at the bottom. The install button fills with the download.
 */
@Composable
fun UpdateSheet(r: Release, current: String, state: UpdateState, onInstall: () -> Unit, onPage: () -> Unit, onLater: () -> Unit, onClose: () -> Unit) =
    Sheet(onClose, edge = LocalAccent.current) {
        val t = LocalTokens.current; val accent = LocalAccent.current; val ctx = LocalContext.current
        val card = lerp(t.panel, t.fg, .05f); val round = RoundedCornerShape(20.dp)
        val groups = remember(r.notes) { parseNotes(r.notes) }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                HudText("UPDATE", size = 18.sp, display = true, spacing = 0.04.em)
                Hatch(Modifier.size(64.dp, 5.dp))
            }
            Tool(EXTERNAL, "Open the release on GitHub", onClick = onPage)
            Tool(Icons.CLOSE, "Close", onClick = onClose)
        }
        Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            Row(Modifier.fillMaxWidth().clip(round).background(card).border(1.dp, t.line(.1f), round).padding(18.dp, 16.dp).testTag("updateVersions"),
                Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                HudText(current.substringBefore('-'), size = 12.sp, display = true, color = t.dim, spacing = 0.em)
                LineIcon(ARROW, size = 15.dp, color = t.dim)
                HudText(r.tag.removePrefix("v").substringBefore('-'), Modifier.weight(1f), size = 21.sp, display = true, spacing = 0.em)
                if (r.beta) HudText("BETA", Modifier.background(accent, CircleShape).padding(10.dp, 5.dp), size = 9.sp, color = t.bg, spacing = 0.2.em)
            }
            Row(Modifier.padding(horizontal = Gap.Xs), Arrangement.spacedBy(Gap.L)) {
                if (r.size > 0) Fact("SIZE", "%.1f MB".format(Locale.ROOT, r.size / 1_048_576f))
                if (r.date.isNotEmpty()) Fact("OUT", released(r.date))
                Fact("KEEPS", "YOUR SETTINGS")
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            Caption("WHAT'S NEW", color = t.dim)
            Column(Modifier.fillMaxWidth().heightIn(max = 340.dp).verticalScroll(rememberScrollState()).testTag("updateNotes"), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                if (groups.isEmpty()) Caption("THE NOTES ARE ON THE RELEASE PAGE", color = t.mute)
                groups.forEachIndexed { i, g -> Notes(i, g, open = i == 0) }
            }
        }
        if (r.apk.isNotBlank() && !ctx.packageManager.canRequestPackageInstalls())
            Caption("ANDROID ASKS ONCE TO ALLOW INSTALLS FROM SENTINEL", Modifier.align(Alignment.CenterHorizontally), color = t.dim)
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
            val shape = RoundedCornerShape(18.dp)
            HudButton(onLater, Modifier.weight(1f).height(56.dp).border(1.dp, t.line(.25f), shape).testTag("updateLater"), label = "Later") {
                HudText("LATER", size = 10.sp, spacing = 0.2.em)
            }
            val busy = state is UpdateState.Downloading || state == UpdateState.Installing
            HudButton(onInstall, Modifier.weight(1.6f).height(56.dp).clip(shape).background(if (busy) t.line(.15f) else t.fg).testTag("updateInstall"), label = "Install update") {
                if (state is UpdateState.Downloading) Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().fillMaxWidth(state.progress.coerceIn(0f, 1f)).background(accent))
                Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                    val label = when (state) {
                        is UpdateState.Downloading -> "DOWNLOADING ${(state.progress * 100).toInt()}%"
                        UpdateState.Installing -> "INSTALLING"
                        UpdateState.Failed -> "TRY AGAIN"
                        UpdateState.Idle -> if (r.apk.isBlank()) "GET IT ON GITHUB" else "INSTALL UPDATE"
                    }
                    if (!busy) LineIcon(DOWNLOAD, size = 15.dp, color = t.bg)
                    HudText(label, size = 10.sp, color = if (busy) t.fg else t.bg, spacing = 0.2.em)
                }
            }
        }
    }

@Composable
private fun Fact(k: String, v: String) = Row(horizontalArrangement = Arrangement.spacedBy(Gap.Xs)) {
    Caption(k, color = LocalTokens.current.dim); Caption(v, color = LocalTokens.current.fg)
}

/** "TODAY", "YESTERDAY" or "19 DEC" for a release date like 2026-12-19. */
private fun released(date: String) = runCatching {
    val d = LocalDate.parse(date); val today = LocalDate.now()
    when (d) { today -> "TODAY"; today.minusDays(1) -> "YESTERDAY"; else -> d.format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)).uppercase(Locale.ROOT) }
}.getOrDefault(date)

/** One area of the notes: a numbered card that opens to its changes. */
@Composable
private fun Notes(i: Int, g: NoteGroup, open: Boolean) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val round = RoundedCornerShape(20.dp)
    var shown by remember { mutableStateOf(open) }
    val turn by animateFloatAsState(if (shown) 180f else 0f, label = "chevron")
    Column(Modifier.fillMaxWidth().clip(round).background(lerp(t.panel, t.fg, .05f)).border(1.dp, t.line(.1f), round).animateContentSize().testTag("notes_${g.title}")) {
        HudButton({ shown = !shown }, Modifier.fillMaxWidth(), label = g.title) {
            Row(Modifier.fillMaxWidth().padding(14.dp, 12.dp), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).background(t.line(.08f), RoundedCornerShape(11.dp)), Alignment.Center) {
                    HudText("%02d".format(i + 1), size = 11.sp, display = true, color = accent, spacing = 0.em)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    HudText(g.title, size = 10.sp, spacing = 0.2.em, maxLines = 1)
                    Caption("${g.items.size} CHANGE${if (g.items.size > 1) "S" else ""}", color = t.dim)
                }
                LineIcon(Icons.DOWN, Modifier.graphicsLayer { rotationZ = turn }, size = 15.dp, color = t.dim)
            }
        }
        if (shown) Column(Modifier.padding(start = 62.dp, end = 16.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            g.items.forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(Gap.S)) {
                    Box(Modifier.padding(top = 5.dp).size(5.dp).background(accent, CircleShape))
                    HudText(line, size = 11.sp, color = t.soft, spacing = 0.02.em)
                }
            }
        }
    }
}
