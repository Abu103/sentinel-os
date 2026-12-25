package dev.tachyon.sentinel.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.DashMode
import dev.tachyon.sentinel.data.dockOn
import dev.tachyon.sentinel.data.HomeStyle
import dev.tachyon.sentinel.data.MediaAction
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
import dev.tachyon.sentinel.ui.softFill
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.ui.theme.LocalPt
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The home in the style picked in HOME › APPEARANCE. [HomeScreen] keeps the gestures, the side pages and the sheets around it;
 * SENTINEL lands here only in the APPEARANCE previews, since the real one is [HomeScreen]'s own.
 */
@Composable
fun StyledHome(kit: HomeKit, modifier: Modifier = Modifier) = Box(modifier.fillMaxSize()) {
    val t = LocalTokens.current; val deck = kit.s.homeStyle == HomeStyle.DECK
    // DECK sits on a lighter ground, with its own dark bar along the bottom edge
    if (deck) {
        Box(Modifier.fillMaxSize().background(deckGround()))
        val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(nav + 64.dp).background(t.bg))
    }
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

/** DECK's ground: a step lighter than the background, the dark cards a step below it. */
@Composable
fun deckGround() = LocalTokens.current.let { t -> t.fg.copy(alpha = .07f).compositeOver(t.bg) }

// ---------- SENTINEL, for the previews

@Composable
private fun ColumnScope.SentinelPreview(kit: HomeKit) {
    HudLine(kit)
    Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 24.dp)) { ClockFace(kit.clock.value, kit.s, {}) }
    Row(Modifier.fillMaxWidth().padding(top = 16.dp), Arrangement.spacedBy(6.dp)) {
        ValueTile("PWR", kit.pwr, Modifier.weight(1f), Lucide.BATTERY)
        ValueTile("SIG", "${kit.notif} NEW", Modifier.weight(1f), Lucide.BELL)
        ValueTile("WX", kit.temp, Modifier.weight(1f), Lucide.CLOUD_SUN)
    }
    Spacer(Modifier.weight(1f))
    PlayerRow(kit)
    HomeFoot(kit)
}

// ---------- CLASSIC: widgets and apps on pages you swipe

@Composable
private fun ColumnScope.ClassicHome(kit: HomeKit) {
    val s = kit.s; val t = LocalTokens.current
    HudLine(kit)
    // favorites first, then the most used, never what the dock already holds
    val picks = remember(kit.apps, s.favs, s.hidden, kit.uses, kit.dock) {
        val docked = kit.dock.map { it.key }.toSet()
        (s.favs.mapNotNull(kit::app) + mostUsed(kit.apps, s, kit.uses, 28)).distinctBy { it.key }.filter { it.key !in docked && it.key !in s.hidden }.take(20)
    }
    val pager = rememberPagerState { 2 }
    HorizontalPager(pager, Modifier.weight(1f).padding(top = 12.dp).testTag("classicPages")) { page ->
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (page == 0) {
                ClockWidget(kit)
                AppGrid(kit, picks.take(4), 4)
                PlayerRow(kit)
                Row(Modifier.fillMaxWidth().height(160.dp), Arrangement.spacedBy(10.dp)) {
                    NextWidget(kit, Modifier.weight(1f).fillMaxHeight())
                    Box(Modifier.weight(1f)) { AppGrid(kit, picks.drop(4).take(4), 2) }
                }
            } else {
                Row(Modifier.fillMaxWidth().height(84.dp), Arrangement.spacedBy(10.dp)) {
                    PowerWidget(kit, Modifier.weight(1f).fillMaxHeight())
                    WeatherWidget(kit, Modifier.weight(1f).fillMaxHeight())
                }
                AppGrid(kit, picks.drop(8), 4)
            }
        }
    }
    Row(Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp), Arrangement.spacedBy(6.dp)) {
        repeat(2) { i -> Box(Modifier.size(if (pager.currentPage == i) 16.dp else 6.dp, 6.dp).clip(CircleShape).background(if (pager.currentPage == i) t.fg else t.line(.22f))) }
    }
    HomeFoot(kit)
}

