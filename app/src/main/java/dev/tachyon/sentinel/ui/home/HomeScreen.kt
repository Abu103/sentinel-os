package dev.tachyon.sentinel.ui.home

import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.BoxWithConstraints
import dev.tachyon.sentinel.data.Action
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import dev.tachyon.sentinel.system.monthEvents
import dev.tachyon.sentinel.system.addEvent
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.collectAsState
import dev.tachyon.sentinel.data.spanText
import dev.tachyon.sentinel.data.dataText
import dev.tachyon.sentinel.data.countText
import dev.tachyon.sentinel.data.sunState
import dev.tachyon.sentinel.data.Sun
import dev.tachyon.sentinel.system.dayStart
import dev.tachyon.sentinel.system.monthStart
import dev.tachyon.sentinel.system.mobileData
import dev.tachyon.sentinel.system.BatteryState
import dev.tachyon.sentinel.system.Battery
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
    // the last minute of speeds, for the NET details
    val speeds = remember { mutableStateListOf<Float>() }
    // kept as a State and read only where it shows, so the speed changing every 2 s redraws the readouts, not all of home
    val netState = produceState<Pair<String, String>?>(null, Readout.NET in s.slots) {
        if (Readout.NET !in s.slots) return@produceState
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var bytes = trafficBytes(); var at = SystemClock.elapsedRealtime()
            while (true) {
                val type = withContext(Dispatchers.IO) { network(ctx) }
                delay(2000)
                val nowBytes = trafficBytes(); val now = SystemClock.elapsedRealtime()
                val r = rate(bytes, nowBytes, now - at)
                value = type to if (type == "OFF") "--" else speedText(r)
                speeds.add(r.toFloat()); if (speeds.size > 30) speeds.removeAt(0)
                bytes = nowBytes; at = now
            }
        }
    }
    // battery: one app-wide listener keeps the level, charging, time left and the charge alert
    LaunchedEffect(Unit) { Battery.start(ctx) }
    // home only follows the level, charging and time left; temperature and voltage change every few seconds and only the details read them
    val power by remember { Battery.state.map { b -> b?.let { Power(it.level, it.charging, it.minutes) } }.distinctUntilChanged() }.collectAsState(null)
    // SUN, COUNT and DATA
    val today = remember(minute) { LocalDate.now() }
    val sun = ui.atmos?.weather?.takeIf { it.sunrise > 0 }?.let { remember(minute, it) { sunState(System.currentTimeMillis(), it.sunrise, it.sunset) } }
    val dataBytes by produceState<Long?>(null, Readout.DATA in s.slots, minute) { if (Readout.DATA in s.slots) value = withContext(Dispatchers.IO) { mobileData(ctx, monthStart()) } }
    var detail by remember { mutableStateOf<Readout?>(null) }
    // tap the clock for this month, hold it to switch faces
    var peek by remember { mutableStateOf(false) }
    var faces by remember { mutableStateOf(false) }
    // POWER LINK: only on the change from battery to charger, not when home opens already plugged in
    var link by remember { mutableStateOf(false) }
    var wasCharging by remember { mutableStateOf<Boolean?>(null) }
    val motion = dev.tachyon.sentinel.ui.theme.LocalMotion.current
    LaunchedEffect(power?.charging) {
        val now = power?.charging ?: return@LaunchedEffect
        if (wasCharging == false && now && s.plugAnim && motion) link = true
        wasCharging = now
    }
    val heading = rememberHeading(s.showSlots && Readout.HDG in s.slots)
    // the daily briefing: due once a day from 05:00, gone for the day once tapped
    val briefs = remember { ctx.getSharedPreferences("briefing", Context.MODE_PRIVATE) }
    var briefed by remember { mutableStateOf(briefs.getString("day", null)) }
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
    Box(Modifier.fillMaxSize().twoFingers(s.twoDown, s.pinch, ::act).pointerInput(s.swipeUp, s.swipeDown) {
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
        // the player follows the prototype: a tab beside the clock, or a bar above the dock
        val track = ui.track?.takeIf { s.media != MediaMode.OFF && it.visible(vm.dismissed) }
        val expand = { if (s.mediaExpand) vm.expandPlayer() }
        val dismiss = { track?.let(vm::dismissPlayer); Unit }
        LaunchedEffect(track?.id, track?.playing) { if (track?.playing == true && s.media == MediaMode.TAB && s.mediaAuto) vm.mediaTab = true }
        // one column on a phone held upright; side by side, clock left and the rest right, when the screen is wide
        val top: @Composable ColumnScope.() -> Unit = {
            Header(s, { clock.value.ss })
            Hatch(Modifier.padding(top = Gap.L).width(90.dp), color = if (s.showHeader && s.hatch) t.fg else t.bg.copy(alpha = 0f), height = 6.dp)
            if (track != null && s.media == MediaMode.TAB && vm.mediaTab)
                MediaFace(track, vm::media, expand, dismiss, Modifier.align(Alignment.CenterHorizontally).padding(top = Gap.Xl), s)
            else CompositionLocalProvider(LocalBlips provides remember(ui.signals) { ui.signals.map { it.pkg }.distinct() }) {
                LiveClock(clock, s, { peek = true }, { faces = true }, Modifier.align(Alignment.CenterHorizontally).padding(top = Gap.Xl))
            }
            if (track != null && s.media == MediaMode.TAB) ClockTabs(vm.mediaTab, { vm.mediaTab = it }, Modifier.align(Alignment.CenterHorizontally))
        }
        val bottom: @Composable ColumnScope.() -> Unit = {
            // the weather line sits right on top of the readouts, as one group close under the clock (its button adds its own touch room)
            val wxLine = ui.atmos?.takeIf { s.weather == WxMode.LINE }
            wxLine?.let { WeatherLine(it, vm::openWeather, Modifier.align(Alignment.CenterHorizontally).padding(top = Gap.S)) }
            next?.let { NextLine(it, Modifier.align(Alignment.CenterHorizontally).padding(top = Gap.S)) }
            val net = netState.value
            if (s.showSlots) Readouts(s.slots, values + (Readout.NOTIF to notif) + listOfNotNull(net?.let { Readout.NET to it.second }, ui.atmos?.let { Readout.WX to "${it.weather.temp}°" },
                power?.let { Readout.PWR to "${it.level}%" }, power?.let { Readout.FUEL to "${it.level}%" }, sun?.let { Readout.SUN to "${it.label} ${clockOf(it.at)}" },
                Readout.COUNT to countText(s.countDate, today), dataBytes?.let { Readout.DATA to dataText(it) }),
                ui.signals.isNotEmpty(), Modifier.padding(top = if (wxLine != null || next != null) Gap.M else 48.dp),
                labels = listOfNotNull(net?.let { Readout.NET to "NET · ${it.first}" }, Readout.COUNT to s.countName.uppercase().ifBlank { "T-MINUS" }).toMap(),
                power = power, heading = heading, sun = sun?.day, dataUsed = dataBytes?.takeIf { s.dataLimit > 0 }?.let { it / (s.dataLimit * 1e9f) }, onOpen = { detail = it },
                    icons = s.readoutIcons, sky = ui.atmos?.weather?.cond)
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
            // a pill behind it, so the handle reads over any wallpaper
            HudButton({ vm.open(View.INDEX) }, Modifier.align(Alignment.CenterHorizontally).height(36.dp).testTag("unitsHandle"), label = "Open the INDEX") {
                Row(Modifier.background(t.bg.copy(alpha = .78f), CircleShape).border(1.dp, t.fg.copy(alpha = .18f), CircleShape).padding(horizontal = Gap.M, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                    LineIcon(Icons.UP, size = 10.dp, color = t.soft)
                    HudText("${ui.apps.size} UNITS", size = 9.sp, color = t.soft, spacing = 0.35.em)
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().padding(start = Gap.Page, end = Gap.Page, top = Gap.M, bottom = Gap.L)) {
            if (maxWidth > maxHeight) Row(Modifier.fillMaxSize().testTag("homeWide"), Arrangement.spacedBy(Gap.Xl)) {
                Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.Center) { top() }
                Column(Modifier.weight(1f).fillMaxHeight()) { bottom() }
            } else Column(Modifier.fillMaxSize()) { top(); bottom() }
        }
        if (link) power?.let { PowerLink(it.level) { link = false } }
        if (peek) {
            var month by remember { mutableStateOf(java.time.YearMonth.from(today)) }
            val plans by produceState<List<dev.tachyon.sentinel.data.CalEvent>?>(emptyList(), month) { value = withContext(Dispatchers.IO) { monthEvents(ctx, month) } }
            MonthPeek(today, month, plans, { month = month.plusMonths(it.toLong()) }, { addEvent(ctx, it) }, { peek = false; vm.openQuick(QuickTab.CHRONO) }) { peek = false }
        }
        if (faces) FaceSwitcher(clock, s, { f -> vm.update { it.copy(face = f) }; faces = false }) { faces = false }
        detail?.let { r ->
            val battery by Battery.state.collectAsState(); val net = netState.value
            val rows by produceState(emptyList<Pair<String, String>>(), r, battery, net, minute) { value = withContext(Dispatchers.IO) { detailRows(r, ctx, s, battery, ui, next, today, sun, net) } }
            ReadoutDetails(r, if (r == Readout.COUNT) s.countName.uppercase().ifBlank { "T-MINUS" } else r.name, rows, speeds.toList().takeIf { r == Readout.NET }) { detail = null }
        }
    }
}

/** The detail rows for a readout: what the one-line value leaves out. */
private fun detailRows(r: Readout, ctx: Context, s: dev.tachyon.sentinel.data.Settings, battery: BatteryState?, ui: UiState, next: NextEvent?, today: LocalDate, sun: Sun?, net: Pair<String, String>?): List<Pair<String, String>> = when (r) {
    Readout.PWR, Readout.FUEL -> battery?.let { b -> listOfNotNull(
        "LEVEL" to "${b.level}%", "STATE" to if (b.charging) "CHARGING" else "ON BATTERY",
        b.minutes?.let { (if (b.charging) "FULL IN" else "TIME LEFT") to "~${spanText(it)}" }, b.tempC?.let { "TEMPERATURE" to "${"%.1f".format(it)}°C" },
        b.volts?.let { "VOLTAGE" to "${"%.2f".format(it)} V" }, "HEALTH" to b.health,
    ) }.orEmpty()
    Readout.NET -> listOfNotNull(net?.let { "CONNECTION" to it.first }, net?.let { "SPEED NOW" to it.second })
    Readout.STOR -> runCatching { android.os.StatFs(android.os.Environment.getDataDirectory().path).run { listOf("USED" to dataText(totalBytes - availableBytes), "FREE" to dataText(availableBytes), "TOTAL" to dataText(totalBytes)) } }.getOrDefault(emptyList())
    Readout.DATA -> if (!ui.access.usage) listOf("NEEDS" to "USAGE ACCESS (18)") else listOfNotNull(
        mobileData(ctx, dayStart())?.let { "TODAY" to dataText(it) }, mobileData(ctx, monthStart())?.let { "THIS MONTH" to dataText(it) }, s.dataLimit.takeIf { it > 0 }?.let { "LIMIT" to "$it GB" })
    Readout.SUN -> ui.atmos?.weather?.takeIf { it.sunrise > 0 }?.let { w -> listOf("SUNRISE" to clockOf(w.sunrise), "SUNSET" to clockOf(w.sunset), "DAYLIGHT" to spanText((w.sunset - w.sunrise) / 60_000), "NEXT" to (sun?.let { "${it.label} ${clockOf(it.at)}" } ?: "--")) }.orEmpty()
    Readout.COUNT -> listOf("NAME" to s.countName.uppercase(), "DATE" to s.countDate.ifBlank { "SET IN READOUTS (07)" }, "LEFT" to countText(s.countDate, today))
    Readout.NEXT -> next?.let { listOf("EVENT" to it.title.uppercase().ifBlank { "--" }, "AT" to clockOf(it.begin)) } ?: listOf("NEXT" to "NOTHING THIS WEEK")
    Readout.WX -> ui.atmos?.let { a -> listOf("PLACE" to a.place, "NOW" to "${a.weather.temp}° ${a.weather.cond}", "HIGH · LOW" to "${a.weather.hi}° · ${a.weather.lo}°", "RAIN" to "${a.weather.rain}%", "WIND" to "${a.weather.wind}") }.orEmpty()
    Readout.NOTIF -> listOf("SIGNALS" to ui.signals.sumOf { it.count }.toString(), "APPS" to ui.signals.map { it.pkg }.distinct().size.toString())
    Readout.ALARM, Readout.STEPS, Readout.HDG -> listOf(r.name to readout(r, ctx))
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
private fun LiveClock(clock: State<ClockState>, s: dev.tachyon.sentinel.data.Settings, onClick: () -> Unit, onHold: () -> Unit, modifier: Modifier) =
    ClockFace(clock.value, s, onClick, modifier, onHold)

/** Pinches and two-finger swipes down; once one is seen, the rest of that touch is used up so no one-finger swipe follows. */
private fun Modifier.twoFingers(down: Action, pinch: Action, act: (Gesture) -> Unit) =
    if (down == Action.NONE && pinch == Action.NONE) this else pointerInput(down, pinch) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            var start: Pair<Float, Float>? = null; var done = false
            do {
                val e = awaitPointerEvent(PointerEventPass.Initial)
                val on = e.changes.filter { it.pressed }
                if (!done && on.size >= 2) {
                    val gap = (on[0].position - on[1].position).getDistance(); val mid = (on[0].position.y + on[1].position.y) / 2
                    val (g0, y0) = start ?: (gap to mid).also { start = it }
                    multiFor(g0 / density, gap / density, (mid - y0) / density)?.let { done = true; act(it) }
                }
                if (done) e.changes.forEach { it.consume() }
            } while (e.changes.any { it.pressed })
        }
    }
