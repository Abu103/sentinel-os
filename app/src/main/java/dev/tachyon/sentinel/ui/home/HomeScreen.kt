package dev.tachyon.sentinel.ui.home

import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import dev.tachyon.sentinel.ui.rememberFeedback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.HudViewModel
import dev.tachyon.sentinel.QuickTab
import dev.tachyon.sentinel.View
import dev.tachyon.sentinel.UiState
import dev.tachyon.sentinel.data.dockApps
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.NextEvent
import dev.tachyon.sentinel.data.briefingDue
import dev.tachyon.sentinel.data.briefingRows
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.theme.LocalAccent
import androidx.compose.foundation.background
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import dev.tachyon.sentinel.data.nextEventText
import dev.tachyon.sentinel.system.clockOf
import dev.tachyon.sentinel.system.nextEventInfo
import android.provider.CalendarContract
import androidx.compose.ui.platform.testTag
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.setValue
import dev.tachyon.sentinel.data.rate
import dev.tachyon.sentinel.data.speedText
import dev.tachyon.sentinel.system.network
import dev.tachyon.sentinel.data.WxMode
import dev.tachyon.sentinel.system.trafficBytes
import android.os.SystemClock
import kotlinx.coroutines.delay
import dev.tachyon.sentinel.data.MediaMode
import dev.tachyon.sentinel.data.visible
import dev.tachyon.sentinel.system.readout
import dev.tachyon.sentinel.ui.Hatch
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.faces.ClockFace
import dev.tachyon.sentinel.ui.faces.LocalBlips
import androidx.compose.runtime.CompositionLocalProvider
import dev.tachyon.sentinel.ui.faces.ClockState
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap

