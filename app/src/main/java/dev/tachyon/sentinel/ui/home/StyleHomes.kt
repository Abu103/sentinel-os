package dev.tachyon.sentinel.ui.home
import androidx.compose.foundation.clickable
import dev.tachyon.sentinel.ui.theme.fill2
import dev.tachyon.sentinel.data.faceOf
import dev.tachyon.sentinel.data.StyleFace
import dev.tachyon.sentinel.data.cardsOf
import dev.tachyon.sentinel.data.HomeCard
import dev.tachyon.sentinel.ui.softBorder

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.DashMode
import dev.tachyon.sentinel.data.HomeStyle
import dev.tachyon.sentinel.data.MediaAction
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.WxUnit
import dev.tachyon.sentinel.data.dayText
import dev.tachyon.sentinel.data.dockOn
import dev.tachyon.sentinel.data.hourText
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.data.letterOf
import dev.tachyon.sentinel.data.modeApps
import dev.tachyon.sentinel.data.mostUsed
import dev.tachyon.sentinel.data.spanText
import dev.tachyon.sentinel.data.type
import dev.tachyon.sentinel.system.clockOf
import dev.tachyon.sentinel.ui.Hatch
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.LitIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.faces.ClockFace
import dev.tachyon.sentinel.ui.onColor
import dev.tachyon.sentinel.ui.readoutIcon
import dev.tachyon.sentinel.ui.softFill
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.ui.theme.LocalPt
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle as DayStyle
import java.util.Locale
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The home in the style picked in APPEARANCE (07). [HomeScreen] keeps the gestures, the side pages and the sheets around it;
 * SENTINEL lands here only in the APPEARANCE previews, since the real one is [HomeScreen]'s own. Holding a readout, SIGNAL's
 * hourly card or CLASSIC's edit bar opens a sheet over it all ([HomeSheetHost]).
 */
@Composable
fun StyledHome(kit: HomeKit, modifier: Modifier = Modifier) = Box(modifier.fillMaxSize()) {
    val t = LocalTokens.current; val deck = kit.s.homeStyle == HomeStyle.DECK
    var sheet by remember { mutableStateOf<HomeSheet?>(null) }
    // DECK sits on a lighter ground, with its own dark bar along the bottom edge
    if (deck) {
        Box(Modifier.fillMaxSize().background(deckGround()))
        val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(nav + 64.dp).background(t.bg))
    }
    CompositionLocalProvider(LocalSheet provides { sheet = it }) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = if (deck) 0.dp else 10.dp).testTag("home_${kit.s.homeStyle.name}")) {
            when (kit.s.homeStyle) {
                HomeStyle.SENTINEL -> SentinelPreview(kit)
                HomeStyle.CLASSIC -> ClassicHome(kit)
                HomeStyle.SIGNAL -> SignalHome(kit)
                HomeStyle.DASH -> DashHome(kit)
                HomeStyle.DECK -> DeckHome(kit)
                HomeStyle.POSTER -> PosterHome(kit)
                HomeStyle.BRIEF -> BriefHome(kit)
                HomeStyle.BANDS -> BandsHome(kit)
            }
        }
    }
    sheet?.let { HomeSheetHost(kit, it) { sheet = null } }
}

/** DECK's ground: a step lighter than the background, the dark cards a step below it. */
@Composable
fun deckGround() = LocalTokens.current.let { t -> t.fg.copy(alpha = .07f).compositeOver(t.bg) }

/** Slot [i]'s readout as a soft tile; a hold opens the readout sheet. POSTER's seconds tick in place. */
@Composable
private fun SlotTile(kit: HomeKit, i: Int, modifier: Modifier, icon: Boolean = false, big: TextUnit = 15.sp, sub: String? = null) {
    val open = LocalSheet.current; val r = kit.slot(i)
    if (r == null) return Column(modifier.softPanel(16.dp).pointerInput(i) { detectTapGestures(onLongPress = { open(HomeSheet.Slot(i)) }) }.padding(11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        HudText("SEC", size = 7.sp, color = LocalTokens.current.dim, spacing = 0.16.em)
        Ticking(kit.clock, size = big, color = LocalTokens.current.fg, display = true, spacing = 0.em) { it.ss }
    }
    ValueTile(sub ?: r.name, kit.value(r), modifier.testTag("slot_$i"), if (icon) readoutIcon(r) else null, big, onClick = { kit.tapReadout(r) }, onLongClick = { open(HomeSheet.Slot(i)) })
}

/** A small pill with an icon and a word, on a faint fill. */
/** Card [i] of the home: whatever is picked there, held to change it. [fill] spots take the room left. */
@Composable
private fun ColumnScope.CardSpot(kit: HomeKit, i: Int, fill: Boolean, modifier: Modifier = Modifier) {
    val open = LocalSheet.current
    val what = kit.s.cardsOf(kit.s.homeStyle).getOrNull(i) ?: return
    val hold = { open(HomeSheet.Card(i)) }
    // MODE takes the hold on its switch only, so its apps keep their own menu
    Column(modifier.fillMaxWidth().then(if (fill) Modifier.weight(1f) else Modifier).then(if (what == HomeCard.MODE) Modifier else Modifier.holdToEdit(80, hold)).testTag("card_$i")) {
        val grow = if (fill) Modifier.weight(1f) else Modifier
        when (what) {
            HomeCard.WEATHER -> DeckWeather(kit, fill && (kit.track == null || HomeCard.PLAYER !in kit.s.cardsOf(kit.s.homeStyle)), Modifier.fillMaxWidth().then(grow), fill)
            HomeCard.PLAYER -> DeckPlayer(kit)
            HomeCard.DAY -> DayLine(kit, Modifier.fillMaxWidth().then(if (fill) Modifier.weight(1f) else Modifier.height(230.dp)))
            HomeCard.CHART -> HourCard(kit, Modifier)
            HomeCard.SIGNALS -> Column(Modifier.fillMaxWidth().then(grow).card(kit).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { SignalsStrip(kit) }
            HomeCard.TIME -> Column(Modifier.fillMaxWidth().then(grow).card(kit).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) { TimeStrip(kit) }
            HomeCard.ORB -> Box(Modifier.fillMaxWidth().then(if (fill) Modifier.weight(1f) else Modifier.height(206.dp)).softPanel(24.dp)) {
                LetterOrb(kit, Modifier.fillMaxSize())
                HudText("DRAG TO SPIN · TAP A BIG LETTER", Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp), size = 7.sp, color = LocalTokens.current.dim, spacing = 0.16.em)
            }
            HomeCard.MODE -> ModeCard(kit, fill, hold)
        }
    }
}

/** A card's panel: DECK's and BRIEF's are the background color on their lighter ground, edged; elsewhere a soft panel. */
@Composable
private fun Modifier.card(kit: HomeKit, radius: Dp = 24.dp): Modifier =
    if (kit.s.homeStyle == HomeStyle.DECK) RoundedCornerShape(radius).let { clip(it).background(LocalTokens.current.bg).softBorder(it) }
    // BRIEF's cards sit on its panel, so they only go a step darker than it instead of solid black
    else if (kit.s.homeStyle == HomeStyle.BRIEF) RoundedCornerShape(radius).let { clip(it).background(LocalTokens.current.bg.copy(alpha = .4f)).softBorder(it) } else softPanel(radius)

@Composable
internal fun Chip(text: String, icon: String? = null, modifier: Modifier = Modifier) {
    val t = LocalTokens.current
    Row(modifier.height(26.dp).clip(RoundedCornerShape(10.dp)).background(t.line(.08f)).padding(horizontal = 10.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        icon?.let { LineIcon(it, size = 12.dp, stroke = 2f) }
        HudText(text, size = 7.5.sp, spacing = 0.16.em, raw = true)
    }
}

/** A song's place as m:ss. */
private fun mss(ms: Long) = "%d:%02d".format(ms / 60_000, ms / 1000 % 60)

/** How much of today has gone, in %. */
private fun dayGone() = LocalTime.now().toSecondOfDay() * 100 / 86_400

// ---------- SENTINEL, for the previews

@Composable
private fun ColumnScope.SentinelPreview(kit: HomeKit) {
    HudLine(kit)
    Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 24.dp)) { ClockFace(kit.clock.value, kit.s, {}) }
    Row(Modifier.fillMaxWidth().padding(top = 16.dp), Arrangement.spacedBy(6.dp)) {
        repeat(3) { i -> SlotTile(kit, i, Modifier.weight(1f), icon = true) }
    }
    Spacer(Modifier.weight(1f))
    PlayerRow(kit)
    HomeFoot(kit)
}