/** Apps [columns] across, the last row filled out with room. */
@Composable
private fun AppGrid(kit: HomeKit, apps: List<AppEntry>, columns: Int) = Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    apps.chunked(columns).forEach { row ->
        Row(Modifier.fillMaxWidth()) {
            row.forEach { AppCell(kit, it, 48.dp, Modifier.weight(1f)) }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun ClockWidget(kit: HomeKit) {
    val t = LocalTokens.current; val wx = kit.atmos?.weather
    Column(Modifier.fillMaxWidth().height(156.dp).softPanel(22.dp).padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Top) {
            HudButton(kit.tapClock, label = "The clock") { Ticking(kit.clock, size = 52.sp, color = t.fg, display = true, spacing = 0.01.em) { it.time } }
            HudButton(kit.tapWeather, label = "The weather") {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HudText(wx?.let { "${it.temp}° ${it.cond}" } ?: "--", size = 9.sp, spacing = 0.14.em)
                    HudText(wx?.let { "H${it.hi} L${it.lo}" } ?: "", size = 9.sp, color = t.dim, spacing = 0.14.em, raw = true)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Ticking(kit.clock) { it.dateShort }
            wx?.let { Chip("RAIN ${it.rain}%", Lucide.CLOUD) }
        }
    }
}

/** A small pill with an icon and a word, on a faint fill. */
@Composable
private fun Chip(text: String, icon: String? = null, modifier: Modifier = Modifier) {
    val t = LocalTokens.current
    Row(modifier.height(26.dp).clip(RoundedCornerShape(10.dp)).background(t.line(.08f)).padding(horizontal = 10.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        icon?.let { LineIcon(it, size = 12.dp, stroke = 2f) }
        HudText(text, size = 7.5.sp, spacing = 0.16.em)
    }
}

@Composable
private fun NextWidget(kit: HomeKit, modifier: Modifier) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val plans = kit.plans.orEmpty().filter { it.at >= System.currentTimeMillis() }.take(2)
    Column(modifier.softPanel(22.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LitIcon(Lucide.CALENDAR, 26.dp)
        val shown = plans.map { clockOf(it.at) to it.title }.ifEmpty { listOfNotNull(kit.next?.let { clockOf(it.begin) to it.title }) }
        if (shown.isEmpty()) HudText("NOTHING NEXT", size = 8.sp, color = t.dim, spacing = 0.14.em)
        shown.forEachIndexed { i, (at, title) ->
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                HudText(at, size = 9.sp, color = if (i == 0) accent else t.dim, spacing = 0.12.em, raw = true)
                HudText(title.uppercase(), size = 9.sp, spacing = 0.12.em, raw = true)
            }
        }
    }
}

@Composable
private fun PowerWidget(kit: HomeKit, modifier: Modifier) {
    val t = LocalTokens.current; val level = kit.power?.level ?: 0
    Column(modifier.softPanel(22.dp).padding(14.dp), Arrangement.Center, Alignment.Start) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            HudText(if (kit.power?.charging == true) "CHARGING" else "PWR", size = 7.5.sp, color = t.dim, spacing = 0.16.em)
            HudText(kit.pwr, size = 15.sp, display = true, spacing = 0.02.em, raw = true)
        }
        Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(6.dp).clip(CircleShape).background(t.line(.12f))) {
            Box(Modifier.fillMaxWidth(level / 100f).fillMaxHeight().clip(CircleShape).background(LocalAccent.current))
        }
    }
}

@Composable
private fun WeatherWidget(kit: HomeKit, modifier: Modifier) {
    val wx = kit.atmos?.weather
    HudButton(kit.tapWeather, modifier.softPanel(22.dp), label = "The weather") {
        Row(Modifier.fillMaxSize().padding(14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            LitIcon(Lucide.CLOUD_SUN, 26.dp)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                HudText(kit.temp, size = 15.sp, display = true, spacing = 0.02.em, raw = true)
                HudText(wx?.cond ?: "NO WEATHER", size = 7.sp, color = LocalTokens.current.dim, spacing = 0.14.em)
            }
        }
    }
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
    Box(Modifier.fillMaxWidth().padding(top = 14.dp).height(206.dp).softPanel(24.dp)) {
        LetterOrb(kit, Modifier.fillMaxSize())
        HudText("DRAG TO SPIN · TAP A BIG LETTER", Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp), size = 7.sp, color = t.dim, spacing = 0.16.em)
    }
    Column(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Ticking(kit.clock, size = 32.sp, color = t.fg, display = true, spacing = 0.02.em) { "${it.hh}:${it.mm}:${it.ss}" }
        Ticking(kit.clock) { it.date ?: it.dateShort }
    }
    ScreenTime(kit, Modifier.padding(top = 14.dp))
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(6.dp)) {
        listOf("PWR" to kit.pwr, "SIG" to "${kit.notif}", "WX" to kit.temp).forEach { (k, v) ->
            Column(Modifier.weight(1f).softPanel(16.dp).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HudText(k, size = 7.sp, color = t.dim, spacing = 0.16.em)
                HudText(v, size = 14.sp, display = true, spacing = 0.02.em, raw = true)
            }
        }
    }
    Spacer(Modifier.weight(1f))
    HomeFoot(kit)
}