@Composable
fun HomeScreen(ui: UiState, clock: State<ClockState>, vm: HudViewModel) {
    val s = ui.settings; val t = LocalTokens.current; val ctx = LocalContext.current
    val minute by remember { derivedStateOf { clock.value.mm } }
    val values by produceState(emptyMap<dev.tachyon.sentinel.data.Readout, String>(), s.slots, minute) {
        value = withContext(Dispatchers.IO) { s.slots.associateWith { readout(it, ctx) } }
    }
    // NET: the type in the label, the live speed as the value, every two seconds while home is on screen
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val net by produceState<Pair<String, String>?>(null, Readout.NET in s.slots) {
        if (Readout.NET !in s.slots) return@produceState
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var bytes = trafficBytes(); var at = SystemClock.elapsedRealtime()
            while (true) {
                val type = withContext(Dispatchers.IO) { network(ctx) }
                delay(2000)
                val nowBytes = trafficBytes(); val now = SystemClock.elapsedRealtime()
                value = type to if (type == "OFF") "--" else speedText(rate(bytes, nowBytes, now - at))
                bytes = nowBytes; at = now
            }
        }
    }
    // battery: the sticky broadcast gives the level at once, then every change while home is on screen
    var power by remember { mutableStateOf<Power?>(null) }
    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) * 100 / i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                if (level >= 0) power = Power(level, status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL && i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0)
            }
        }
        ctx.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.let { receiver.onReceive(ctx, it) }
        onDispose { ctx.unregisterReceiver(receiver) }
    }
    val heading = rememberHeading(s.showSlots && Readout.HDG in s.slots)
    // the daily briefing: due once a day from 05:00, gone for the day once tapped
    val briefs = remember { ctx.getSharedPreferences("briefing", Context.MODE_PRIVATE) }
    var briefed by remember { mutableStateOf(briefs.getString("day", null)) }
    val today = remember(minute) { LocalDate.now() }
    val due = s.briefing && briefingDue(briefed, today, remember(minute) { LocalTime.now().hour })
    val todayNext by produceState<NextEvent?>(null, due) {
        if (due) value = withContext(Dispatchers.IO) { nextEventInfo(ctx) }?.takeIf { Instant.ofEpochMilli(it.begin).atZone(ZoneId.systemDefault()).toLocalDate() == today }
    }
    val next by produceState<NextEvent?>(null, s.nextLine, minute) { if (s.nextLine) value = withContext(Dispatchers.IO) { nextEventInfo(ctx) } }
    val dock = remember(ui.apps, s) { dockApps(ui.apps, s) }
    val alerts = remember(ui.apps, ui.signals, s.badges) { if (s.badges) dev.tachyon.sentinel.data.alerted(ui.apps, ui.signals) else emptyMap() }
    val notif = if (ui.access.notifications) ui.signals.sumOf { it.count }.toString().padStart(2, '0') else "--"
    val buzz = rememberFeedback()
    fun act(g: Gesture) = actionFor(g, s).let { if (it != dev.tachyon.sentinel.data.Action.NONE) { buzz(g == Gesture.HOLD); vm.act(it) } }
    val dragged = remember { mutableStateOf(0f) }
    // swipes work from anywhere (a drag cancels the button under the finger); taps and holds only on empty space
    Box(Modifier.fillMaxSize().pointerInput(s.swipeUp, s.swipeDown) {
                val speed = VelocityTracker()
                detectVerticalDragGestures(
                    onDragStart = { dragged.value = 0f; speed.resetTracking() },
                    onVerticalDrag = { change, dy -> dragged.value += dy; speed.addPosition(change.uptimeMillis, change.position) },
                    onDragEnd = { swipeOn(dragged.value / density, speed.calculateVelocity().y / density, s)?.let(::act) },
                )
            }) {
        Box(Modifier.fillMaxSize().pointerInput(s.doubleTap, s.hold) {
            detectTapGestures(
                onDoubleTap = { act(Gesture.DOUBLE_TAP) },
                onLongPress = { act(Gesture.HOLD) },
            )
        })
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(start = Gap.Page, end = Gap.Page, top = Gap.M, bottom = Gap.L)) {
            Header(s, { clock.value.ss })
            Hatch(Modifier.padding(top = Gap.L).width(90.dp), color = if (s.showHeader && s.hatch) t.fg else t.bg.copy(alpha = 0f), height = 6.dp)
            // the player follows the prototype: a tab beside the clock, or a bar above the dock
            val track = ui.track?.takeIf { s.media != MediaMode.OFF && it.visible(vm.dismissed) }
            val expand = { if (s.mediaExpand) vm.expandPlayer() }
            val dismiss = { track?.let(vm::dismissPlayer); Unit }
            LaunchedEffect(track?.id, track?.playing) { if (track?.playing == true && s.media == MediaMode.TAB && s.mediaAuto) vm.mediaTab = true }
            if (track != null && s.media == MediaMode.TAB && vm.mediaTab)
                MediaFace(track, vm::media, expand, dismiss, Modifier.align(Alignment.CenterHorizontally).padding(top = Gap.Xl), s)
            else CompositionLocalProvider(LocalBlips provides remember(ui.signals) { ui.signals.map { it.pkg }.distinct() }) {
                LiveClock(clock, s, { vm.openQuick(QuickTab.CHRONO) }, Modifier.align(Alignment.CenterHorizontally).padding(top = Gap.Xl))
            }
            if (track != null && s.media == MediaMode.TAB) ClockTabs(vm.mediaTab, { vm.mediaTab = it }, Modifier.align(Alignment.CenterHorizontally))
            // the weather line sits right on top of the readouts, as one group close under the clock (its button adds its own touch room)
            val wxLine = ui.atmos?.takeIf { s.weather == WxMode.LINE }
            wxLine?.let { WeatherLine(it, vm::openWeather, Modifier.align(Alignment.CenterHorizontally).padding(top = Gap.S)) }
            next?.let { NextLine(it, Modifier.align(Alignment.CenterHorizontally).padding(top = Gap.S)) }
            if (s.showSlots) Readouts(s.slots, values + (Readout.NOTIF to notif) + listOfNotNull(net?.let { Readout.NET to it.second }, ui.atmos?.let { Readout.WX to "${it.weather.temp}°" },
                power?.let { Readout.PWR to "${it.level}%" }, power?.let { Readout.FUEL to "${it.level}%" }),
                ui.signals.isNotEmpty(), Modifier.padding(top = if (wxLine != null || next != null) Gap.M else 48.dp),
                labels = net?.let { mapOf(Readout.NET to "NET · ${it.first}") } ?: emptyMap(), power = power, heading = heading)
            if (s.weather == WxMode.PANEL) ui.atmos?.let { WeatherPanel(it, s.wxUnit, vm::openWeather) }
            Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                if (due) Briefing(today, briefingRows(ui.atmos?.weather, todayNext?.let { nextEventText(it, System.currentTimeMillis(), ::clockOf) }, power?.level, ui.signals.sumOf { it.count })) {
                    briefs.edit().putString("day", today.toString()).apply(); briefed = today.toString()
                }
            }
            if (s.showHint) HudText(hintText(s), Modifier.align(Alignment.CenterHorizontally), size = 10.sp, color = t.mute, spacing = 0.1.em)
            val bar = track?.takeIf { s.media == MediaMode.BAR }
            bar?.let { MediaBar(it, vm::media, expand, dismiss, s.barStyle, s) }
            Spacer(Modifier.height(if (bar != null) 24.dp else 8.dp))
            Dock(dock, s, alerts, { vm.repo.icon(it, s.iconPack, s.customIcons[it]) }, vm::launch, vm::openMenu)
            // a small handle under the dock; swiping up does the same
            HudButton({ vm.open(View.INDEX) }, Modifier.align(Alignment.CenterHorizontally).height(36.dp)) {
                Row(Modifier.padding(horizontal = Gap.L), horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                    LineIcon(Icons.UP, size = 10.dp, color = t.mute)
                    HudText("${ui.apps.size} UNITS", size = 9.sp, color = t.mute, spacing = 0.35.em)
                }
            }
        }
    }
}