// ---------- SIGNAL: the console

@Composable
private fun ColumnScope.SignalHome(kit: HomeKit) {
    val t = LocalTokens.current
    HudLine(kit, end = {
        Ticking(kit.clock) { "${it.hh}:${it.mm}:${it.ss}" }
        Box(Modifier.size(6.dp).background(LocalAccent.current))
        HudText("${kit.notif} NEW", size = 7.5.sp, color = t.dim, spacing = 0.22.em)
    })
    CardSpot(kit, 0, false, Modifier.padding(top = 14.dp))
    // SIGNAL's own clock face; hold it to pick another
    ClockSpot(kit, HomeStyle.SIGNAL, Modifier.padding(top = 14.dp))
    CardSpot(kit, 1, false, Modifier.padding(top = 14.dp))
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(6.dp)) {
        repeat(3) { i -> SlotTile(kit, i, Modifier.weight(1f)) }
    }
    Spacer(Modifier.weight(1f))
    HomeFoot(kit)
}

/** Today hour by hour, in whatever chart is picked: a tap shows the hour under it, a hold changes the chart. */
@Composable
private fun HourCard(kit: HomeKit, modifier: Modifier) {
    val t = LocalTokens.current; val density = LocalDensity.current
    val chart = kit.s.hourChart; val values = kit.hourly[chart]
    var hour by remember(chart) { mutableStateOf<Int?>(null) }
    val pad = 14.dp
    Column(modifier.fillMaxWidth().card(kit, 22.dp).pointerInput(chart, values) {
        detectTapGestures(onTap = { at ->
            val edge = with(density) { pad.toPx() }; val top = with(density) { 44.dp.toPx() }
            if (values != null && at.y > top) ((at.x - edge) / (size.width - edge * 2) * 24).toInt().takeIf { it in 0..23 }?.let { hour = if (hour == it) null else it }
        })
    }.padding(horizontal = pad, vertical = 13.dp).testTag("hourCard"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            LitIcon(chartIcon(chart), 26.dp)
            HudText(chart.title, Modifier.weight(1f), size = 7.5.sp, color = t.dim, spacing = 0.16.em)
            val h = hour
            HudText(when { values == null -> "--"; h != null -> "%02d:00 · %s".format(h, chart.hourText(values[h])); else -> chart.dayText(values) }, size = 8.5.sp, spacing = 0.14.em, raw = true)
        }
        if (values == null) HudText(chartMissing(chart), size = 7.5.sp, color = t.dim, spacing = 0.14.em)
        else {
            Bars(values, Modifier.fillMaxWidth().height(62.dp), hit = hour, floor = chart == dev.tachyon.sentinel.data.HourChart.TEMP)
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { listOf("00", "06", "12", "18", "23").forEach { HudText(it, size = 7.sp, color = t.dim, spacing = 0.06.em, raw = true) } }
        }
    }
}

/** A letter on the orb: where it sits on the sphere, and the app it opens when it is one of the big ones. */
private class OrbPoint(val x: Float, val y: Float, val z: Float, val ch: Char, val app: AppEntry?)

/** An orb of letters, drag to spin: the big ones are your dock apps' first letters, and a tap on one opens it. */
@Composable
private fun LetterOrb(kit: HomeKit, modifier: Modifier) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val marks = remember(kit.dock, kit.apps, kit.uses) { (kit.dock + mostUsed(kit.apps, kit.s, kit.uses, 8)).distinctBy { it.key }.take(6) }
    val points = remember(marks) {
        val n = 150; val step = n / (marks.size + 1)
        List(n) { i ->
            val y = 1 - 2 * (i + .5f) / n; val r = sqrt(1 - y * y); val a = i * 2.4f
            val app = marks.getOrNull(i / step - 1)?.takeIf { i % step == 0 }
            OrbPoint(r * cos(a), y, r * sin(a), app?.let { letterOf(it.label(kit.s)) } ?: ('A' + i * 7 % 26), app)
        }
    }
    var ry by remember { mutableFloatStateOf(0f) }; var rx by remember { mutableFloatStateOf(.3f) }
    val measurer = rememberTextMeasurer()
    val small = TextStyle(fontFamily = LocalTextFont.current, fontSize = 8.sp, fontWeight = FontWeight.SemiBold)
    val big = TextStyle(fontFamily = LocalDisplayFont.current, fontSize = 18.sp)
    // each letter measured once, not every frame
    val laid = remember(measurer, small, big) { HashMap<String, TextLayoutResult>() }
    fun text(ch: Char, isBig: Boolean) = laid.getOrPut("$ch$isBig") { measurer.measure("$ch", if (isBig) big else small) }
    // where each big letter was last drawn, for taps
    val hits = remember { ArrayList<Pair<Offset, AppEntry>>() }
    val reach = with(LocalDensity.current) { 26.dp.toPx() }
    Canvas(modifier.pointerInput(Unit) {
        detectDragGestures { c, d -> c.consume(); ry -= d.x * .01f; rx = (rx - d.y * .01f).coerceIn(-1.4f, 1.4f) }
    }.pointerInput(marks) {
        detectTapGestures { at -> hits.minByOrNull { (p, _) -> hypot(p.x - at.x, p.y - at.y) }?.takeIf { (p, _) -> hypot(p.x - at.x, p.y - at.y) < reach }?.let { kit.launch(it.second.key) } }
    }.testTag("letterOrb")) {
        val r = minOf(size.width, size.height) * .4f; val cx = size.width / 2; val cy = size.height / 2 - 8.dp.toPx()
        hits.clear()
        points.map { p ->
            val x = p.x * cos(ry) - p.z * sin(ry); val z0 = p.x * sin(ry) + p.z * cos(ry)
            Triple(p, Offset(cx + x * r, cy + (p.y * cos(rx) - z0 * sin(rx)) * r), p.y * sin(rx) + z0 * cos(rx))
        }.sortedBy { it.third }.forEach { (p, at, z) ->
            val depth = .15f + .85f * (z + 1) / 2
            val laidOut = text(p.ch, p.app != null)
            val k = if (p.app != null) .7f + .5f * depth else 1f
            scale(k, k, at) {
                drawText(laidOut, if (p.app != null) accent else t.fg, Offset(at.x - laidOut.size.width / 2f, at.y - laidOut.size.height / 2f), alpha = if (p.app != null) depth else depth * .3f)
            }
            if (p.app != null && z > -.1f) hits.add(at to p.app)
        }
    }
}


