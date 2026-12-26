package dev.tachyon.sentinel.ui.home

import androidx.compose.animation.core.tween
import dev.tachyon.sentinel.ui.theme.Ease
import dev.tachyon.sentinel.ui.index.IndexPull
import dev.tachyon.sentinel.ui.theme.Feel
import dev.tachyon.sentinel.data.faceOf
import dev.tachyon.sentinel.data.StyleFace
import dev.tachyon.sentinel.data.usesCard
import dev.tachyon.sentinel.data.HomeCard
import androidx.compose.foundation.layout.size
import dev.tachyon.sentinel.data.HomeSearch
import dev.tachyon.sentinel.data.HeaderStyle
import dev.tachyon.sentinel.data.HomeStyle
import dev.tachyon.sentinel.data.HourChart
import dev.tachyon.sentinel.data.perHour
import dev.tachyon.sentinel.data.slotsOf
import dev.tachyon.sentinel.system.unlocks
import dev.tachyon.sentinel.system.screenTime
import dev.tachyon.sentinel.data.swapDock
import dev.tachyon.sentinel.data.TapTo
import android.provider.AlarmClock
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import dev.tachyon.sentinel.ui.softBorder
import dev.tachyon.sentinel.ui.onColor
import dev.tachyon.sentinel.ui.softFill
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.LitIcon
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.soft
import dev.tachyon.sentinel.ui.launch.spot
import dev.tachyon.sentinel.data.unitCount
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
import dev.tachyon.sentinel.system.agendaEvents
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
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.readableAccent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.Color
import java.time.LocalDate
import java.time.LocalTime
import dev.tachyon.sentinel.data.nextEventText
import dev.tachyon.sentinel.system.clockOf
import dev.tachyon.sentinel.system.nextEventInfo
import dev.tachyon.sentinel.system.todayPlans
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
import dev.tachyon.sentinel.ui.theme.isTwoPane
import dev.tachyon.sentinel.ui.theme.sidePageFraction
import dev.tachyon.sentinel.ui.theme.sidePageInColumn
import dev.tachyon.sentinel.ui.theme.windowWidthDp