/** Today's screen time hour by hour; a tap on a bar shows that hour. Without usage access it says so. */
@Composable
private fun ScreenTime(kit: HomeKit, modifier: Modifier) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    var hour by remember { mutableStateOf<Int?>(null) }
    val hours = kit.hours
    Column(modifier.fillMaxWidth().softPanel(22.dp).padding(horizontal = 14.dp, vertical = 13.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            LitIcon(Lucide.HOURGLASS, 26.dp)
            HudText("SCREEN TIME", Modifier.weight(1f), size = 7.5.sp, color = t.dim, spacing = 0.16.em)
            val h = hour
            HudText(when {
                hours == null -> "--"
                h != null -> "%02d:00 · %d MIN".format(h, (hours.getOrElse(h) { 0L } / 60_000).toInt())
                else -> spanText(hours.sum() / 60_000) + " TODAY"
            }, size = 8.5.sp, spacing = 0.14.em, raw = true)
        }
        if (hours == null) HudText("NEEDS USAGE ACCESS (19)", size = 7.5.sp, color = t.dim, spacing = 0.14.em)
        else {
            val top = (hours.maxOrNull() ?: 0L).coerceAtLeast(1L)
            Row(Modifier.fillMaxWidth().height(62.dp), Arrangement.spacedBy(3.dp)) {
                hours.take(24).forEachIndexed { h, v ->
                    val k = v.toFloat() / top
                    Box(Modifier.weight(1f).fillMaxHeight().pointerInput(h) { detectTapGestures { hour = if (hour == h) null else h } }, Alignment.BottomCenter) {
                        Box(Modifier.fillMaxWidth().fillMaxHeight(maxOf(.08f, k)).clip(RoundedCornerShape(3.dp)).background(if (hour == h) accent else t.fg.copy(alpha = .18f + k * .5f)))
                    }
                }
            }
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

// ---------- DASH: greeting, search and four modes

@Composable
private fun ColumnScope.DashHome(kit: HomeKit) {
    val t = LocalTokens.current; val s = kit.s
    var mode by rememberSaveable { mutableStateOf(DashMode.WORK) }
    HudLine(kit)
    Column(Modifier.weight(1f).padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HudText("${if (LocalPt.current) "OLÁ" else "HELLO"}, ${s.unitId}", size = 17.sp, display = true, spacing = 0.05.em, raw = true)
                Hatch(Modifier.width(60.dp))
            }
            Ticking(kit.clock) { it.dateShort }
        }
        HudButton({ kit.index(true) }, Modifier.fillMaxWidth().height(46.dp).softPanel(16.dp).testTag("dashSearch"), label = "Search units") {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                LineIcon(Lucide.SEARCH, size = 15.dp, color = t.dim, stroke = 2f)
                HudText("SEARCH UNITS", size = 10.sp, color = t.dim, spacing = 0.14.em)
            }
        }
        ModeTiles(mode) { mode = it }
        Row(Modifier.fillMaxWidth().weight(1.7f), Arrangement.spacedBy(8.dp)) {
            DashWeather(kit, Modifier.weight(1f).fillMaxHeight())
            DashTimer(mode, Modifier.weight(1f).fillMaxHeight())
        }
        val cards = remember(kit.apps, s, kit.uses, mode) { modeApps(kit.apps, s, kit.uses, mode) }
        cards.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(8.dp)) {
                pair.forEach { a -> ModeCard(kit, a, Modifier.weight(1f).fillMaxHeight()) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
    HomeFoot(kit)
}

/** WORK, PLAY, FOCUS and REST as four tiles; the picked one fills in. Shared with DASH's INDEX. */
@Composable
fun ModeTiles(mode: DashMode, onPick: (DashMode) -> Unit) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        DashMode.entries.forEach { m ->
            val on = m == mode; val shape = RoundedCornerShape(16.dp)
            HudButton({ onPick(m) }, Modifier.weight(1f).height(52.dp).then(if (on) Modifier.clip(shape).background(t.fg) else Modifier.softPanel(16.dp)).testTag("mode_${m.name}"), label = m.name) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LineIcon(modeIcon(m), size = 15.dp, color = if (on) t.bg else t.fg, stroke = 2f)
                    HudText(modeName(m), size = 7.5.sp, color = if (on) t.bg else t.fg, spacing = 0.16.em, raw = true)
                }
            }
        }
    }
}