// ---------- DASH: greeting, search, the modes as one switch, one card for the mode, its four apps

@Composable
private fun ColumnScope.DashHome(kit: HomeKit) {
    val t = LocalTokens.current; val s = kit.s
    HudLine(kit)
    Column(Modifier.weight(1f).padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ClockSpot(kit, HomeStyle.DASH)
        HudButton({ kit.index(true) }, Modifier.fillMaxWidth().height(46.dp).softPanel(16.dp).testTag("dashSearch"), label = "Search units") {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                LineIcon(Lucide.SEARCH, size = 15.dp, color = t.dim, stroke = 2f)
                HudText("SEARCH UNITS", size = 10.sp, color = t.dim, spacing = 0.14.em)
            }
        }
        CardSpot(kit, 0, true)
    }
    HomeFoot(kit)
}

/**
 * DASH's own card: the mode switch, the mode's card and its four apps. Only the switch takes the hold that changes the card,
 * so the apps keep their own hold menu and REST's readouts theirs.
 */
@Composable
private fun ColumnScope.ModeCard(kit: HomeKit, fill: Boolean, onHold: () -> Unit) {
    var mode by rememberSaveable { mutableStateOf(DashMode.WORK) }
    val apps = remember(kit.apps, kit.s, kit.uses, mode) { modeApps(kit.apps, kit.s, kit.uses, mode) }
    Column(Modifier.fillMaxWidth().then(if (fill) Modifier.weight(1f) else Modifier.height(440.dp)), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.holdToEdit(80, onHold)) { ModeTiles(mode) { mode = it } }
        Column(Modifier.fillMaxWidth().weight(1f).softPanel(24.dp).padding(16.dp).testTag("dashCard_${mode.name}")) {
            when (mode) {
                DashMode.WORK -> WorkCard(kit, apps)
                DashMode.PLAY -> PlayCard(kit)
                DashMode.FOCUS -> FocusCard(kit)
                DashMode.REST -> RestCard(kit)
            }
        }
        Row(Modifier.fillMaxWidth()) {
            apps.forEach { AppCell(kit, it, 50.dp, Modifier.weight(1f)) }
            repeat(4 - apps.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** WORK, PLAY, FOCUS and REST as one soft switch; the picked one fills in. Shared with DASH's INDEX. */
@Composable
fun ModeTiles(mode: DashMode, onPick: (DashMode) -> Unit) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth().softPanel(15.dp).padding(3.dp), Arrangement.spacedBy(3.dp)) {
        DashMode.entries.forEach { m ->
            val on = m == mode
            HudButton({ onPick(m) }, Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(12.dp)).background(if (on) t.fg else t.fg.copy(alpha = 0f)).testTag("mode_${m.name}"), label = m.name) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    LineIcon(modeIcon(m), size = 13.dp, color = if (on) t.bg else t.fg, stroke = 2f)
                    HudText(modeName(m), size = 7.sp, color = if (on) t.bg else t.fg, spacing = 0.12.em, raw = true)
                }
            }
        }
    }
}

/** A mode's name in the language in use: PLAY here is leisure, not the media button, so the table's TOCAR won't do. */
@Composable
fun modeName(m: DashMode) = if (LocalPt.current) when (m) { DashMode.WORK -> "TRABALHO"; DashMode.PLAY -> "LAZER"; DashMode.FOCUS -> "FOCO"; DashMode.REST -> "DESCANSO" } else m.name

fun modeIcon(m: DashMode) = when (m) { DashMode.WORK -> Lucide.BRIEFCASE; DashMode.PLAY -> Lucide.GAMEPAD; DashMode.FOCUS -> Lucide.HOURGLASS; DashMode.REST -> Lucide.MOON }

/** WORK: what's next, big, then the mode's apps with what waits in each. */
@Composable
private fun ColumnScope.WorkCard(kit: HomeKit, apps: List<AppEntry>) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val next = kit.next
    HudText("NEXT", size = 7.5.sp, color = t.dim, spacing = 0.16.em)
    Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(12.dp), Alignment.Bottom) {
        HudText(kit.nextAt, size = 46.sp, display = true, spacing = 0.em, raw = true)
        Column(Modifier.padding(bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            HudText(next?.title?.uppercase() ?: "NOTHING NEXT", size = 9.sp, spacing = 0.14.em, raw = next != null)
            next?.let { HudText("${if (LocalPt.current) "EM" else "IN"} ${spanText(((it.begin - System.currentTimeMillis()) / 60_000).coerceAtLeast(0))}", size = 7.5.sp, color = t.dim, spacing = 0.14.em, raw = true) }
        }
    }
    Spacer(Modifier.weight(1f))
    apps.take(3).forEach { a ->
        val waiting = kit.alerts[a.key]
        val last = kit.signals.filter { it.pkg == a.pkg && it.userId == a.userId }.maxByOrNull { it.time }
        HudButton({ kit.launch(a.key) }, Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(16.dp)).background(t.bg.copy(alpha = .55f)), label = a.label(kit.s), onLongClick = { kit.hold(a.key) }) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                AppIcon(a.key, kit.s, kit.icon, 34.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    HudText(a.label(kit.s), size = 9.sp, spacing = 0.14.em, raw = true)
                    HudText(last?.text ?: a.type(kit.s).title.substringBefore(' '), size = 7.5.sp, color = t.dim, spacing = 0.04.em, raw = last != null)
                }
                waiting?.let { HudText("$it NEW", size = 7.5.sp, color = accent, spacing = 0.14.em) }
            }
        }
    }
}

/** PLAY: the player, big. */
@Composable
private fun ColumnScope.PlayCard(kit: HomeKit) {
    val t = LocalTokens.current; val track = kit.track
    HudText(if (track == null) "NOTHING PLAYING" else if (track.playing) "NOW PLAYING" else "PAUSED", size = 7.5.sp, color = t.dim, spacing = 0.16.em)
    HudButton(kit.player, Modifier.padding(top = 12.dp), label = "Open the player") {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            TrackCover(track, 96.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HudText(track?.title ?: "—", size = 16.sp, display = true, spacing = 0.em, raw = true)
                HudText(listOfNotNull(track?.artist?.uppercase()?.ifBlank { null }, track?.app?.uppercase()).joinToString(" · "), size = 7.5.sp, color = t.dim, spacing = 0.14.em, raw = true)
            }
        }
    }
    Spacer(Modifier.weight(1f))
    if (track == null) return
    val k = if (track.duration > 0) (track.position.toFloat() / track.duration).coerceIn(0f, 1f) else 0f
    Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(t.line(.14f))) { Box(Modifier.fillMaxWidth(k).fillMaxHeight().background(t.fg)) }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        HudButton({ kit.media(MediaAction.PREV) }, label = "Previous") { LineIcon(Icons.PREV, size = 20.dp, stroke = 2f) }
        PlayButton(kit, track.playing, 52.dp)
        HudButton({ kit.media(MediaAction.NEXT) }, label = "Next") { LineIcon(Icons.NEXT, size = 20.dp, stroke = 2f) }
    }
}