@Composable
fun HomeScreen(ui: UiState, clock: State<ClockState>, vm: HudViewModel) {
    val s = ui.settings; val t = LocalTokens.current; val ctx = LocalContext.current
    val minute by remember { derivedStateOf { clock.value.mm } }
    // SENTINEL's three readouts, and the home style's own when one is picked
    val shown = remember(s.slots, s.homeStyle, s.homeSlots) {
        (s.slots + s.slotsOf(s.homeStyle).filterNotNull()).distinct()
    }
    val values by produceState(emptyMap<dev.tachyon.sentinel.data.Readout, String>(), shown, minute) {
        value = withContext(Dispatchers.IO) { shown.associateWith { readout(it, ctx) } }
    }
    // NET: the type in the label, the live speed as the value, every two seconds while home is on screen
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // the last minute of speeds, for the NET details
    val speeds = remember { mutableStateListOf<Float>() }
    // kept as a State and read only where it shows, so the speed changing every 2 s redraws the readouts, not all of home
    val netState = produceState<Pair<String, String>?>(null, Readout.NET in shown) {
        if (Readout.NET !in shown) return@produceState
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
    val dataBytes by produceState<Long?>(null, Readout.DATA in shown, minute) { if (Readout.DATA in shown) value = withContext(Dispatchers.IO) { mobileData(ctx, monthStart()) } }
    var detail by remember { mutableStateOf<Readout?>(null) }
    var homeSheet by remember { mutableStateOf<HomeSheet?>(null) }
    // tap the clock for this month, hold it to switch faces
    var peek by remember { mutableStateOf(false) }
    var faces by remember { mutableStateOf(false) }
    var noteEditing by remember { mutableStateOf(false) }
    // POWER LINK: only on the change from battery to charger, not when home opens already plugged in
    var link by remember { mutableStateOf(false) }
    var wasCharging by remember { mutableStateOf<Boolean?>(null) }
    val motion = dev.tachyon.sentinel.ui.theme.LocalMotion.current
    LaunchedEffect(power?.charging) {
        val now = power?.charging ?: return@LaunchedEffect
        if (wasCharging == false && now && s.plugAnim && motion) link = true
        wasCharging = now
    }
    val heading = rememberHeading(Readout.HDG in (if (s.homeStyle == HomeStyle.SENTINEL) s.slots.takeIf { s.showSlots }.orEmpty() else shown))
    // the daily briefing: due once a day from 05:00, gone for the day once tapped
    val briefs = remember { ctx.getSharedPreferences("briefing", Context.MODE_PRIVATE) }
    var briefed by remember { mutableStateOf(briefs.getString("day", null)) }
    var briefOpen by remember { mutableStateOf(false) }
    val due = s.briefing && briefingDue(briefed, today, remember(minute) { LocalTime.now().hour })
    val plans by produceState<List<dev.tachyon.sentinel.data.DayPlan>?>(emptyList(), due, s.dayLine) { if (due || s.dayLine) value = withContext(Dispatchers.IO) { todayPlans(ctx) } }
    // the APPEARANCE styles show the next event, today's plans (CLASSIC, BRIEF) and screen time by the hour (SIGNAL) on their own
    val styled = s.homeStyle != HomeStyle.SENTINEL
    val next by produceState<NextEvent?>(null, s.nextLine, styled, minute) { if (s.nextLine || styled) value = withContext(Dispatchers.IO) { nextEventInfo(ctx) } }
    val dayPlans by produceState<List<dev.tachyon.sentinel.data.DayPlan>?>(null, s.homeStyle, s.homeCards, s.homeFaces, s.dayLine, minute) {
        if (s.dayLine || s.homeStyle == HomeStyle.CLASSIC || s.homeStyle == HomeStyle.BRIEF || s.homeStyle == HomeStyle.DECK || s.usesCard(HomeCard.DAY) || s.usesCard(HomeCard.TIME) || s.faceOf(s.homeStyle) == StyleFace.TIMELINE) value = withContext(Dispatchers.IO) { todayPlans(ctx) }
    }
    val charts = s.usesCard(HomeCard.CHART)
    val hours by produceState<List<Long>?>(null, charts, minute) { if (charts) value = withContext(Dispatchers.IO) { screenTime(ctx) } }
    // SIGNAL's hourly card: what each chart shows today, hour by hour; a chart missing its access is left out
    val unlocked by produceState<List<Int>?>(null, charts, minute) { if (charts) value = withContext(Dispatchers.IO) { unlocks(ctx) } }
    val stepLog by dev.tachyon.sentinel.system.Steps.log.collectAsState()
    val hourly = if (!charts) emptyMap() else listOfNotNull(
        hours?.let { HourChart.SCREEN to it.map { ms -> (ms / 60_000).toInt() } },
        stepLog?.takeIf { it.day == today.toString() }?.let { HourChart.STEPS to it.hours },
        HourChart.POWER to remember(minute, power?.level) { Battery.powerHours() },
        ui.access.notifications.takeIf { it }?.let { HourChart.SIGNALS to perHour(ui.signals.map { it.time }, remember(today) { dayStart() }) },
        unlocked?.let { HourChart.UNLOCKS to it },
        ui.atmos?.weather?.hourTemps?.takeIf { it.size == 24 }?.let { HourChart.TEMP to it },
    ).toMap()
    val dock = remember(ui.apps, s) { dockApps(ui.apps, s) }
    val alerts = remember(ui.apps, ui.signals, s.badges) { if (s.badges) dev.tachyon.sentinel.data.alerted(ui.apps, ui.signals) else emptyMap() }
    val notif = if (ui.access.notifications) ui.signals.sumOf { it.count }.toString().padStart(2, '0') else "--"
    /** Every readout's value now: those worked out in the background, and the live ones home already follows. */
    fun readings() = values + (Readout.NOTIF to notif) + listOfNotNull(netState.value?.let { Readout.NET to it.second }, ui.atmos?.let { Readout.WX to "${it.weather.temp}°" }, ui.atmos?.let { Readout.RAIN to "${it.weather.rain}%" },
        ui.atmos?.weather?.uv?.let { Readout.UV to "$it" }, ui.atmos?.air?.let { Readout.AIR to "${it.aqi}" },
        power?.let { Readout.PWR to "${it.level}%" }, sun?.let { Readout.SUN to "${it.label} ${clockOf(it.at)}" },
        Readout.COUNT to countText(s.countDate, today), dataBytes?.let { Readout.DATA to dataText(it) })
    val buzz = rememberFeedback()
    // SIDE PAGES: a swipe right pulls one in from the left edge, a swipe left one from the right; GESTURES picks which page each shows. 0 is home, 1 the page
    val leftSlide = remember { SideSlide() }
    val rightSlide = remember { SideSlide() }
    // the WX readout borrows the left side for the weather page when no swipe has it; a page switch overrides either side
    var leftPage by remember { mutableStateOf<Action?>(null) }
    var rightPage by remember { mutableStateOf<Action?>(null) }
    val swipeScope = androidx.compose.runtime.rememberCoroutineScope()
    fun settle(side: SideSlide, open: Boolean) {
        side.job?.cancel()
        if (open) side.shown = true
        val from = side.value; val to = if (open) 1f else 0f
        side.job = swipeScope.launch {
            if (from != to) androidx.compose.animation.core.animate(from, to,
                animationSpec = androidx.compose.animation.core.tween(if (motion) 280 else 0, easing = androidx.compose.animation.core.CubicBezierEasing(.2f, .8f, .2f, 1f))) { v, _ -> side.value = v }
            side.value = to
            if (!open) {
                side.shown = false
                if (side === leftSlide) leftPage = null else rightPage = null
            }
        }
    }
    // the left/right page switch inside a side page swaps what the open side shows
    val switchPage: (Action) -> Unit = { target -> if (leftSlide.shown) leftPage = target else rightPage = target }
    androidx.activity.compose.BackHandler(leftSlide.shown) { settle(leftSlide, false) }
    androidx.activity.compose.BackHandler(rightSlide.shown) { settle(rightSlide, false) }
    // TAP TARGETS: the clock, its date and the weather tile open Sentinel's own page, the phone's app, or nothing
    fun openApp(intent: Intent) { runCatching { ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { vm.toast("NO APP FOR THAT") } }
    fun tapClock() { when (s.clockTap) { TapTo.SENTINEL, TapTo.PREVIEW -> peek = true; TapTo.APP -> openApp(Intent(AlarmClock.ACTION_SHOW_ALARMS)); TapTo.NONE -> Unit } }
    fun tapDate() { when (s.dateTap) { TapTo.SENTINEL, TapTo.PREVIEW -> peek = true; TapTo.APP -> openApp(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)); TapTo.NONE -> Unit } }
    fun weatherPage() { if (s.swipeLeft == Action.WEATHER) settle(rightSlide, true) else { if (s.swipeRight != Action.WEATHER) leftPage = Action.WEATHER; settle(leftSlide, true) } }
    fun tapWeather() { when (s.wxTap) { TapTo.SENTINEL -> weatherPage(); TapTo.PREVIEW -> detail = Readout.WX; TapTo.APP -> vm.openWeather(); TapTo.NONE -> Unit } }
    fun act(g: Gesture) { if (leftSlide.shown || rightSlide.shown) return; actionFor(g, s).let { if (it != dev.tachyon.sentinel.data.Action.NONE) { buzz(g == Gesture.HOLD); vm.act(it) } } }
    val dragged = remember { mutableStateOf(0f) }
    // swipes work from anywhere (a drag cancels the button under the finger); taps and holds only on empty space
    BoxWithConstraints(Modifier.fillMaxSize().testTag("homeStage").twoFingers(s.twoDown, s.pinch, ::act).pointerInput(s.swipeUp, s.swipeDown) {
                val speed = VelocityTracker()
                // INDEX OPENING: when swiping up opens the INDEX, the sheet comes up with the finger; let go past a third (or flick) and it
                // finishes, short of that it falls back
                var pulls = false
                detectVerticalDragGestures(
                    onDragStart = { dragged.value = 0f; speed.resetTracking(); pulls = s.swipeUp == Action.INDEX && leftSlide.value == 0f && rightSlide.value == 0f },
                    onVerticalDrag = { change, dy ->
                        dragged.value += dy; speed.addPosition(change.uptimeMillis, change.position)
                        if (pulls && dragged.value < 0f) IndexPull.follow(swipeScope, -dragged.value / size.height * 1.2f)
                    },
                    onDragEnd = {
                        val vy = speed.calculateVelocity().y / density
                        if (pulls && dragged.value < 0f) { if (IndexPull.p.value > .33f || vy < -700f) { buzz(false); vm.act(Action.INDEX) } else swipeScope.launch { IndexPull.settle(0f, tween(Feel.ms(240), easing = Ease)) } }
                        else swipeOn(dragged.value / density, vy, s)?.let(::act)
                    },
                    onDragCancel = { if (pulls) swipeScope.launch { IndexPull.settle(0f, tween(Feel.ms(240), easing = Ease)) } },
                )
            }.then(if (s.swipeRight != Action.NONE || s.swipeLeft != Action.NONE) Modifier.homeSideDrag(
                canLeft = s.swipeRight != Action.NONE, canRight = s.swipeLeft != Action.NONE, left = leftSlide, right = rightSlide,
                onRelease = { side, open -> settle(side, open) },
            ) else Modifier)) {
        val screenWidthDp = windowWidthDp(maxWidth)
        val wide = isTwoPane(screenWidthDp)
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
            // without the header, the clock and everything under it move up into its room
            when (s.headerStyle) {
                HeaderStyle.FULL -> {
                    Header(s, { clock.value.ss })
                    Hatch(Modifier.padding(top = Gap.L).width(90.dp), color = if (s.hatch) LocalAccent.current else t.bg.copy(alpha = 0f), height = 6.dp)
                }
                HeaderStyle.MINIMAL -> Header(s, { clock.value.ss }, minimal = true)
                HeaderStyle.OFF -> Unit
            }
            if (track != null && s.media == MediaMode.TAB && vm.mediaTab)
                MediaFace(track, vm::media, expand, dismiss, Modifier.align(Alignment.CenterHorizontally).padding(top = Gap.Xl), s)
            else CompositionLocalProvider(LocalBlips provides remember(ui.signals) { ui.signals.map { it.pkg }.distinct() }) {
                LiveClock(clock, s, ::tapClock, { if (s.layoutLock) vm.toast("LAYOUT LOCKED") else faces = true }, ::tapDate, Modifier.align(Alignment.CenterHorizontally).padding(top = Gap.Xl).spot("clock"))
            }
            if (track != null && s.media == MediaMode.TAB) ClockTabs(vm.mediaTab, { vm.mediaTab = it }, Modifier.align(Alignment.CenterHorizontally))
            if (s.showNote) NoteLine(ui.note, { noteEditing = true }, Modifier.align(Alignment.CenterHorizontally).padding(top = Gap.S))
        }
        val bottom: @Composable ColumnScope.() -> Unit = {
            // the weather line sits right on top of the readouts, as one group close under the clock (its button adds its own touch room)
            val wxLine = ui.atmos?.takeIf { s.weather == WxMode.LINE }
            wxLine?.let { WeatherLine(it, vm::openWeather, Modifier.align(Alignment.CenterHorizontally).padding(top = Gap.S)) }
            next?.let { NextLine(it, Modifier.align(Alignment.CenterHorizontally).padding(top = Gap.S)) }
            val net = netState.value
            // DAY LINE: today's events on one line in the readouts' place
            if (s.showSlots && s.dayLine) DayLine(dayPlans.orEmpty(), Modifier.padding(top = if (wxLine != null || next != null) Gap.M else Gap.L).spot("readouts"))
            else if (s.showSlots) Readouts(s.slots, readings(),
                ui.signals.isNotEmpty(), Modifier.padding(top = if (wxLine != null || next != null) Gap.M else if (s.soft) Gap.L else 48.dp).spot("readouts"),
                labels = listOfNotNull(net?.let { Readout.NET to "NET · ${it.first}" }, Readout.COUNT to s.countName.uppercase().ifBlank { "T-MINUS" }).toMap(),
                power = power, heading = heading, sun = sun?.day, dataUsed = dataBytes?.takeIf { s.dataLimit > 0 }?.let { it / (s.dataLimit * 1e9f) }, onOpen = { if (it == Readout.WX) tapWeather() else { detail = it } },
                    icons = s.readoutIcons, sky = ui.atmos?.weather?.cond, soft = s.soft, onHold = { homeSheet = HomeSheet.Slot(it) }, style = s.readoutStyle)
            // 1.3: the newest signal under the readouts, one tap to the panel; not when NOTIF already counts them
            if (s.soft && ui.access.notifications && !(s.showSlots && Readout.NOTIF in s.slots)) ui.signals.filter { sg -> ui.apps.none { it.pkg == sg.pkg && it.key in s.privateApps } }.maxByOrNull { it.time }?.let { SignalsGlance(it, ui.signals.sumOf { n -> n.count }) { vm.act(dev.tachyon.sentinel.data.Action.SIGNALS) } }
            if (s.weather == WxMode.PANEL) ui.atmos?.let { WeatherPanel(it, s.wxUnit, vm::openWeather) }
            Spacer(Modifier.weight(1f))
            if (s.showHint) HudText(hintText(s), Modifier.align(Alignment.CenterHorizontally), size = 10.sp, color = t.mute, spacing = 0.1.em)
            val bar = track?.takeIf { s.media == MediaMode.BAR }
            bar?.let { MediaBar(it, vm::media, expand, dismiss, s.barStyle, s) }
            Spacer(Modifier.height(if (bar != null) 24.dp else 8.dp))
            // a small handle above the dock; swiping up does the same
            // a pill behind it, so the handle reads over any wallpaper
            // a pill behind it, so the handle reads over any wallpaper; SEARCH BUTTON puts search beside it or inside it
            val pill = (if (s.soft) Modifier.background(softFill(), CircleShape).softBorder(CircleShape) else Modifier.border(1.dp, t.edgeOr(t.fg.copy(alpha = .18f)), CircleShape))
            @Composable fun Units(modifier: Modifier) = HudButton({ vm.open(View.INDEX) }, modifier.height(36.dp).testTag("unitsHandle"), label = "Open the INDEX") {
                Row(Modifier.padding(horizontal = Gap.M, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                    LineIcon(Icons.UP, size = 10.dp, color = readableAccent(t.bg))
                    HudText("${unitCount(ui.apps, s)}", size = 9.sp, color = readableAccent(t.bg), spacing = 0.35.em, raw = true)
                    HudText("UNITS", size = 9.sp, color = t.soft, spacing = 0.35.em)
                }
            }
            @Composable fun Search(modifier: Modifier) = HudButton({ vm.open(View.SEARCH) }, modifier.size(36.dp).testTag("homeSearch"), label = "Search") {
                LineIcon(Lucide.SEARCH, size = 13.dp, color = readableAccent(t.bg))
            }
            val back = Modifier.background(t.bg.copy(alpha = .78f), CircleShape).then(pill)
            when (s.homeSearch) {
                HomeSearch.OFF -> Units(Modifier.align(Alignment.CenterHorizontally).clip(CircleShape).then(back))
                // a button of its own, with an empty twin on the left so the handle stays centred
                HomeSearch.BESIDE -> Row(Modifier.align(Alignment.CenterHorizontally), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
                    Spacer(Modifier.size(36.dp)); Units(Modifier.clip(CircleShape).then(back)); Search(Modifier.clip(CircleShape).then(back))
                }
                HomeSearch.JOINED -> Row(Modifier.align(Alignment.CenterHorizontally).height(36.dp).clip(CircleShape).then(back), verticalAlignment = Alignment.CenterVertically) {
                    Units(Modifier)
                    Box(Modifier.size(1.dp, 16.dp).background(t.line(.14f)))
                    Search(Modifier.width(44.dp))
                }
            }
            if (s.showDock) {
                Spacer(Modifier.height(Gap.S))
                Dock(dock, s, alerts, { vm.repo.icon(it, s.iconPack, s.customIcons[it]) }, vm::launch, vm::openMenu,
                    onSwap = if (s.layoutLock) null else { a, b -> vm.update { it.swapDock(a, b) } }, onSwipe = vm::act)
            }
        }
        // SENTINEL's readouts open the same sheet as the other homes' when held
        fun homeKit() = HomeKit(
            s, clock, ui.apps, dock, alerts, { vm.repo.icon(it, s.iconPack, s.customIcons[it]) }, ui.signals.filter { sg -> ui.apps.none { it.pkg == sg.pkg && it.key in s.privateApps } },
            track, ui.atmos, power, ui.uses, next, dayPlans, hours, unitCount(ui.apps, s),
            launch = vm::launch, hold = vm::openMenu, index = { search -> vm.open(if (search) View.SEARCH else View.INDEX) }, openSignals = { vm.act(Action.SIGNALS) },
            media = vm::media, player = expand, tapClock = ::tapClock, tapWeather = ::tapWeather, tapReadout = { r -> if (r == Readout.WX) tapWeather() else detail = r }, act = ::act,
            readings = readings() + listOfNotNull(heading.value?.let { Readout.HDG to "%.0f°".format(it) }), hourly = hourly, update = vm::update, config = { vm.openSettings(it) },
            action = vm::act,
        )
        if (styled) StyledHome(homeKit())
        else BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().padding(start = Gap.Page, end = Gap.Page, top = Gap.M, bottom = Gap.L)) {
            if (wide || maxWidth > maxHeight) Row(Modifier.fillMaxSize().testTag("homeWide"), Arrangement.spacedBy(Gap.Xl)) {
                Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.Center) { top() }
                Column(Modifier.weight(1f).fillMaxHeight()) { bottom() }
            } else Column(Modifier.fillMaxSize()) { top(); bottom() }
        }
        // a side page swiped back the way it came slides out with the finger; a lower threshold and fling close it
        @Composable fun SidePage(page: Action, side: SideSlide, left: Boolean, modifier: Modifier) =
            Box(modifier.testTag("sidePagePanel").graphicsLayer { translationX = (if (left) side.value - 1f else 1f - side.value) * size.width }.sidePageDrag(
                left, side, onRelease = { stay -> settle(side, stay) }, onCancel = { settle(side, true) })) {
                if (page == Action.WEATHER) WeatherPage(ui.atmos, s, { settle(side, false) }, { r -> settle(side, false); detail = r }, vm::wxRefresh)
                else if (page == Action.MONTH) {
                    var month by remember { mutableStateOf(java.time.YearMonth.from(today)) }
                    val plans by produceState<List<dev.tachyon.sentinel.data.CalEvent>?>(emptyList(), month) { value = withContext(Dispatchers.IO) { monthEvents(ctx, month) } }
                    MonthPage(today, month, plans, { month = month.plusMonths(it.toLong()) }, { addEvent(ctx, it) }) { settle(side, false) }
                }
                else if (page == Action.AGENDA) {
                    val events by produceState<List<dev.tachyon.sentinel.data.CalEvent>?>(emptyList(), today) { value = withContext(Dispatchers.IO) { agendaEvents(ctx, today) } }
                    AgendaPage(events, today, { settle(side, false) }, switchPage)
                }
                else if (page == Action.SYSTEM) SystemPage(s, { settle(side, false) }, switchPage)
                else if (page == Action.CHECKUP) CheckupPage({ settle(side, false) }, switchPage)
            }
        // MEDIUM opens the page full screen (a modal over home); EXPANDED keeps home dimmed behind a blocked scrim and a side column
        val sideOpen = leftSlide.shown || rightSlide.shown
        if (sideOpen) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .35f))
            .clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Close side page") {
                if (leftSlide.shown) settle(leftSlide, false) else settle(rightSlide, false)
            }.testTag("sidePageScrim"))
        val inColumn = sidePageInColumn(screenWidthDp)
        val sideWidth = maxWidth * sidePageFraction(screenWidthDp)
        val sideBase = Modifier.fillMaxHeight().width(sideWidth).background(t.bg)
        val leftMod = if (inColumn) sideBase.align(Alignment.CenterStart) else Modifier.fillMaxSize()
        val rightMod = if (inColumn) sideBase.align(Alignment.CenterEnd) else Modifier.fillMaxSize()
        if (leftSlide.shown) SidePage(leftPage ?: s.swipeRight, leftSlide, left = true, modifier = leftMod)
        if (rightSlide.shown) SidePage(rightPage ?: s.swipeLeft, rightSlide, left = false, modifier = rightMod)
        if (due || briefOpen) BriefingSheet(today, s.unitId, plans, ui.atmos?.weather, power, ui.signals) {
            briefs.edit().putString("day", today.toString()).apply(); briefed = today.toString(); briefOpen = false
        }
        if (link) power?.let { PowerLink(it.level, it.minutes) { link = false } }
        if (!styled) homeSheet?.let { HomeSheetHost(homeKit(), it) { homeSheet = null } }
        if (peek) {
            var month by remember { mutableStateOf(java.time.YearMonth.from(today)) }
            var full by remember { mutableStateOf(false) }
            val plans by produceState<List<dev.tachyon.sentinel.data.CalEvent>?>(emptyList(), month) { value = withContext(Dispatchers.IO) { monthEvents(ctx, month) } }
            val flip: (Int) -> Unit = { month = month.plusMonths(it.toLong()) }
            if (full) MonthPage(today, month, plans, flip, { addEvent(ctx, it) }) { full = false }
            else MonthPeek(today, month, plans, flip, { addEvent(ctx, it) }, { peek = false; vm.openQuick(QuickTab.CHRONO) }, { full = true }) { peek = false }
        }
        if (faces) FaceSwitcher(clock, s, { f -> vm.update { it.copy(face = f) }; faces = false }) { faces = false }
        if (noteEditing) NoteSheet(ui.note, vm::saveHomeNote, { vm.saveHomeNote("") }, { noteEditing = false })
        detail?.let { r ->
            val battery by Battery.state.collectAsState(); val net = netState.value; val deg = heading.value
            val d by produceState(dev.tachyon.sentinel.data.Detail(r.name, values[r] ?: "--"), r, battery, net, minute, deg?.div(5)?.toInt()) {
                value = withContext(Dispatchers.IO) { detailFor(r, ctx, s, battery, ui, net, speeds.toList(), today, sun, deg) }
            }
            ReadoutDetails(if (r == Readout.COUNT) d.copy(title = s.countName.uppercase().ifBlank { "T-MINUS" }) else d,
                onCheckup = { detail = null; vm.open(View.CHECKUP) }.takeIf { r == Readout.PWR || r == Readout.TEMP || r == Readout.STOR }) { detail = null }
        }
    }
}

