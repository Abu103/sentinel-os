package dev.tachyon.sentinel.ui.home

import dev.tachyon.sentinel.ui.theme.fill2
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.DayPlan
import dev.tachyon.sentinel.data.HeaderStyle
import dev.tachyon.sentinel.data.MediaAction
import dev.tachyon.sentinel.data.HourChart
import dev.tachyon.sentinel.data.NextEvent
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.slotsOf
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Signal
import dev.tachyon.sentinel.data.Track
import dev.tachyon.sentinel.data.Weather
import dev.tachyon.sentinel.data.dockApps
import dev.tachyon.sentinel.data.dockOn
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.data.unitCount
import dev.tachyon.sentinel.system.Atmos
import dev.tachyon.sentinel.system.clockOf
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.LitIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.blink
import dev.tachyon.sentinel.ui.faces.ClockState
import dev.tachyon.sentinel.ui.faces.clockState
import dev.tachyon.sentinel.ui.onColor
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDateTime

/**
 * What every home style of APPEARANCE (07) draws from, gathered once by [HomeScreen]; the APPEARANCE page builds one from
 * sample data for its previews ([previewKit]), where every action does nothing.
 */
class HomeKit(
    val s: Settings, val clock: State<ClockState>, val apps: List<AppEntry>, val dock: List<AppEntry>, val alerts: Map<String, Int>,
    val icon: (String) -> ImageBitmap?, val signals: List<Signal>, val track: Track?, val atmos: Atmos?, val power: Power?,
    val uses: Map<String, Int>, val next: NextEvent?, val plans: List<DayPlan>?, val hours: List<Long>?, val units: Int,
    val launch: (String) -> Unit = {}, val hold: (String) -> Unit = {}, val index: (search: Boolean) -> Unit = {}, val openSignals: () -> Unit = {},
    val media: (MediaAction) -> Unit = {}, val player: () -> Unit = {}, val tapClock: () -> Unit = {}, val tapWeather: () -> Unit = {},
    /** A readout tapped: its own detail (WX follows the weather tap setting). */
    val tapReadout: (dev.tachyon.sentinel.data.Readout) -> Unit = {},
    /** A double tap on the style's own empty space (CLASSIC's pages), passed on to GESTURES. */
    val act: (Gesture) -> Unit = {},
    /** A dock swipe's action, the same as on the SENTINEL home. */
    val action: (Action) -> Unit = {},
    /** Every readout's value now, SIGNAL's hourly charts, a way to change settings and to open SYSTEM CONFIG at a section. */
    val readings: Map<Readout, String> = emptyMap(), val hourly: Map<HourChart, List<Int>> = emptyMap(),
    val update: ((Settings) -> Settings) -> Unit = {}, val config: (String?) -> Unit = {},
) {
    /** What the home's slot [i] shows, null being POSTER's seconds. */
    fun slot(i: Int) = s.slotsOf(s.homeStyle).getOrNull(i)
    fun value(r: Readout?) = r?.let { readings[it] } ?: "--"
    val notif get() = signals.sumOf { it.count }
    val temp get() = atmos?.let { "${it.weather.temp}°" } ?: "--"
    val pwr get() = power?.let { "${it.level}%" } ?: "--"
    val nextAt get() = next?.let { clockOf(it.begin) } ?: "--"
    fun app(key: String) = apps.firstOrNull { it.key == key }
    /** The app a signal came from, for its icon. */
    fun appOf(sig: Signal) = apps.firstOrNull { it.pkg == sig.pkg && it.userId == sig.userId }
}

/** A kit for APPEARANCE's previews: the phone's own apps and clock, with sample weather, power and signals so every style shows filled in. */
@Composable
fun previewKit(s: Settings, apps: List<AppEntry>, icon: (String) -> ImageBitmap?): HomeKit {
    val clock = remember(s.h24, s.secs, s.date) { mutableStateOf(clockState(LocalDateTime.now(), s)) }
    return remember(s, apps, clock) {
        val now = System.currentTimeMillis(); val hour = 3_600_000L
        val chat = apps.firstOrNull { "whatsapp" in it.pkg || "telegram" in it.pkg || "messag" in it.pkg } ?: apps.firstOrNull()
        val signals = listOfNotNull(chat?.let { Signal("sample", it.pkg, it.userId, "SAM", "Are we still on for eight?", now, ongoing = false, summary = false, app = it.name, count = 3) })
        val wx = Weather(24, "CLOUDY", 9, 27, 19, 30, hourTemps = List(24) { h -> 18 + (if (h in 6..15) h - 6 else 15 - (h - 15).coerceAtLeast(0)).coerceIn(0, 9) })
        val day = List(24) { h -> if (h in 7..22) h % 5 + 2 else 0 }
        HomeKit(s, clock, apps, dockApps(apps, s), emptyMap(), icon, signals, null, Atmos(wx, "HERE"), Power(82, false, null), emptyMap(),
            NextEvent(now + 2 * hour, "DENTIST"), listOf(DayPlan(16f, 17f, now + 2 * hour, "DENTIST")), day.map { it * 240_000L },
            unitCount(apps, s), readings = mapOf(Readout.PWR to "82%", Readout.NOTIF to "03", Readout.WX to "24°", Readout.RAIN to "30%", Readout.NEXT to clockOf(now + 2 * hour),
                Readout.NET to "WIFI", Readout.ALARM to "07:00", Readout.STEPS to "3,265", Readout.SUN to "SET 18:40"),
            hourly = mapOf(HourChart.SCREEN to day.map { it * 4 }, HourChart.TEMP to wx.hourTemps))
    }
}