/** FOCUS: a 50-minute timer on a ring; SILENT RUN stays on while it runs, if it wasn't on already. */
@Composable
private fun ColumnScope.FocusCard(kit: HomeKit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val full = 3000
    var left by rememberSaveable { mutableIntStateOf(full) }
    var run by rememberSaveable { mutableStateOf(false) }
    var mine by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(run) {
        if (run && !kit.s.silent) { mine = true; kit.update { it.copy(silent = true) } }
        while (run && left > 0) { delay(1000); left-- }
        if (left == 0) run = false
        if (!run && mine) { mine = false; kit.update { it.copy(silent = false) } }
    }
    HudText("FOCUS · SILENT RUN WHILE IT RUNS", size = 7.5.sp, color = t.dim, spacing = 0.16.em)
    HudButton({ if (left == 0) { left = full } else { run = !run } }, Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp).testTag("dashTimer"), label = if (run) "Pause the timer" else "Start the timer") {
        val ring = fill2()
        Box(Modifier.fillMaxHeight().aspectRatio(1f), Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val w = 8.dp.toPx(); val box = Size(size.width - w, size.height - w); val at = Offset(w / 2, w / 2)
                drawArc(t.fg.copy(alpha = .12f), 0f, 360f, false, at, box, style = Stroke(w))
                drawArc(ring, -90f, 360f * left / full, false, at, box, style = Stroke(w, cap = StrokeCap.Round))
            }
            HudText("%02d:%02d".format(left / 60, left % 60), size = 24.sp, display = true, spacing = 0.em, raw = true)
        }
    }
    HudText(if (run) "TAP TO PAUSE" else if (left == 0) "TAP TO RESET" else "TAP TO START", Modifier.align(Alignment.CenterHorizontally), size = 7.sp, color = t.dim, spacing = 0.16.em)
}

/** REST: the evening's weather, then the alarm, the sun and the day's screen time. */
@Composable
private fun ColumnScope.RestCard(kit: HomeKit) {
    val t = LocalTokens.current; val wx = kit.atmos?.weather
    HudText("THIS EVENING", size = 7.5.sp, color = t.dim, spacing = 0.16.em)
    HudButton(kit.tapWeather, Modifier.padding(top = 8.dp), label = "The weather") {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
            HudText(kit.temp, size = 46.sp, display = true, spacing = 0.em, raw = true)
            Column(Modifier.padding(bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HudText(wx?.cond ?: "NO WEATHER", size = 8.sp, spacing = 0.14.em)
                wx?.hourTemps?.lastOrNull()?.let { HudText("$it° ${if (LocalPt.current) "À MEIA-NOITE" else "BY MIDNIGHT"}", size = 7.5.sp, color = t.dim, spacing = 0.14.em, raw = true) }
            }
        }
    }
    Spacer(Modifier.weight(1f))
    // DASH's three readouts, each changed by holding it
    val open = LocalSheet.current
    repeat(3) { i ->
        val r = kit.slot(i)
        Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(16.dp)).background(t.bg.copy(alpha = .55f)).holdToEdit { open(HomeSheet.Slot(i)) }.clickable { r?.let(kit.tapReadout) }.testTag("slot_$i")
            .padding(horizontal = 12.dp, vertical = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            LitIcon(r?.let { readoutIcon(it) } ?: Lucide.TIMER, 24.dp)
            HudText(r?.name ?: "--", Modifier.weight(1f), size = 8.5.sp, spacing = 0.14.em, raw = true)
            HudText(kit.value(r), size = 8.5.sp, spacing = 0.12.em, raw = true)
        }
    }
}

// ---------- DECK: soft cards on the lighter ground

@Composable
private fun ColumnScope.DeckHome(kit: HomeKit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val open = LocalSheet.current
    var flipped by rememberSaveable { mutableStateOf(listOf<Int>()) }
    Row(Modifier.fillMaxWidth().padding(top = 4.dp, start = 4.dp, end = 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(t.bg), Alignment.Center) { HudText(kit.s.unitId.take(1), size = 16.sp, display = true, spacing = 0.em, raw = true) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            HudText("UNIT // ${kit.s.unitId}", size = 7.5.sp, color = t.dim, spacing = 0.16.em, raw = true)
            HudText("${kit.notif} SIGNALS", size = 7.5.sp, spacing = 0.16.em)
        }
        Ticking(kit.clock) { "${it.hh}:${it.mm}:${it.ss}" }
    }
    // the clock card's two readouts; under any face but CARD they sit in a row of their own
    val cardReadouts = @Composable { m: Modifier ->
        Row(m.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            val a = kit.slot(4); val b = kit.slot(5)
            HudButton({ a?.let(kit.tapReadout) }, label = a?.name ?: "Readout", onLongClick = { open(HomeSheet.Slot(4)) }) { Chip("${kit.value(a)} ${a?.name ?: ""}".trim(), a?.let { readoutIcon(it) }) }
            HudButton({ b?.let(kit.tapReadout) }, label = b?.name ?: "Readout", onLongClick = { open(HomeSheet.Slot(5)) }) { HudText("${b?.name ?: ""} ${kit.value(b)}".trim(), size = 7.5.sp, color = t.dim, spacing = 0.16.em, raw = true) }
        }
    }
    if (kit.s.faceOf(HomeStyle.DECK) == StyleFace.CARD) Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(24.dp)).background(t.bg).softBorder(RoundedCornerShape(24.dp)).padding(horizontal = 20.dp, vertical = 16.dp)) {
        Ticking(kit.clock) { it.date ?: it.dateShort }
        HudButton(kit.tapClock, Modifier.padding(top = 4.dp), label = "The clock", onLongClick = { open(HomeSheet.Face(HomeStyle.DECK)) }) { Ticking(kit.clock, size = 58.sp, color = t.fg, display = true, spacing = 0.em) { it.time } }
        cardReadouts(Modifier.padding(top = 8.dp))
    } else {
        ClockSpot(kit, HomeStyle.DECK, Modifier.padding(top = 8.dp))
        cardReadouts(Modifier.padding(top = 8.dp, start = 6.dp, end = 6.dp))
    }
    // readout pills: a tap flips one to its name, a hold changes it
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(6.dp)) {
        repeat(4) { i ->
            val r = kit.slot(i); val on = i in flipped
            HudButton({ flipped = if (on) flipped - i else flipped + i }, Modifier.weight(1f).height(38.dp).clip(CircleShape).background(if (on) accent else t.bg).testTag("slot_$i"),
                label = r?.name ?: "Readout", onLongClick = { open(HomeSheet.Slot(i)) }) {
                HudText(if (on) r?.name ?: "" else kit.value(r), size = 9.sp, color = if (on) onColor(accent) else t.fg, spacing = 0.1.em, raw = true)
            }
        }
    }
    // its two cards: the player (slim while nothing plays) and the weather, which takes the rest
    CardSpot(kit, 0, false, Modifier.padding(top = 8.dp))
    CardSpot(kit, 1, true, Modifier.padding(top = 8.dp))
    // its own dock: the dock's first four apps either side of a raised button that opens the INDEX
    val ground = deckGround()
    Box(Modifier.fillMaxWidth().height(96.dp).bleed(14.dp)) {
        Box(Modifier.align(Alignment.TopCenter).offset(y = (-4).dp).size(88.dp).clip(CircleShape).background(ground))
        HudButton({ kit.index(false) }, Modifier.align(Alignment.TopCenter).offset(y = 6.dp).size(68.dp).clip(CircleShape).background(t.fg).testTag("unitsHandle"), label = "Open the INDEX") {
            LineIcon(Lucide.GRID, size = 24.dp, color = t.bg, stroke = 2f)
        }
        if (kit.s.dockOn) {
            val four = kit.dock.take(4)
            Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(64.dp).padding(horizontal = 16.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                four.take(2).forEach { DeckApp(kit, it) }
                Spacer(Modifier.width(96.dp))
                four.drop(2).forEach { DeckApp(kit, it) }
                repeat(4 - four.size) { Spacer(Modifier.size(46.dp)) }
            }
        }
    }
}