/** The 1.3 home's signals card: the newest one and how many wait. */
@Composable
private fun SignalsGlance(newest: dev.tachyon.sentinel.data.Signal, count: Int, onClick: () -> Unit) {
    val t = LocalTokens.current
    HudButton(onClick, Modifier.fillMaxWidth().padding(top = 6.dp).softPanel(20.dp).testTag("signalsGlance"), label = "Open signals") {
        Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
            LitIcon(Lucide.BELL)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HudText("SIGNALS", size = 9.sp, spacing = 0.16.em)
                HudText(listOf(newest.app.ifBlank { newest.pkg }.uppercase(), newest.title).filter { it.isNotBlank() }.joinToString(" · "), size = 8.sp, color = t.dim, spacing = 0.12.em, raw = true)
            }
            Box(Modifier.heightIn(min = 20.dp).clip(RoundedCornerShape(7.dp)).background(LocalAccent.current).padding(horizontal = 6.dp), Alignment.Center) {
                HudText("$count", size = 9.sp, color = onColor(LocalAccent.current), display = true, spacing = 0.em)
            }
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
private fun LiveClock(clock: State<ClockState>, s: dev.tachyon.sentinel.data.Settings, onClick: () -> Unit, onHold: () -> Unit, onDate: () -> Unit, modifier: Modifier) =
    ClockFace(clock.value, s, onClick, modifier, onHold, onDate)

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