/** A mode's name in the language in use: PLAY here is leisure, not the media button, so the table's TOCAR won't do. */
@Composable
fun modeName(m: DashMode) = if (LocalPt.current) when (m) { DashMode.WORK -> "TRABALHO"; DashMode.PLAY -> "LAZER"; DashMode.FOCUS -> "FOCO"; DashMode.REST -> "DESCANSO" } else m.name

fun modeIcon(m: DashMode) = when (m) { DashMode.WORK -> Lucide.BRIEFCASE; DashMode.PLAY -> Lucide.GAMEPAD; DashMode.FOCUS -> Lucide.HOURGLASS; DashMode.REST -> Lucide.MOON }

/** One of a mode's apps on a soft card, with what waits in it. */
@Composable
fun ModeCard(kit: HomeKit, a: AppEntry, modifier: Modifier) {
    val accent = LocalAccent.current; val waiting = kit.alerts[a.key]
    HudButton({ kit.launch(a.key) }, modifier.softPanel(18.dp), label = a.label(kit.s), onLongClick = { kit.hold(a.key) }) {
        Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            AppIcon(a.key, kit.s, kit.icon, 32.dp)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HudText(a.label(kit.s), size = 9.sp, spacing = 0.14.em, raw = true)
                HudText(if (waiting != null) "$waiting NEW" else a.type(kit.s).title.substringBefore(' '), size = 7.sp, color = accent, spacing = 0.16.em)
            }
        }
    }
}

@Composable
private fun DashWeather(kit: HomeKit, modifier: Modifier) {
    val t = LocalTokens.current; val wx = kit.atmos?.weather; val accent = LocalAccent.current
    HudButton(kit.tapWeather, modifier.softPanel(22.dp), label = "The weather") {
        Column(Modifier.fillMaxSize().padding(14.dp)) {
            HudText("WEATHER", size = 7.5.sp, color = t.dim, spacing = 0.16.em)
            HudText(kit.temp, Modifier.padding(top = 10.dp), size = 36.sp, display = true, spacing = 0.em, raw = true)
            HudText(wx?.cond ?: "OFF", Modifier.padding(top = 6.dp), size = 7.5.sp, spacing = 0.16.em)
            Spacer(Modifier.weight(1f))
            // the next hours' temperatures as bars, this hour in the accent
            val now = java.time.LocalTime.now().hour
            val temps = wx?.hourTemps?.drop(now)?.take(7).orEmpty()
            if (temps.isNotEmpty()) Row(Modifier.fillMaxWidth().height(28.dp), Arrangement.spacedBy(4.dp), Alignment.Bottom) {
                val lo = temps.min(); val hi = maxOf(temps.max(), lo + 1)
                temps.forEachIndexed { i, v -> Box(Modifier.weight(1f).fillMaxHeight(.3f + .7f * (v - lo) / (hi - lo)).clip(RoundedCornerShape(3.dp)).background(if (i == 0) accent else t.line(.18f))) }
            }
        }
    }
}

