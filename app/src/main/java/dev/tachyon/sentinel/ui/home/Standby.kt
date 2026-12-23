package dev.tachyon.sentinel.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.StandbyLook
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.LitIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.NightTokens
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale

/** STANDBY shows while the phone charges lying on its side, with the option on. */
fun standbyOn(s: Settings, charging: Boolean, sideways: Boolean) = s.standby && charging && sideways

/** From 22:00 to 07:00, with RED AT NIGHT on, STANDBY goes dim red. */
fun standbyRed(s: Settings, hour: Int) = s.standbyRed && (hour >= 22 || hour < 7)

/** What the tiles show; null where there is nothing to say. */
data class StandbyInfo(val next: Pair<String, String>?, val weather: Pair<String, String>?, val charge: Int?, val chargeLine: String?)

/**
 * STANDBY, a bedside clock while the phone charges sideways: one big clock with the charge, the clock with NEXT / WEATHER / CHARGE tiles,
 * or a dial with four tiles. Black but for the clock and the tiles; it dims after a minute, and a tap wakes it.
 */
@Composable
fun Standby(s: Settings, info: StandbyInfo) {
    val view = LocalView.current
    androidx.compose.runtime.DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { now = LocalDateTime.now(); delay(1000L - System.currentTimeMillis() % 1000) } }
    var dim by remember { mutableStateOf(false) }
    var poke by remember { mutableStateOf(0) }
    LaunchedEffect(poke) { dim = false; delay(60_000); dim = true }
    val red = standbyRed(s, now.hour)
    val tokens = if (red) NightTokens else LocalTokens.current
    CompositionLocalProvider(LocalTokens provides tokens, LocalAccent provides if (red) NightTokens.fg else LocalAccent.current) {
        Box(Modifier.fillMaxSize().background(Color.Black).clickable(remember { MutableInteractionSource() }, null) { poke++ }.testTag("standby")) {
            Row(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 32.dp, vertical = 20.dp).alpha(if (dim) .45f else 1f),
                Arrangement.spacedBy(22.dp), Alignment.CenterVertically) {
                val time = "%02d:%02d".format(if (s.h24) now.hour else (now.hour % 12).let { if (it == 0) 12 else it }, now.minute)
                val date = "${now.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH).uppercase()} · ${now.dayOfMonth} ${now.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase()}"
                when (s.standbyLook) {
                    StandbyLook.CLOCK -> Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        HudText(time, size = 150.sp, display = true, spacing = 0.em)
                        HudText(date, size = 11.sp, color = tokens.dim, spacing = 0.4.em)
                        info.charge?.let { c -> ChargeBar(c, Modifier.width(220.dp)); info.chargeLine?.let { HudText(it, size = 8.sp, color = tokens.dim, spacing = 0.18.em) } }
                    }
                    StandbyLook.TILES -> {
                        Column(Modifier.weight(1.2f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HudText(time, size = 118.sp, display = true, spacing = 0.em)
                            HudText(date, size = 10.sp, color = tokens.dim, spacing = 0.36.em)
                        }
                        Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) {
                            WideTile("NEXT", info.next?.first ?: "NOTHING TODAY", info.next?.second, Lucide.CALENDAR)
                            WideTile("WEATHER", info.weather?.first ?: "--", info.weather?.second, Lucide.ATMOS)
                            WideTile("CHARGE", info.charge?.let { "$it%" } ?: "--", info.chargeLine, Lucide.BATTERY_CHARGING)
                        }
                    }
                    StandbyLook.DIAL -> {
                        Dial(now, Modifier.fillMaxHeight().aspectRatio(1f))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                                SmallTile("TODAY", "${now.dayOfMonth}", now.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase())
                                SmallTile("WEATHER", info.weather?.first ?: "--", info.weather?.second)
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                                SmallTile("NEXT", info.next?.second?.substringBefore(" ") ?: "--", info.next?.first)
                                SmallTile("CHARGE", info.charge?.let { "$it%" } ?: "--", info.chargeLine)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChargeBar(level: Int, modifier: Modifier) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Box(modifier.height(6.dp).clip(RoundedCornerShape(3.dp)).background(t.line(.14f))) {
        Box(Modifier.fillMaxWidth(level.coerceIn(0, 100) / 100f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(accent))
    }
}

@Composable
private fun WideTile(label: String, value: String, line: String?, icon: String) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth().softPanel(22.dp).padding(horizontal = 14.dp, vertical = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        LitIcon(icon)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            HudText(label, size = 8.sp, color = t.dim, spacing = 0.2.em)
            HudText(value, size = 14.sp, display = true, spacing = 0.04.em)
            line?.let { HudText(it, size = 7.sp, color = t.dim, spacing = 0.16.em) }
        }
    }
}

@Composable
private fun RowScope.SmallTile(label: String, value: String, line: String?) {
    val t = LocalTokens.current
    Column(Modifier.weight(1f).height(118.dp).softPanel(22.dp).padding(14.dp), Arrangement.SpaceBetween) {
        HudText(label, size = 8.sp, color = t.dim, spacing = 0.2.em)
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            HudText(value, size = 22.sp, display = true, spacing = 0.em)
            line?.let { HudText(it, size = 7.sp, color = t.dim, spacing = 0.16.em) }
        }
    }
}

/** An analog dial: sixty ticks, the hour and minute hands, the accent at the middle. */
@Composable
private fun Dial(now: LocalDateTime, modifier: Modifier) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Canvas(modifier.padding(6.dp)) {
        val r = size.minDimension / 2; val c = center
        for (i in 0 until 60) rotate(i * 6f, c) {
            val major = i % 5 == 0
            drawLine(if (major) t.fg else t.fg.copy(alpha = .3f), Offset(c.x, c.y - r), Offset(c.x, c.y - r + if (major) r * .14f else r * .05f), if (major) r * .03f else r * .012f, StrokeCap.Round)
        }
        rotate((now.hour % 12 + now.minute / 60f) * 30f, c) { drawLine(t.fg, c, Offset(c.x, c.y - r * .5f), r * .08f, StrokeCap.Round) }
        rotate(now.minute * 6f + now.second / 10f, c) { drawLine(t.fg, c, Offset(c.x, c.y - r * .74f), r * .05f, StrokeCap.Round) }
        drawCircle(accent, r * .05f, c)
    }
}
