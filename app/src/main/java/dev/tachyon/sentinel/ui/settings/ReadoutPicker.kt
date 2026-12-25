package dev.tachyon.sentinel.ui.settings

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.ReadoutGroup
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.pickSlot
import dev.tachyon.sentinel.data.readoutInfo
import dev.tachyon.sentinel.system.Access
import dev.tachyon.sentinel.system.readout
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.sheets.Update
import dev.tachyon.sentinel.ui.readoutIcon
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The READOUTS page's slots: the three as home shows them, then every readout as a tile with its icon, what it shows
 * and a live value. Tap a readout and the slots light up; tap the one it goes in. One already in use swaps places.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReadoutPicker(s: Settings, access: Access, grants: Grants, onUpdate: Update) {
    val t = LocalTokens.current; val ctx = LocalContext.current
    var held by rememberSaveable { mutableStateOf<Readout?>(null) }
    // picking one further down brings the slots back into view
    val top = remember { BringIntoViewRequester() }
    LaunchedEffect(held) { if (held != null) top.bringIntoView() }
    val values by produceState(emptyMap<Readout, String>()) {
        value = withContext(Dispatchers.IO) { Readout.entries.associateWith { readout(it, ctx) }.filterValues { it != "--" } }
    }
    // what each readout still needs before it can show anything, and how to ask for it
    val needs = mapOf(Readout.STEPS to (access.steps to grants.steps), Readout.NEXT to (access.calendar to grants.calendar),
        Readout.DATA to (access.usage to grants.usage), Readout.SCREEN to (access.usage to grants.usage), Readout.NOTIF to (access.notifications to grants.notifications), Readout.DEVS to (access.bluetooth to grants.bluetooth))
    Group("ON HOME") {
        SettingRow(held?.let { "${it.name} · TAP THE SLOT IT GOES IN" } ?: "TAP A READOUT BELOW, THEN ITS SLOT HERE", Modifier.bringIntoViewRequester(top)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                s.slots.forEachIndexed { i, r -> Slot(r, values[r], i, held != null, Modifier.weight(1f)) { held?.let { h -> onUpdate { it.copy(slots = pickSlot(it.slots, i, h)) } }; held = null } }
            }
        }
    }
    Group("READOUTS") {
        ReadoutGroup.entries.forEach { group ->
            SettingRow {
                HudText(group.name, size = 8.sp, color = t.mute, spacing = 0.3.em)
                Readout.entries.filter { readoutInfo(it).first == group }.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                        pair.forEach { r ->
                            val (granted, grant) = needs[r] ?: (true to {})
                            Tile(r, values[r], s.slots.indexOf(r), r == held, !granted, Modifier.weight(1f)) {
                                held = if (held == r) null else r
                                if (held != null && !granted) grant()
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** One slot as home draws it: a line with the icon badge, the name and the value; all three light up while a readout waits for its place. */
@Composable
private fun Slot(r: Readout, value: String?, i: Int, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val mark = if (on) accent else t.fg
    HudButton(onClick, modifier.testTag("slot_$i"), label = "Slot ${i + 1}, ${r.name}") {
        Column(Modifier.fillMaxWidth().background(if (on) t.fg.copy(alpha = .05f) else t.bg.copy(alpha = 0f), RoundedCornerShape(8.dp)).padding(6.dp, 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(1.dp).background(if (on) accent else t.fg.copy(alpha = .25f)))
                Box(Modifier.padding(start = 6.dp).size(20.dp).background(mark, RoundedCornerShape(5.dp)), Alignment.Center) { LineIcon(readoutIcon(r), size = 12.dp, color = t.bg) }
            }
            HudText(r.name, Modifier.padding(top = 6.dp), size = 8.5.sp, color = t.dim, spacing = 0.3.em)
            HudText(value ?: "--", Modifier.padding(top = 6.dp), size = 15.sp, display = true)
            HudText("SLOT 0${i + 1}", Modifier.padding(top = 6.dp), size = 7.5.sp, color = if (on) accent else t.mute, spacing = 0.24.em)
        }
    }
}

/** One readout to pick: icon, name and live value, what it shows, and whether a slot already has it or it needs access. */
@Composable
private fun Tile(r: Readout, value: String?, at: Int, here: Boolean, locked: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val shape = RoundedCornerShape(8.dp)
    HudButton(onClick, modifier.testTag("pick_${r.name}"), label = "${r.name}: ${readoutInfo(r).second}") {
        Column(Modifier.fillMaxWidth().heightIn(min = 76.dp).background(if (here) accent.copy(alpha = .08f) else t.bg.copy(alpha = 0f), shape)
            .border(1.dp, when { here -> accent; at >= 0 -> t.fg.copy(alpha = .3f); else -> t.fg.copy(alpha = .12f) }, shape).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(22.dp).background(if (here) accent else t.fg.copy(alpha = .08f), RoundedCornerShape(6.dp)), Alignment.Center) {
                    LineIcon(readoutIcon(r), size = 13.dp, color = if (here) t.bg else t.fg)
                }
                HudText(r.name, Modifier.weight(1f), size = 11.sp, spacing = 0.14.em)
                value?.let { HudText(it, size = 9.sp, color = t.dim, spacing = 0.02.em) }
            }
            HudText(readoutInfo(r).second, size = 9.sp, color = t.dim, spacing = 0.04.em, maxLines = 2)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (locked) { LineIcon(Icons.LOCK, size = 9.dp, color = t.mute); HudText(" NEEDS ACCESS", size = 7.sp, color = t.mute, spacing = 0.18.em) }
                Spacer(Modifier.weight(1f))
                if (at >= 0) HudText("SLOT 0${at + 1}", size = 7.sp, color = if (here) accent else t.fg, spacing = 0.2.em)
            }
        }
    }
}