/** A timer on a ring: tap to start or pause; 25 minutes, 50 in FOCUS. */
@Composable
private fun DashTimer(mode: DashMode, modifier: Modifier) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val full = if (mode == DashMode.FOCUS) 3000 else 1500
    var left by rememberSaveable(mode) { mutableIntStateOf(full) }
    var run by rememberSaveable(mode) { mutableStateOf(false) }
    LaunchedEffect(run, mode) { while (run && left > 0) { delay(1000); left-- }; if (left == 0) run = false }
    HudButton({ if (left == 0) { left = full } else { run = !run } }, modifier.softPanel(22.dp).testTag("dashTimer"), label = if (run) "Pause the timer" else "Start the timer") {
        Column(Modifier.fillMaxSize().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            HudText(if (mode == DashMode.FOCUS) modeName(mode) else "TIMER", Modifier.align(Alignment.Start), size = 7.5.sp, color = t.dim, spacing = 0.16.em, raw = mode == DashMode.FOCUS)
            Box(Modifier.weight(1f).aspectRatio(1f).padding(6.dp), Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = 7.dp.toPx(); val box = Size(size.width - w, size.height - w); val at = Offset(w / 2, w / 2)
                    drawArc(t.fg.copy(alpha = .12f), 0f, 360f, false, at, box, style = Stroke(w))
                    drawArc(accent, -90f, 360f * left / full, false, at, box, style = Stroke(w, cap = StrokeCap.Round))
                }
                HudText("%02d:%02d".format(left / 60, left % 60), size = 16.sp, display = true, spacing = 0.em, raw = true)
            }
            HudText(if (run) "TAP TO PAUSE" else if (left == 0) "TAP TO RESET" else "TAP TO START", size = 7.sp, color = t.dim, spacing = 0.16.em)
        }
    }
}

// ---------- DECK: soft cards on the lighter ground

@Composable
private fun ColumnScope.DeckHome(kit: HomeKit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val track = kit.track
    var flipped by rememberSaveable { mutableStateOf(listOf<String>()) }
    Row(Modifier.fillMaxWidth().padding(top = 4.dp, start = 4.dp, end = 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(t.bg), Alignment.Center) { HudText(kit.s.unitId.take(1), size = 16.sp, display = true, spacing = 0.em, raw = true) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            HudText("UNIT // ${kit.s.unitId}", size = 7.5.sp, color = t.dim, spacing = 0.16.em, raw = true)
            HudText("${kit.notif} SIGNALS", size = 7.5.sp, spacing = 0.16.em)
        }
        Ticking(kit.clock) { "${it.hh}:${it.mm}:${it.ss}" }
    }
    Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(24.dp)).background(t.bg).padding(horizontal = 20.dp, vertical = 18.dp)) {
        Ticking(kit.clock) { it.date ?: it.dateShort }
        HudButton(kit.tapClock, Modifier.padding(top = 6.dp), label = "The clock") { Ticking(kit.clock, size = 60.sp, color = t.fg, display = true, spacing = 0.em) { it.time } }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            HudButton(kit.tapWeather, label = "The weather") { Chip("${kit.temp} ${kit.atmos?.weather?.cond ?: ""}".trim(), Lucide.CLOUD) }
            kit.atmos?.weather?.let { HudText("H${it.hi} L${it.lo}", size = 7.5.sp, color = t.dim, spacing = 0.16.em, raw = true) }
        }
    }
    // readout pills: a tap flips one to its name and back
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(6.dp)) {
        listOf("PWR" to kit.pwr, "NOTIF" to "%02d".format(kit.notif), "WX" to kit.temp, "NEXT" to kit.nextAt).forEach { (k, v) ->
            val on = k in flipped
            HudButton({ flipped = if (on) flipped - k else flipped + k }, Modifier.weight(1f).height(38.dp).clip(CircleShape).background(if (on) accent else t.bg), label = k) {
                HudText(if (on) k else v, size = 9.sp, color = if (on) onColor(accent) else t.fg, spacing = 0.1.em, raw = !on)
            }
        }
    }
    // the media card: cover, song and a switch that plays and pauses
    HudButton(kit.player, Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp).clip(RoundedCornerShape(24.dp)).background(t.bg), label = "Open the player") {
        Column(Modifier.fillMaxSize().padding(18.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                TrackCover(track, 80.dp)
                Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HudText(if (track == null) "NOTHING PLAYING" else if (track.playing) "NOW PLAYING" else "PAUSED", size = 7.5.sp, color = t.dim, spacing = 0.16.em)
                    HudText(track?.app?.uppercase() ?: "", size = 9.sp, spacing = 0.14.em, raw = true)
                }
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(Modifier.weight(1f)) {
                    HudText(track?.title ?: "—", size = 18.sp, display = true, spacing = 0.em, raw = true)
                    HudText(track?.artist?.uppercase() ?: "", Modifier.padding(top = 5.dp), size = 7.5.sp, color = t.dim, spacing = 0.14.em, raw = true)
                    val k = track?.takeIf { it.duration > 0 }?.let { (it.position.toFloat() / it.duration).coerceIn(0f, 1f) } ?: 0f
                    Box(Modifier.padding(top = 14.dp).fillMaxWidth().height(4.dp).clip(CircleShape).background(t.line(.14f))) {
                        Box(Modifier.fillMaxWidth(k).fillMaxHeight().background(t.fg))
                    }
                }
                PlaySwitch(track?.playing == true) { if (track != null) kit.media(MediaAction.TOGGLE) }
            }
        }
    }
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