/** Text that follows the clock; only it redraws each second, not the home around it. */
@Composable
fun Ticking(
    clock: State<ClockState>, modifier: Modifier = Modifier, size: TextUnit = 7.5.sp, color: Color = LocalTokens.current.dim, display: Boolean = false,
    spacing: TextUnit = 0.22.em, style: TextStyle = TextStyle.Default, text: (ClockState) -> String,
) = HudText(text(clock.value), modifier, size = size, color = color, spacing = spacing, display = display, style = style, raw = true)

/** The 1.3 HUD line the styles open with: the unit and the section, then the time with seconds and the status square. HEADER OFF leaves it out; MINIMAL keeps the unit and status short. */
@Composable
fun HudLine(kit: HomeKit, sec: String = "SEC_HOME", end: (@Composable RowScope.() -> Unit)? = null) {
    val t = LocalTokens.current; val s = kit.s
    if (s.headerStyle == HeaderStyle.OFF) return
    val minimal = s.headerStyle == HeaderStyle.MINIMAL
    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp).testTag("hudLine"), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        HudText("UNIT //", size = 7.5.sp, color = t.dim, spacing = 0.22.em, raw = true)
        HudText(s.unitId, size = 7.5.sp, spacing = 0.22.em, raw = true)
        if (!minimal) HudText(sec, size = 7.5.sp, color = t.dim, spacing = 0.22.em, raw = true)
        Spacer(Modifier.weight(1f))
        if (end != null) end() else {
            if (!minimal && s.headerSecs) Ticking(kit.clock) { "${it.hh}:${it.mm}:${it.ss}" }
            if (s.headerStatus) {
                Box(Modifier.size(6.dp).alpha(blink()).background(LocalAccent.current))
                HudText(if (s.silent) "SILENT RUN" else s.statusWord, size = 7.5.sp, color = t.dim, spacing = 0.22.em)
            }
        }
    }
}

/** A thin accent bar, a dim label and a hairline: the section labels of the 1.3 look. */
@Composable
fun SoftLabel(text: String, modifier: Modifier = Modifier, end: String? = null) {
    val t = LocalTokens.current
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Box(Modifier.size(3.dp, 11.dp).clip(RoundedCornerShape(2.dp)).background(fill2()))
        HudText(text, size = 8.sp, color = t.dim, spacing = 0.28.em)
        Box(Modifier.weight(1f).height(1.dp).background(t.line(.09f)))
        end?.let { HudText(it, size = 8.sp, spacing = 0.2.em, raw = true) }
    }
}

/** The UNITS handle: a tap opens the INDEX, like a swipe up. */
@Composable
fun UnitsHandle(kit: HomeKit, modifier: Modifier = Modifier) {
    val t = LocalTokens.current
    HudButton({ kit.index(false) }, modifier.testTag("unitsHandle"), label = "Open the INDEX") {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LineIcon(Icons.UP, size = 12.dp, color = t.dim, stroke = 2f)
            HudText("${kit.units} UNITS", size = 7.sp, color = t.dim, spacing = 0.3.em)
        }
    }
}

/** The bottom of a style: the UNITS handle, then the dock when the home has one. */
@Composable
fun ColumnScope.HomeFoot(kit: HomeKit) {
    UnitsHandle(kit, Modifier.align(Alignment.CenterHorizontally))
    if (kit.s.dockOn) {
        Spacer(Modifier.height(4.dp))
        // the styles sit 14 dp from the edges; the dock keeps SENTINEL's 24, so it is the same size on every home
        Box(Modifier.padding(horizontal = 10.dp)) { Dock(kit.dock, kit.s, kit.alerts, kit.icon, kit.launch, kit.hold, onSwipe = kit.action) }
    } else Spacer(Modifier.height(8.dp))
}