/** The player card: cover, song, a flat switch and the progress; one slim row while nothing plays. */
@Composable
private fun DeckPlayer(kit: HomeKit) {
    val t = LocalTokens.current; val track = kit.track
    if (track == null) return HudButton(kit.player, Modifier.fillMaxWidth().height(56.dp).card(kit).testTag("deckPlayer"), label = "Open the player") {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            LitIcon(Lucide.MUSIC, 30.dp)
            HudText("NOTHING PLAYING", size = 8.sp, color = t.dim, spacing = 0.16.em)
        }
    }
    HudButton(kit.player, Modifier.fillMaxWidth().card(kit).testTag("deckPlayer"), label = "Open the player") {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                TrackCover(track, 54.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HudText("${if (track.playing) "NOW PLAYING" else "PAUSED"} · ${track.app.uppercase()}", size = 7.sp, color = t.dim, spacing = 0.14.em, raw = true)
                    HudText(track.title, size = 12.sp, display = true, spacing = 0.em, raw = true)
                    HudText(track.artist.uppercase(), size = 7.sp, color = t.dim, spacing = 0.14.em, raw = true)
                }
                FlatSwitch(track.playing) { kit.media(MediaAction.TOGGLE) }
            }
            val k = if (track.duration > 0) (track.position.toFloat() / track.duration).coerceIn(0f, 1f) else 0f
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                HudText(mss(track.position), size = 7.sp, color = t.dim, spacing = 0.06.em, raw = true)
                Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(t.line(.14f))) { Box(Modifier.fillMaxWidth(k).fillMaxHeight().background(t.fg)) }
                HudText(mss(track.duration), size = 7.sp, color = t.dim, spacing = 0.06.em, raw = true)
            }
        }
    }
}

/** DECK's weather card: now, big, the details, the week when nothing plays, and the next eight hours as bars filling the rest. */
@Composable
private fun DeckWeather(kit: HomeKit, roomy: Boolean, modifier: Modifier, fill: Boolean = true) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val wx = kit.atmos?.weather; val pt = LocalPt.current
    HudButton(kit.tapWeather, modifier.card(kit).testTag("deckWeather"), label = "The weather") {
        Column(Modifier.fillMaxWidth().then(if (fill) Modifier.fillMaxHeight() else Modifier).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                HudText("WEATHER · ${kit.atmos?.place?.uppercase() ?: "--"}", size = 7.5.sp, color = t.dim, spacing = 0.16.em, raw = true)
                wx?.let { Chip("RAIN ${it.rain}%", Lucide.UMBRELLA) }
            }
            if (wx == null) return@Column HudText("TURN ATMOS ON FOR THE WEATHER (08)", size = 8.sp, color = t.dim, spacing = 0.14.em)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
                HudText("${wx.temp}°", size = if (roomy) 64.sp else 48.sp, display = true, spacing = 0.em, raw = true)
                Column(Modifier.padding(bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HudText(wx.cond, size = 8.sp, spacing = 0.14.em)
                    HudText("H${wx.hi} L${wx.lo}", size = 7.5.sp, color = t.dim, spacing = 0.14.em, raw = true)
                }
            }
            val speed = if (kit.s.wxUnit == WxUnit.F) "MPH" else "KM/H"
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp)) {
                listOf((if (pt) "SENSAÇÃO" else "FEELS") to (wx.feels?.let { "$it°" } ?: "--"), (if (pt) "VENTO" else "WIND") to "${wx.wind} $speed",
                    (if (pt) "UMIDADE" else "HUMID") to (wx.humidity?.let { "$it%" } ?: "--"), "UV" to (wx.uv?.toString() ?: "--")).forEach { (k, v) ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(t.line(.06f)).padding(horizontal = 9.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        HudText(k, size = 6.5.sp, color = t.dim, spacing = 0.12.em, raw = true)
                        HudText(v, size = 9.sp, spacing = 0.04.em, raw = true)
                    }
                }
            }
            val days = wx.days.drop(1).take(5)
            if (roomy && days.isNotEmpty()) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp)) {
                val locale = if (pt) Locale.forLanguageTag("pt-BR") else Locale.ENGLISH
                days.forEachIndexed { n, d ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(t.line(.06f)).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        HudText(LocalDate.now().plusDays(n + 1L).dayOfWeek.getDisplayName(DayStyle.SHORT, locale).uppercase().take(3), size = 7.sp, spacing = 0.1.em, raw = true)
                        HudText("${d.hi}° · ${d.lo}°", size = 7.sp, color = t.dim, spacing = 0.04.em, raw = true)
                    }
                }
            }
            HourTemps(wx.hourTemps, LocalTime.now().hour, Modifier.fillMaxWidth().then(if (fill) Modifier.weight(1f, fill = false).heightIn(min = 60.dp, max = 130.dp) else Modifier.height(72.dp)), fill2())
        }
    }
}

/** Eight hours' temperatures as labelled bars, this hour in the accent; late in the day it's the day's last eight, the hours gone dimmed. */
@Composable
private fun HourTemps(temps: List<Int>, from: Int, modifier: Modifier, accent: androidx.compose.ui.graphics.Color) {
    val t = LocalTokens.current
    val next = temps.withIndex().drop(minOf(from, temps.size - 8).coerceAtLeast(0)).take(8)
    if (next.isEmpty()) return
    val lo = next.minOf { it.value } - 3; val hi = maxOf(next.maxOf { it.value }, lo + 1)
    Row(modifier, Arrangement.spacedBy(5.dp), Alignment.Bottom) {
        next.forEachIndexed { n, (h, v) ->
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Bottom)) {
                val now = h == from; val gone = h < from
                HudText("$v°", size = 7.sp, color = if (now) accent else t.dim.copy(alpha = if (gone) .5f else 1f), spacing = 0.04.em, raw = true)
                Box(Modifier.fillMaxWidth().weight(1f), Alignment.BottomCenter) {
                    Box(Modifier.fillMaxWidth().fillMaxHeight((v - lo).toFloat() / (hi - lo)).clip(RoundedCornerShape(6.dp)).background(if (now) accent else t.line(if (gone) .07f else .16f)))
                }
                HudText("%02d".format(h), size = 7.sp, color = t.dim, spacing = 0.04.em, raw = true)
            }
        }
    }
}

@Composable
private fun DeckApp(kit: HomeKit, a: AppEntry) =
    HudButton({ kit.launch(a.key) }, label = a.label(kit.s), onLongClick = { kit.hold(a.key) }) { AppIcon(a.key, kit.s, kit.icon, 46.dp) }

/** DECK's switch laid flat: right and in the accent while playing. */
@Composable
private fun FlatSwitch(on: Boolean, onClick: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    HudButton(onClick, Modifier.size(56.dp, 32.dp).clip(RoundedCornerShape(16.dp)).background(if (on) accent else t.line(.12f)), label = if (on) "Pause" else "Play") {
        Box(Modifier.fillMaxSize().padding(4.dp), if (on) Alignment.CenterEnd else Alignment.CenterStart) {
            Box(Modifier.size(24.dp).clip(CircleShape).background(if (on) onColor(accent) else t.fg))
        }
    }
}

// ---------- POSTER: Swiss poster type