@Composable
private fun DeckApp(kit: HomeKit, a: AppEntry) =
    HudButton({ kit.launch(a.key) }, label = a.label(kit.s), onLongClick = { kit.hold(a.key) }) { AppIcon(a.key, kit.s, kit.icon, 46.dp) }

/** DECK's tall switch: up and in the accent while playing. */
@Composable
private fun PlaySwitch(on: Boolean, onClick: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    HudButton(onClick, Modifier.size(40.dp, 100.dp).clip(RoundedCornerShape(20.dp)).background(if (on) accent else t.line(.12f)), label = if (on) "Pause" else "Play") {
        Box(Modifier.fillMaxSize().padding(5.dp), if (on) Alignment.TopCenter else Alignment.BottomCenter) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(if (on) onColor(accent) else t.fg))
        }
    }
}

// ---------- POSTER: Swiss poster type

@Composable
private fun ColumnScope.PosterHome(kit: HomeKit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val week = remember { java.time.LocalDate.now().get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR) }
    Column(Modifier.fillMaxWidth().padding(top = 8.dp, start = 6.dp, end = 6.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 7.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            HudText("${kit.s.unitId} · Nº $week", size = 8.sp, spacing = 0.22.em, raw = true)
            Ticking(kit.clock, color = t.fg) { it.date ?: it.dateShort }
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(t.fg))
        Hatch(Modifier.padding(top = 6.dp).width(60.dp))
        // the hour and the minutes as two blocks, as big as the width allows in the display font
        BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 14.dp)) {
            val measurer = rememberTextMeasurer(); val font = LocalDisplayFont.current; val density = LocalDensity.current
            val wide = remember(font) { measurer.measure("88", TextStyle(fontFamily = font, fontSize = 100.sp)).size.width.toFloat() }
            val px = with(density) { maxWidth.toPx() }
            val size = (100f * px * .96f / wide).coerceAtMost(180f).sp
            val style = TextStyle(lineHeight = size * .86f)
            HudButton(kit.tapClock, label = "The clock") {
                Column {
                    Ticking(kit.clock, size = size, color = t.fg, display = true, spacing = (-0.03).em, style = style) { it.hh }
                    Ticking(kit.clock, size = size, color = accent, display = true, spacing = (-0.03).em, style = style) { it.mm }
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(listOf("PWR" to kit.pwr, "WX" to kit.temp, "NOTIF" to "%02d".format(kit.notif)), listOf("NEXT" to kit.nextAt, "RAIN" to (kit.atmos?.let { "${it.weather.rain}%" } ?: "--"), "SEC" to "")).forEach { row ->
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                    row.forEach { (k, v) ->
                        Column(Modifier.weight(1f).softPanel(14.dp).padding(horizontal = 11.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            HudText(k, size = 7.5.sp, color = t.dim, spacing = 0.2.em)
                            if (k == "SEC") Ticking(kit.clock, size = 18.sp, color = t.fg, display = true, spacing = 0.em) { it.ss }
                            else HudText(v, size = 18.sp, display = true, spacing = 0.em, raw = true)
                        }
                    }
                }
            }
        }
    }
    Spacer(Modifier.weight(1f))
    HomeFoot(kit)
}