/** A soft tile with a big value over a small label, the readout of every style; [icon] adds a lit icon on top. */
@Composable
fun ValueTile(label: String, value: String, modifier: Modifier = Modifier, icon: String? = null, big: TextUnit = 15.sp, onClick: (() -> Unit)? = null, onLongClick: (() -> Unit)? = null) {
    val t = LocalTokens.current
    val body = @Composable {
        Column(Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            icon?.let { LitIcon(it, 26.dp) }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HudText(value, size = big, display = true, spacing = 0.02.em, raw = true)
                HudText(label, size = 7.sp, color = t.dim, spacing = 0.16.em)
            }
        }
    }
    if (onClick == null && onLongClick == null) Box(modifier.softPanel(16.dp)) { body() }
    else HudButton(onClick ?: {}, modifier.softPanel(16.dp), label = label, onLongClick = onLongClick) { body() }
}

/** A song's cover, or the accent with a note while it has none. */
@Composable
fun TrackCover(track: Track?, size: Dp, modifier: Modifier = Modifier) {
    val accent = LocalAccent.current
    val art = remember(track?.art) { track?.art?.asImageBitmap() }
    Box(modifier.size(size).clip(RoundedCornerShape(size * .28f)).background(accent), Alignment.Center) {
        if (art != null) Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else LineIcon(Lucide.MUSIC, size = size * .42f, color = onColor(accent), stroke = 2f)
    }
}

/** The player as one soft row: cover, song, artist and play or pause; a tap opens the player. Nothing playing, nothing shows. */
@Composable
fun PlayerRow(kit: HomeKit, modifier: Modifier = Modifier) {
    val track = kit.track ?: return
    val t = LocalTokens.current
    HudButton(kit.player, modifier.fillMaxWidth().softPanel(20.dp).testTag("stylePlayer"), label = "Open the player") {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            TrackCover(track, 36.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                HudText(track.title.uppercase(), size = 9.sp, spacing = 0.14.em, raw = true)
                HudText(track.artist.uppercase().ifBlank { track.app.uppercase() }, size = 7.sp, color = t.dim, spacing = 0.14.em, raw = true)
            }
            PlayButton(kit, track.playing, 34.dp)
        }
    }
}

/** Play or pause on a solid square. */
@Composable
fun PlayButton(kit: HomeKit, playing: Boolean, size: Dp) {
    val t = LocalTokens.current
    HudButton({ kit.media(MediaAction.TOGGLE) }, Modifier.size(size).clip(RoundedCornerShape(size * .32f)).background(t.fg), label = if (playing) "Pause" else "Play") {
        LineIcon(if (playing) Icons.PAUSE else Icons.PLAY, size = size * .42f, color = t.bg, stroke = 2f)
    }
}

/** An app as an icon with its name under it; a tap opens it, a hold its menu. */
@Composable
fun AppCell(kit: HomeKit, app: AppEntry, size: Dp = 48.dp, modifier: Modifier = Modifier) {
    val t = LocalTokens.current
    val name = app.label(kit.s)
    HudButton({ kit.launch(app.key) }, modifier, label = name, onLongClick = { kit.hold(app.key) }) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box {
                AppIcon(app.key, kit.s, kit.icon, size)
                kit.alerts[app.key]?.let { dev.tachyon.sentinel.ui.Badge(it, Modifier.align(Alignment.TopEnd)) }
            }
            HudText(name, size = 7.sp, color = t.fg, spacing = 0.1.em, raw = true)
        }
    }
}

/** Widens the content by [edge] on each side, into the page margins. */
fun Modifier.bleed(edge: Dp) = layout { m, c ->
    val extra = (edge * 2).roundToPx()
    val p = m.measure(c.copy(minWidth = c.minWidth + extra, maxWidth = c.maxWidth + extra))
    layout(p.width - extra, p.height) { p.place(-extra / 2, 0) }
}

// when the last hold was taken, by its press's time, so a card never answers a hold that a readout inside it already took
private var heldAt = -1L

/**
 * A hold anywhere inside, over buttons too, calls [onHold]; what's under the finger never sees the lift that follows.
 * A card waits [lag] longer than the readouts inside it, so the readout under the finger wins.
 */
fun Modifier.holdToEdit(lag: Long = 0, onHold: () -> Unit): Modifier = pointerInput(onHold) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val let = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis + lag) {
            var c = down
            do { c = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break } while (c.pressed && (c.position - down.position).getDistance() <= viewConfiguration.touchSlop)
            true
        }
        if (let != null || heldAt == down.uptimeMillis) return@awaitEachGesture
        heldAt = down.uptimeMillis; onHold()
        do { val e = awaitPointerEvent(PointerEventPass.Initial); e.changes.forEach { it.consume() } } while (e.changes.any { it.pressed })
    }
}