@Composable
private fun ColumnScope.PosterHome(kit: HomeKit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val open = LocalSheet.current
    val week = remember { LocalDate.now().get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR) }
    Column(Modifier.fillMaxWidth().padding(top = 8.dp, start = 6.dp, end = 6.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 7.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            HudText("${kit.s.unitId} · Nº $week", size = 8.sp, spacing = 0.22.em, raw = true)
            Ticking(kit.clock, color = t.fg) { it.date ?: it.dateShort }
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(t.fg))
        Hatch(Modifier.padding(top = 6.dp).width(60.dp))
        // the hour and the minutes as two blocks, as big as the width allows in the display font
        if (kit.s.faceOf(HomeStyle.POSTER) != StyleFace.STACK) ClockSpot(kit, HomeStyle.POSTER, Modifier.padding(top = 14.dp))
        else BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 14.dp)) {
            val measurer = rememberTextMeasurer(); val font = LocalDisplayFont.current; val density = LocalDensity.current
            val wide = remember(font) { measurer.measure("88", TextStyle(fontFamily = font, fontSize = 100.sp)).size.width.toFloat() }
            val px = with(density) { maxWidth.toPx() }
            val size = (100f * px * .96f / wide).coerceAtMost(180f).sp
            val style = TextStyle(lineHeight = size * .86f)
            HudButton(kit.tapClock, label = "The clock", onLongClick = { open(HomeSheet.Face(HomeStyle.POSTER)) }) {
                Column {
                    Ticking(kit.clock, size = size, color = t.fg, display = true, spacing = (-0.03).em, style = style) { it.hh }
                    Ticking(kit.clock, size = size, color = accent, display = true, spacing = (-0.03).em, style = style) { it.mm }
                }
            }
        }
        // six readouts, each changed by holding it; the seconds can sit in any of them
        Column(Modifier.fillMaxWidth().padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            (0 until 6).chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { row.forEach { i -> SlotTile(kit, i, Modifier.weight(1f), big = 18.sp) } }
            }
        }
    }
    // what's playing, set like the rest of the poster: a rule, the title big, and the visualizer filling the room under it
    Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 6.dp), verticalArrangement = Arrangement.Bottom) { kit.track?.let { PosterPlayer(kit, it) } }
    HomeFoot(kit)
}

@Composable
private fun ColumnScope.PosterPlayer(kit: HomeKit, track: dev.tachyon.sentinel.data.Track) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Box(Modifier.fillMaxWidth().height(2.dp).background(t.fg))
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        HudButton(kit.player, Modifier.weight(1f).testTag("posterPlayer"), label = "Open the player") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HudText(listOfNotNull(if (track.playing) "NOW PLAYING" else "PAUSED", track.artist.uppercase().ifBlank { null }).joinToString(" · "), size = 8.sp, color = t.dim, spacing = 0.2.em, raw = true)
                HudText(track.title.uppercase(), size = 22.sp, display = true, spacing = 0.em, raw = true)
            }
        }
        HudButton({ kit.media(dev.tachyon.sentinel.data.MediaAction.TOGGLE) }, Modifier.size(48.dp).clip(CircleShape).background(accent), label = if (track.playing) "Pause" else "Play") {
            LineIcon(if (track.playing) Icons.PAUSE else Icons.PLAY, Modifier.align(Alignment.Center), size = 18.dp, color = onColor(accent), fill = true)
        }
    }
    if (kit.s.viz) Viz(kit.s, track.playing, Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(min = 48.dp, max = 150.dp).padding(top = 12.dp))
}

// ---------- BRIEF: greeting, the time, three readouts, the day, and tiles

/** Something BRIEF's tiles hold: a plan from the calendar or a signal to answer. */
private class Brief(val key: String, val icon: String, val text: String)

@Composable
private fun ColumnScope.BriefHome(kit: HomeKit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    var done by rememberSaveable { mutableStateOf(listOf<String>()) }
    val pt = LocalPt.current
    val items = remember(kit.plans, kit.signals, pt) {
        val now = System.currentTimeMillis()
        (kit.plans.orEmpty().filter { it.at >= now }.map { Brief("plan:${it.at}:${it.title}", Lucide.CALENDAR, "${it.title.uppercase()} ${if (pt) "ÀS" else "AT"} ${clockOf(it.at)}") } +
            kit.signals.filter { it.replies != null }.distinctBy { it.title }.map { Brief("sig:${it.key}", Lucide.MESSAGE, "${if (pt) "RESPONDER" else "REPLY TO"} ${it.title.uppercase()}") }).take(6)
    }
    HudLine(kit)
    Column(Modifier.fillMaxWidth().weight(1f).padding(top = 14.dp).clip(RoundedCornerShape(28.dp)).background(softFill()).padding(start = 14.dp, end = 14.dp, top = 18.dp, bottom = 14.dp)) {
        val hour = remember { LocalTime.now().hour }
        HudText(when (hour) { in 5..11 -> "GOOD MORNING."; in 12..17 -> "GOOD AFTERNOON."; else -> "GOOD EVENING." }, size = 14.sp, spacing = 0.12.em)
        HudText("HERE'S YOUR DAY.", size = 14.sp, color = t.dim, spacing = 0.12.em)
        ClockSpot(kit, HomeStyle.BRIEF, Modifier.padding(top = 12.dp))
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(6.dp)) {
            repeat(3) { i -> SlotTile(kit, i, Modifier.weight(1f), icon = true) }
        }
        CardSpot(kit, 0, true, Modifier.padding(top = 8.dp))
        if (items.isNotEmpty()) SoftLabel("TODAY · ${items.count { it.key !in done }} LEFT", Modifier.padding(top = 12.dp, bottom = 8.dp))
        else Spacer(Modifier.height(8.dp))
        items.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), Arrangement.spacedBy(6.dp)) {
                row.forEach { b ->
                    val off = b.key in done
                    HudButton({ done = if (off) done - b.key else done + b.key }, Modifier.weight(1f).aspectRatio(1.15f).clip(RoundedCornerShape(16.dp)).background(t.bg.copy(alpha = .4f)).softBorder(RoundedCornerShape(16.dp)).alpha(if (off) .45f else 1f), label = b.text) {
                        Column(Modifier.fillMaxSize().padding(10.dp), Arrangement.SpaceBetween) {
                            if (off) Box(Modifier.size(26.dp).clip(RoundedCornerShape(9.dp)).background(accent), Alignment.Center) { LineIcon(Icons.CHECK, size = 13.dp, color = onColor(accent), stroke = 3f) }
                            else LitIcon(b.icon, 26.dp)
                            HudText(b.text, size = 7.5.sp, spacing = 0.1.em, maxLines = 3, raw = true, style = TextStyle(textDecoration = if (off) TextDecoration.LineThrough else null, lineHeight = 10.sp))
                        }
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        HudButton({ kit.index(true) }, Modifier.fillMaxWidth().padding(top = 2.dp).height(46.dp).clip(RoundedCornerShape(16.dp)).background(t.bg.copy(alpha = .4f)).softBorder(RoundedCornerShape(16.dp)).testTag("briefSearch"), label = "Search or launch") {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                HudText("›", size = 14.sp, color = accent, display = true, raw = true)
                HudText("SEARCH OR LAUNCH", size = 10.sp, color = t.dim, spacing = 0.14.em)
            }
        }
    }
    HomeFoot(kit)
}

/** One moment on BRIEF's day: when, what, its icon. */
private class Moment(val at: Long, val text: String, val icon: String)