// ---------- BRIEF: greeting and tiles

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
            kit.signals.distinctBy { it.title }.map { Brief("sig:${it.key}", Lucide.MESSAGE, "${if (pt) "RESPONDER" else "REPLY TO"} ${it.title.uppercase()}") }).take(6)
    }
    HudLine(kit)
    Column(Modifier.fillMaxWidth().weight(1f).padding(top = 14.dp).clip(RoundedCornerShape(28.dp)).background(softFill()).padding(start = 14.dp, end = 14.dp, top = 18.dp, bottom = 14.dp)) {
        val hour = remember { java.time.LocalTime.now().hour }
        HudText(when (hour) { in 5..11 -> "GOOD MORNING."; in 12..17 -> "GOOD AFTERNOON."; else -> "GOOD EVENING." }, size = 14.sp, spacing = 0.12.em)
        HudText("HERE'S YOUR DAY.", size = 14.sp, color = t.dim, spacing = 0.12.em)
        Box(Modifier.padding(top = 12.dp).clip(RoundedCornerShape(11.dp)).background(t.bg).padding(horizontal = 11.dp, vertical = 7.dp)) {
            Ticking(kit.clock, size = 10.sp, color = t.fg, spacing = 0.14.em) { it.time }
        }
        Spacer(Modifier.weight(1f))
        SoftLabel("TODAY · ${items.count { it.key !in done }} LEFT", Modifier.padding(bottom = 8.dp))
        if (items.isEmpty()) HudText("NOTHING ELSE TODAY", Modifier.padding(vertical = 18.dp), size = 8.sp, color = t.dim, spacing = 0.16.em)
        items.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), Arrangement.spacedBy(6.dp)) {
                row.forEach { b ->
                    val off = b.key in done
                    HudButton({ done = if (off) done - b.key else done + b.key }, Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(t.bg).alpha(if (off) .45f else 1f), label = b.text) {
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
        HudButton({ kit.index(true) }, Modifier.fillMaxWidth().padding(top = 2.dp).height(46.dp).clip(RoundedCornerShape(16.dp)).background(t.bg).testTag("briefSearch"), label = "Search or launch") {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                HudText("›", size = 14.sp, color = accent, display = true, raw = true)
                HudText("SEARCH OR LAUNCH", size = 10.sp, color = t.dim, spacing = 0.14.em)
            }
        }
    }
    HomeFoot(kit)
}

// ---------- BANDS: strips that open

@Composable
private fun ColumnScope.BandsHome(kit: HomeKit) {
    val t = LocalTokens.current
    var open by rememberSaveable { mutableIntStateOf(0) }
    HudLine(kit)
    val strips = listOf(
        Triple("TIME", Lucide.CLOCK, kit.next?.let { "${it.title.uppercase()} ${clockOf(it.begin)}" } ?: "NOTHING NEXT"),
        Triple("WEATHER", Lucide.CLOUD_SUN, kit.atmos?.let { "${it.weather.temp}° ${it.weather.cond}" } ?: "OFF"),
        Triple("PLAYER", Lucide.MUSIC, kit.track?.title?.uppercase() ?: "NOTHING PLAYING"),
        Triple("SIGNALS", Lucide.BELL, "${kit.notif} NEW"),
    )
    Column(Modifier.fillMaxWidth().weight(1f).padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        strips.forEachIndexed { i, (name, icon, sum) ->
            val on = open == i
            Column(Modifier.fillMaxWidth().then(if (on) Modifier.weight(1f) else Modifier.height(52.dp)).softPanel(20.dp).testTag("strip_$name")) {
                HudButton({ open = i }, Modifier.fillMaxWidth().height(52.dp), label = name) {
                    Row(Modifier.fillMaxWidth().padding(start = 11.dp, end = 12.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                        LitIcon(icon, 28.dp)
                        HudText(name, Modifier.weight(1f), size = 9.5.sp, spacing = 0.2.em)
                        if (!on) HudText(sum, Modifier.weight(1f, fill = false), size = 7.5.sp, color = t.dim, spacing = 0.14.em, raw = true)
                        HudText("%02d".format(i + 1), size = 7.5.sp, color = t.dim, spacing = 0.12.em, raw = true)
                    }
                }
                if (on) Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp)) {
                    when (i) { 0 -> TimeStrip(kit); 1 -> WeatherStrip(kit); 2 -> PlayerStrip(kit); else -> SignalsStrip(kit) }
                }
            }
        }
    }
    HomeFoot(kit)
}