/** The daily briefing card; a tap puts it away until tomorrow. */
@Composable
private fun Briefing(day: LocalDate, rows: List<Pair<String, String>>, onDismiss: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    HudButton(onDismiss, Modifier.fillMaxWidth().testTag("briefing"), label = "Dismiss the briefing") {
        Column(Modifier.fillMaxWidth().background(t.panel.copy(alpha = .94f)).brackets(t.fg).padding(Gap.L), verticalArrangement = Arrangement.spacedBy(Gap.M)) {
            HudText("BRIEFING · ${day.dayOfWeek.name.take(3)} ${day.dayOfMonth.toString().padStart(2, '0')}.${day.monthValue.toString().padStart(2, '0')}", color = accent, spacing = 0.3.em)
            rows.forEach { (label, value) ->
                Row(horizontalArrangement = Arrangement.spacedBy(Gap.M)) {
                    Caption(label, Modifier.width(64.dp))
                    HudText(value, Modifier.weight(1f), size = 11.sp, spacing = 0.06.em, maxLines = 2)
                }
            }
            Caption("TAP TO PUT AWAY UNTIL TOMORROW", color = t.mute)
        }
    }
}

/** The next calendar event under the clock; a tap opens the calendar at its time. */
@Composable
private fun NextLine(e: NextEvent, modifier: Modifier) {
    val ctx = LocalContext.current; val t = LocalTokens.current
    val open = { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, CalendarContract.CONTENT_URI.buildUpon().appendPath("time").appendPath("${e.begin}").build()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }; Unit }
    HudButton(open, modifier.testTag("nextLine"), label = "Open the calendar") {
        HudText("NEXT · " + nextEventText(e, System.currentTimeMillis(), ::clockOf), size = 10.sp, color = t.dim, spacing = 0.2.em)
    }
}

/** Reads the clock state itself, so only the face redraws when the time changes. */
@Composable
private fun LiveClock(clock: State<ClockState>, s: dev.tachyon.sentinel.data.Settings, onClick: () -> Unit, modifier: Modifier) =
    ClockFace(clock.value, s, onClick, modifier)