/**
 * Today as a rail from morning to midnight: what's been (struck through), where you are now, and what's still to come, from
 * everything that has a time: your calendar, sunrise and sunset, the hour rain peaks, and the next alarm when it's today.
 */
@Composable
private fun DayLine(kit: HomeKit, modifier: Modifier) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val pt = LocalPt.current; val ctx = androidx.compose.ui.platform.LocalContext.current
    val now = System.currentTimeMillis()
    val wx = kit.atmos?.weather
    val midnight = remember(now / 3_600_000) { dev.tachyon.sentinel.system.dayStart(1) }
    val moments = remember(kit.plans, kit.next, wx, now / 60_000, pt) {
        val alarm = runCatching { ctx.getSystemService(android.app.AlarmManager::class.java).nextAlarmClock?.triggerTime }.getOrNull()
        val rain = wx?.hourRain?.withIndex()?.drop(java.time.LocalTime.now().hour + 1)?.filter { it.value >= 40 }?.maxByOrNull { it.value }
        buildList {
            kit.plans.orEmpty().forEach { add(Moment(it.at, it.title.uppercase(), Lucide.CALENDAR)) }
            kit.next?.takeIf { n -> n.begin < midnight && kit.plans.orEmpty().none { it.at == n.begin } }?.let { add(Moment(it.begin, it.title.uppercase(), Lucide.CALENDAR)) }
            wx?.sunrise?.takeIf { it > 0 }?.let { add(Moment(it, if (pt) "NASCER DO SOL" else "SUNRISE", Lucide.SUNRISE)) }
            wx?.sunset?.takeIf { it > 0 }?.let { add(Moment(it, if (pt) "PÔR DO SOL" else "SUNSET", Lucide.SUNSET)) }
            rain?.let { add(Moment(dev.tachyon.sentinel.system.dayStart() + it.index * 3_600_000L, "${if (pt) "CHUVA" else "RAIN"} ${it.value}%", Lucide.UMBRELLA)) }
            alarm?.takeIf { it in now until midnight }?.let { add(Moment(it, if (pt) "ALARME" else "ALARM", Lucide.ALARM)) }
        }.filter { it.at < midnight }.sortedBy { it.at }
    }
    // the last two that passed, now, and what's left
    val rows: List<Pair<Moment?, Int>> = moments.filter { it.at < now }.takeLast(2).map { it to -1 } + listOf(null to 0) + moments.filter { it.at >= now }.take(5).map { it to 1 }
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(t.bg).softBorder(RoundedCornerShape(18.dp)).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            HudText("THE DAY", size = 7.5.sp, color = t.dim, spacing = 0.16.em)
            HudText("${dayGone()}% ${if (pt) "PASSOU" else "GONE"}", size = 7.5.sp, color = t.dim, spacing = 0.16.em, raw = true)
        }
        // the rail runs through every dot, so the rows spread over the card instead of leaving it blank
        Box(Modifier.fillMaxWidth().weight(1f).padding(top = 10.dp)) {
            Box(Modifier.padding(start = 49.dp, top = 6.dp, bottom = 6.dp).width(1.5.dp).fillMaxHeight().background(t.line(.14f)))
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                rows.forEach { (m, when_) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        HudText(m?.let { clockOf(it.at) } ?: if (pt) "AGORA" else "NOW", Modifier.width(36.dp), size = 7.5.sp, color = if (when_ == 0) fill2() else t.dim, spacing = 0.06.em, raw = true)
                        Box(Modifier.size(if (when_ == 0) 9.dp else 7.dp).clip(CircleShape).background(when (when_) { 0 -> accent; -1 -> t.line(.3f); else -> t.bg })
                            .then(if (when_ == 1) Modifier.border(1.5.dp, t.line(.4f), CircleShape) else Modifier))
                        if (m != null) LineIcon(m.icon, size = 13.dp, color = if (when_ < 0) t.dim else t.fg, stroke = 2f)
                        HudText(m?.text ?: if (pt) "VOCÊ ESTÁ AQUI" else "YOU ARE HERE", size = 8.5.sp, color = if (when_ < 0) t.dim else if (when_ == 0) accent else t.fg, spacing = 0.14.em, raw = true,
                            style = TextStyle(textDecoration = if (when_ < 0) TextDecoration.LineThrough else null))
                    }
                }
                if (rows.size == 1) HudText("NOTHING ELSE TODAY", Modifier.padding(start = 56.dp), size = 7.5.sp, color = t.dim, spacing = 0.14.em)
            }
        }
    }
}

// ---------- BANDS: strips that open

@Composable
private fun ColumnScope.BandsHome(kit: HomeKit) {
    val t = LocalTokens.current; val sheet = LocalSheet.current
    var open by rememberSaveable { mutableIntStateOf(0) }
    HudLine(kit)
    Column(Modifier.fillMaxWidth().weight(1f).padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        kit.s.cardsOf(HomeStyle.BANDS).forEachIndexed { i, card ->
            val on = open == i
            // hold a strip to put another card in it
            Column(Modifier.fillMaxWidth().then(if (on) Modifier.weight(1f) else Modifier.height(52.dp)).softPanel(20.dp).holdToEdit(80) { sheet(HomeSheet.Card(i)) }.testTag("strip_${card.name}")) {
                HudButton({ open = i }, Modifier.fillMaxWidth().height(52.dp), label = card.title) {
                    Row(Modifier.fillMaxWidth().padding(start = 11.dp, end = 12.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                        LitIcon(cardIcon(card), 28.dp)
                        HudText(card.title, Modifier.weight(1f), size = 9.5.sp, spacing = 0.2.em)
                        if (!on) HudText(stripSum(kit, card), Modifier.weight(1f, fill = false), size = 7.5.sp, color = t.dim, spacing = 0.14.em, raw = true)
                        HudText("%02d".format(i + 1), size = 7.5.sp, color = t.dim, spacing = 0.12.em, raw = true)
                    }
                }
                // the day line spreads over the strip and the chart has its own taps, so only lists scroll
                val scrolls = card != HomeCard.DAY && card != HomeCard.CHART
                if (on) Column(Modifier.fillMaxWidth().weight(1f).then(if (scrolls) Modifier.verticalScroll(rememberScrollState()) else Modifier).padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when (card) {
                        HomeCard.TIME -> TimeStrip(kit); HomeCard.WEATHER -> WeatherStrip(kit); HomeCard.PLAYER -> PlayerStrip(kit); HomeCard.SIGNALS -> SignalsStrip(kit)
                        HomeCard.DAY -> DayLine(kit, Modifier.fillMaxSize()); HomeCard.CHART -> HourCard(kit, Modifier)
                        HomeCard.ORB, HomeCard.MODE -> {}
                    }
                }
            }
        }
    }
    HomeFoot(kit)
}

/** What a closed strip says about its card. */
private fun stripSum(kit: HomeKit, c: HomeCard): String = when (c) {
    HomeCard.TIME, HomeCard.DAY -> kit.next?.let { "${it.title.uppercase()} ${clockOf(it.begin)}" } ?: "NOTHING NEXT"
    HomeCard.WEATHER -> kit.atmos?.let { "${it.weather.temp}° ${it.weather.cond}" } ?: "OFF"
    HomeCard.PLAYER -> kit.track?.title?.uppercase() ?: "NOTHING PLAYING"
    HomeCard.SIGNALS -> "${kit.notif} NEW"
    HomeCard.CHART -> kit.s.hourChart.let { c -> kit.hourly[c]?.let { "${c.title} ${c.dayText(it)}" } ?: c.title }
    HomeCard.ORB, HomeCard.MODE -> ""
}

/** A soft row in an open strip: a lit icon, a name and a value at the end. */
@Composable
private fun StripRow(icon: String, name: String, value: String, hot: Boolean = false, rawName: Boolean = true) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(t.line(.05f)).padding(horizontal = 11.dp, vertical = 9.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        LitIcon(icon, 24.dp)
        HudText(name, Modifier.weight(1f), size = 8.5.sp, spacing = 0.14.em, raw = rawName)
        HudText(value, size = 7.5.sp, color = if (hot) LocalAccent.current else t.dim, spacing = 0.1.em, raw = true)
    }
}