@Composable
private fun TimeStrip(kit: HomeKit) {
    val t = LocalTokens.current
    HudButton(kit.tapClock, label = "The clock") { Ticking(kit.clock, size = 64.sp, color = t.fg, display = true, spacing = 0.em) { it.time } }
    Ticking(kit.clock, Modifier.padding(top = 8.dp), color = t.fg) { it.date ?: it.dateShort }
    Hatch(Modifier.padding(top = 14.dp).width(60.dp))
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), Arrangement.spacedBy(6.dp)) {
        ValueTile("NEXT", kit.nextAt, Modifier.weight(1f))
        ValueTile(kit.next?.title?.uppercase()?.take(14) ?: "TODAY", kit.next?.let { spanText(((it.begin - System.currentTimeMillis()) / 60_000).coerceAtLeast(0)) } ?: "--", Modifier.weight(1f))
    }
}

@Composable
private fun WeatherStrip(kit: HomeKit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val wx = kit.atmos?.weather
    if (wx == null) return HudText("TURN ATMOS ON FOR THE WEATHER (07)", size = 8.sp, color = t.dim, spacing = 0.14.em)
    HudButton(kit.tapWeather, label = "The weather page") {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            HudText("${wx.temp}°", size = 56.sp, display = true, spacing = 0.em, raw = true)
            Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                HudText(wx.cond, size = 8.sp, spacing = 0.16.em)
                HudText("RAIN ${wx.rain}% · H${wx.hi} L${wx.lo}", size = 8.sp, color = t.dim, spacing = 0.16.em, raw = true)
            }
        }
    }
    val now = java.time.LocalTime.now().hour
    val next = wx.hourTemps.withIndex().drop(now + 1).take(5)
    if (next.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(top = 14.dp), Arrangement.spacedBy(5.dp)) {
        next.forEach { (h, v) ->
            Column(Modifier.weight(1f).softPanel(12.dp).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HudText("%02dH".format(h), size = 7.5.sp, color = t.dim, spacing = 0.1.em, raw = true)
                HudText("$v°", size = 9.sp, color = if (v == next.maxOf { it.value }) accent else t.fg, spacing = 0.1.em, raw = true)
            }
        }
    }
}

@Composable
private fun PlayerStrip(kit: HomeKit) {
    val t = LocalTokens.current; val track = kit.track
    if (track == null) return HudText("NOTHING PLAYING · PLAY SOMETHING AND IT SHOWS HERE", size = 8.sp, color = t.dim, spacing = 0.14.em, maxLines = 2)
    HudButton(kit.player, label = "Open the player") {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            TrackCover(track, 64.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                HudText(track.title.uppercase(), size = 10.sp, spacing = 0.14.em, raw = true)
                HudText(track.artist.uppercase(), size = 7.5.sp, color = t.dim, spacing = 0.14.em, raw = true)
            }
        }
    }
    val k = if (track.duration > 0) (track.position.toFloat() / track.duration).coerceIn(0f, 1f) else 0f
    Box(Modifier.padding(top = 16.dp).fillMaxWidth().height(4.dp).clip(CircleShape).background(t.line(.14f))) { Box(Modifier.fillMaxWidth(k).fillMaxHeight().background(t.fg)) }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(22.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        HudButton({ kit.media(MediaAction.PREV) }, label = "Previous") { LineIcon(Icons.PREV, size = 18.dp, stroke = 2f) }
        PlayButton(kit, track.playing, 42.dp)
        HudButton({ kit.media(MediaAction.NEXT) }, label = "Next") { LineIcon(Icons.NEXT, size = 18.dp, stroke = 2f) }
    }
}

@Composable
private fun SignalsStrip(kit: HomeKit) {
    val t = LocalTokens.current
    if (kit.signals.isEmpty()) return HudText("ALL CLEAR", size = 8.sp, color = t.dim, spacing = 0.16.em)
    kit.signals.take(6).forEach { sig ->
        HudButton(kit.openSignals, Modifier.fillMaxWidth(), label = "Open signals") {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                kit.appOf(sig)?.let { AppIcon(it.key, kit.s, kit.icon, 28.dp) } ?: LitIcon(Lucide.BELL, 28.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    HudText(sig.title.uppercase().ifBlank { sig.app.uppercase() }, size = 9.sp, spacing = 0.14.em, raw = true)
                    HudText(sig.text, size = 7.5.sp, color = t.dim, spacing = 0.04.em, raw = true)
                }
                dev.tachyon.sentinel.ui.Badge(sig.count)
            }
        }
    }
}