@Composable
private fun ColumnScope.TimeStrip(kit: HomeKit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val pt = LocalPt.current
    // the BANDS clock face, wherever a TIME card sits
    ClockSpot(kit, HomeStyle.BANDS)
    val gone = dayGone(); val left = (24 * 60 - LocalTime.now().toSecondOfDay() / 60).toLong()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            HudText("THE DAY", size = 7.5.sp, color = t.dim, spacing = 0.16.em)
            HudText("$gone% ${if (pt) "PASSOU" else "GONE"} · ${spanText(left)} ${if (pt) "RESTAM" else "LEFT"}", size = 7.5.sp, color = t.dim, spacing = 0.14.em, raw = true)
        }
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(t.line(.12f))) { Box(Modifier.fillMaxWidth(gone / 100f).fillMaxHeight().background(fill2())) }
    }
    val now = System.currentTimeMillis()
    val later = kit.plans.orEmpty().filter { it.at >= now }.sortedBy { it.at }.take(3)
    if (later.isEmpty()) HudText("NOTHING ELSE TODAY", size = 8.sp, color = t.dim, spacing = 0.14.em)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { later.forEachIndexed { n, p -> StripRow(Lucide.CALENDAR, p.title.uppercase(), clockOf(p.at), hot = n == 0) } }
}

@Composable
private fun ColumnScope.WeatherStrip(kit: HomeKit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val wx = kit.atmos?.weather; val pt = LocalPt.current
    if (wx == null) return HudText("TURN ATMOS ON FOR THE WEATHER (08)", size = 8.sp, color = t.dim, spacing = 0.14.em)
    HudButton(kit.tapWeather, label = "The weather page") {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            HudText("${wx.temp}°", size = 60.sp, display = true, spacing = 0.em, raw = true)
            Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                HudText(wx.cond, size = 8.sp, spacing = 0.16.em)
                HudText("${if (pt) "CHUVA" else "RAIN"} ${wx.rain}% · H${wx.hi} L${wx.lo}", size = 8.sp, color = t.dim, spacing = 0.16.em, raw = true)
            }
        }
    }
    HourTemps(wx.hourTemps, LocalTime.now().hour, Modifier.fillMaxWidth().height(130.dp), fill2())
    val speed = if (kit.s.wxUnit == WxUnit.F) "MPH" else "KM/H"
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp)) {
        listOf((if (pt) "SENSAÇÃO" else "FEELS") to (wx.feels?.let { "$it°" } ?: "--"), (if (pt) "VENTO" else "WIND") to "${wx.wind} $speed",
            (if (pt) "UMIDADE" else "HUMID") to (wx.humidity?.let { "$it%" } ?: "--"), "UV" to (wx.uv?.toString() ?: "--")).forEach { (k, v) ->
            Column(Modifier.weight(1f).softPanel(12.dp).padding(horizontal = 9.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                HudText(k, size = 6.5.sp, color = t.dim, spacing = 0.12.em, raw = true)
                HudText(v, size = 9.sp, spacing = 0.04.em, raw = true)
            }
        }
    }
    val days = wx.days.drop(1).take(5)
    if (days.isNotEmpty()) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp)) {
        val locale = if (pt) Locale.forLanguageTag("pt-BR") else Locale.ENGLISH
        days.forEachIndexed { n, d ->
            Column(Modifier.weight(1f).softPanel(12.dp).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                HudText(LocalDate.now().plusDays(n + 1L).dayOfWeek.getDisplayName(DayStyle.SHORT, locale).uppercase().take(3), size = 7.sp, spacing = 0.1.em, raw = true)
                HudText("${d.hi}° · ${d.lo}°", size = 7.sp, color = t.dim, spacing = 0.04.em, raw = true)
            }
        }
    }
}

@Composable
private fun ColumnScope.PlayerStrip(kit: HomeKit) {
    val t = LocalTokens.current; val track = kit.track
    if (track == null) return HudText("NOTHING PLAYING · PLAY SOMETHING AND IT SHOWS HERE", size = 8.sp, color = t.dim, spacing = 0.14.em, maxLines = 2)
    HudButton(kit.player, label = "Open the player") {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            TrackCover(track, 104.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HudText("${if (track.playing) "NOW PLAYING" else "PAUSED"} · ${track.app.uppercase()}", size = 7.sp, color = t.dim, spacing = 0.14.em, raw = true)
                HudText(track.title, size = 15.sp, display = true, spacing = 0.em, maxLines = 2, raw = true)
                HudText(track.artist.uppercase(), size = 7.5.sp, color = t.dim, spacing = 0.14.em, raw = true)
            }
        }
    }
    val k = if (track.duration > 0) (track.position.toFloat() / track.duration).coerceIn(0f, 1f) else 0f
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(t.line(.14f))) { Box(Modifier.fillMaxWidth(k).fillMaxHeight().background(t.fg)) }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { HudText(mss(track.position), size = 7.sp, color = t.dim, raw = true); HudText(mss(track.duration), size = 7.sp, color = t.dim, raw = true) }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        HudButton({ kit.media(MediaAction.PREV) }, label = "Previous") { LineIcon(Icons.PREV, size = 20.dp, stroke = 2f) }
        PlayButton(kit, track.playing, 52.dp)
        HudButton({ kit.media(MediaAction.NEXT) }, label = "Next") { LineIcon(Icons.NEXT, size = 20.dp, stroke = 2f) }
    }
    if (track.next.isNotBlank()) StripRow(Lucide.MUSIC, if (LocalPt.current) "A SEGUIR" else "UP NEXT", track.next.uppercase(), rawName = true)
}

@Composable
private fun ColumnScope.SignalsStrip(kit: HomeKit) {
    val t = LocalTokens.current
    if (kit.signals.isEmpty()) return HudText("ALL CLEAR", size = 8.sp, color = t.dim, spacing = 0.16.em)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        kit.signals.sortedByDescending { it.time }.take(6).forEach { sig ->
            HudButton(kit.openSignals, Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(t.line(.05f)), label = "Open signals") {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    kit.appOf(sig)?.let { AppIcon(it.key, kit.s, kit.icon, 34.dp) } ?: LitIcon(Lucide.BELL, 34.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        HudText(sig.title.uppercase().ifBlank { sig.app.uppercase() }, size = 9.sp, spacing = 0.14.em, raw = true)
                        HudText(sig.text, size = 8.sp, color = t.dim, spacing = 0.02.em, raw = true)
                    }
                    dev.tachyon.sentinel.ui.Badge(sig.count)
                }
            }
        }
    }
    HudButton(kit.openSignals, Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(14.dp)).background(t.line(.07f)).testTag("openSignals"), label = "Open signals") {
        HudText("OPEN SIGNALS", size = 8.sp, spacing = 0.16.em)
    }
}
