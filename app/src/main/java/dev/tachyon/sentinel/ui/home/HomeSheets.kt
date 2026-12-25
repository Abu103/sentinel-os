package dev.tachyon.sentinel.ui.home

import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.remember
import dev.tachyon.sentinel.data.StyleFace
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import dev.tachyon.sentinel.data.worldZones
import dev.tachyon.sentinel.data.pickFace
import dev.tachyon.sentinel.data.faceOf
import dev.tachyon.sentinel.data.facesFor
import androidx.compose.foundation.layout.Spacer
import dev.tachyon.sentinel.data.pickHomeCard
import dev.tachyon.sentinel.data.cardsOf
import dev.tachyon.sentinel.data.cardsFor
import dev.tachyon.sentinel.data.HomeCard
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.HomeStyle
import dev.tachyon.sentinel.data.HourChart
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.Tile
import dev.tachyon.sentinel.data.Widget
import dev.tachyon.sentinel.data.dayText
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.data.pickHomeSlot
import dev.tachyon.sentinel.data.place
import dev.tachyon.sentinel.data.toggleApp
import dev.tachyon.sentinel.system.readout
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.LitIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.onColor
import dev.tachyon.sentinel.ui.readoutIcon
import dev.tachyon.sentinel.ui.softFill
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The sheets a home style opens over itself: a readout's picks, SIGNAL's charts, and CLASSIC's widgets and apps. */
sealed interface HomeSheet {
    data class Slot(val i: Int) : HomeSheet
    data class Card(val i: Int) : HomeSheet
    data class Face(val home: HomeStyle) : HomeSheet
    data class Widgets(val page: Int, val room: Int) : HomeSheet
    data class Apps(val page: Int, val room: Int) : HomeSheet
}

/** Opens a sheet over the home; [StyledHome] provides it. */
val LocalSheet = staticCompositionLocalOf<(HomeSheet) -> Unit> { {} }

/** The open sheet over the whole screen: a dim scrim that closes it, the panel at the bottom. Back closes it too. */
@Composable
fun BoxScope.HomeSheetHost(kit: HomeKit, sheet: HomeSheet, close: () -> Unit) {
    BackHandler(onBack = close)
    val t = LocalTokens.current
    Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = .62f)).pointerTap(close), Alignment.BottomCenter) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(t.bg).background(softFill()).pointerTap {}
            .navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 18.dp).testTag("homeSheet"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (sheet) {
                is HomeSheet.Slot -> SlotSheet(kit, sheet.i, close)
                is HomeSheet.Card -> CardSheet(kit, sheet.i, close)
                is HomeSheet.Face -> FaceSheet(kit, sheet.home, close)
                is HomeSheet.Widgets -> Column(Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) { WidgetSheet(kit, sheet, close) }
                is HomeSheet.Apps -> AppSheet(kit, sheet, close)
            }
        }
    }
}

/** Swallows taps, or answers them: the scrim closes the sheet, the panel keeps them from reaching it. */
private fun Modifier.pointerTap(onTap: () -> Unit) = pointerInput(Unit) { detectTapGestures { onTap() } }

@Composable
private fun SheetHead(title: String, sub: String, end: (@Composable () -> Unit)? = null) = Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        HudText(title, size = 15.sp, display = true, spacing = 0.05.em, raw = true)
        HudText(sub, size = 7.5.sp, color = LocalTokens.current.dim, spacing = 0.16.em)
    }
    end?.invoke()
}

/** Every readout with what it reads now; the one in the slot is lit. Only POSTER offers the seconds. */
@Composable
private fun ColumnScope.SlotSheet(kit: HomeKit, i: Int, close: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val ctx = LocalContext.current
    val style = kit.s.homeStyle; val now = kit.slot(i)
    val more by produceState(emptyMap<Readout, String>()) { value = withContext(Dispatchers.IO) { Readout.entries.associateWith { readout(it, ctx) } } }
    val picks: List<Readout?> = Readout.entries + if (style == HomeStyle.POSTER) listOf(null) else emptyList()
    SheetHead("${style.name} · SLOT ${i + 1}", "HOLD ANY READOUT TO CHANGE IT")
    LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxWidth().heightIn(max = 400.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(picks, key = { it?.name ?: "SEC" }) { r ->
            val on = r == now
            HudButton({ kit.update { it.pickHomeSlot(style, i, r) }; close() }, Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(t.line(.06f))
                .then(if (on) Modifier.border(1.5.dp, accent, RoundedCornerShape(16.dp)) else Modifier).testTag("pick_${r?.name ?: "SEC"}"), label = r?.name ?: "SEC") {
                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LitIcon(r?.let { readoutIcon(it) } ?: Lucide.TIMER, 26.dp, hot = on)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        HudText(r?.name ?: "SEC", size = 7.sp, color = t.dim, spacing = 0.16.em, raw = true)
                        val v = if (r == null) "SS" else kit.readings[r]?.takeIf { it != "--" } ?: more[r] ?: "--"
                        HudText(v, size = 13.sp, display = true, spacing = 0.02.em, raw = true)
                    }
                }
            }
        }
    }
    if (style != HomeStyle.SENTINEL) HudText("SENTINEL'S OWN STAY IN READOUTS (10)", Modifier.align(Alignment.CenterHorizontally), size = 7.sp, color = t.dim, spacing = 0.16.em)
}

/** Every card this home can hold, the one there lit; with HOUR BY HOUR on it, what the chart shows too. */
@Composable
private fun ColumnScope.CardSheet(kit: HomeKit, i: Int, close: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val style = kit.s.homeStyle; val now = kit.s.cardsOf(style).getOrNull(i)
    SheetHead("${style.name} · CARD ${i + 1}", "HOLD ANY CARD TO CHANGE IT")
    cardsFor(style).chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
            row.forEach { c ->
                val on = c == now
                HudButton({ kit.update { it.pickHomeCard(style, i, c) }; if (c != HomeCard.CHART) close() }, Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(t.line(.06f))
                    .then(if (on) Modifier.border(1.5.dp, accent, RoundedCornerShape(16.dp)) else Modifier).testTag("card_${c.name}"), label = c.title) {
                    Row(Modifier.fillMaxWidth().padding(11.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                        LitIcon(cardIcon(c), 26.dp, hot = on)
                        HudText(c.title, size = 8.sp, spacing = 0.14.em)
                    }
                }
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
    if (now == HomeCard.CHART) {
        HudText("THE CHART SHOWS", Modifier.padding(top = 4.dp), size = 7.5.sp, color = t.dim, spacing = 0.16.em)
        ChartPicks(kit, close)
    }
}

/** [home]'s six clocks as live thumbnails, the one it wears ringed; a tap puts it on. */
@Composable
private fun FaceSheet(kit: HomeKit, home: HomeStyle, close: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val now = kit.s.faceOf(home)
    SheetHead("${home.name} · CLOCK", "HOLD THE CLOCK TO CHANGE IT")
    facesFor(home).chunked(3).forEach { row ->
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
            row.forEach { f ->
                val on = f == now
                HudButton({ kit.update { it.pickFace(f) }; close() }, Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(t.line(.06f))
                    .then(if (on) Modifier.border(1.5.dp, accent, RoundedCornerShape(16.dp)) else Modifier).testTag("face_${f.name}"), label = f.title) {
                    Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Box(Modifier.fillMaxWidth().height(70.dp).clip(RoundedCornerShape(10.dp)).background(if (home == HomeStyle.DECK) deckGround() else t.bg)) {
                            Fit(Modifier.fillMaxSize().padding(6.dp), design = 330.dp) { StyleClock(kit, f) }
                        }
                        HudText(f.title, size = 7.5.sp, spacing = 0.16.em, scroll = false)
                    }
                }
            }
        }
    }
    // TWO ZONES: which city the second clock shows
    if (now == StyleFace.TWO_ZONES) {
        HudText("SECOND CLOCK", Modifier.padding(top = 10.dp), size = 8.sp, color = t.dim, spacing = 0.16.em)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(6.dp)) {
            (listOf("UTC") + kit.s.worldTimes.map { it.zone } + worldZones).distinct().forEach { z ->
                val on = kit.s.secondZone == z
                HudButton({ kit.update { it.copy(secondZone = z) } }, Modifier.height(34.dp).clip(RoundedCornerShape(11.dp)).background(if (on) t.fg else t.line(.06f)).testTag("zone_$z"), label = zoneName(z)) {
                    HudText(zoneName(z), Modifier.padding(horizontal = 12.dp), size = 8.sp, color = if (on) t.bg else t.fg, spacing = 0.14.em, raw = true)
                }
            }
        }
    }
}

/** A card's icon on its sheet. */
fun cardIcon(c: HomeCard) = when (c) {
    HomeCard.WEATHER -> Lucide.CLOUD_SUN; HomeCard.PLAYER -> Lucide.MUSIC; HomeCard.DAY -> Lucide.CALENDAR; HomeCard.CHART -> Lucide.CHART
    HomeCard.SIGNALS -> Lucide.BELL; HomeCard.TIME -> Lucide.CLOCK; HomeCard.ORB -> Lucide.COMPASS; HomeCard.MODE -> Lucide.BRIEFCASE
}

/** The hourly chart's choices, each with today's shape; a tap puts it on the card. */
@Composable
private fun ChartPicks(kit: HomeKit, close: () -> Unit) {
    val t = LocalTokens.current
    HourChart.entries.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
            row.forEach { c ->
                val on = c == kit.s.hourChart; val v = kit.hourly[c]
                HudButton({ kit.update { it.copy(hourChart = c) }; close() }, Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(t.line(.06f))
                    .then(if (on) Modifier.border(1.5.dp, LocalAccent.current, RoundedCornerShape(16.dp)) else Modifier).testTag("chart_${c.name}"), label = c.title) {
                    Column(Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            LitIcon(chartIcon(c), 24.dp, hot = on)
                            HudText(c.title, size = 7.5.sp, spacing = 0.14.em)
                        }
                        Bars(v, Modifier.fillMaxWidth().height(22.dp), gap = 1.5.dp, strong = on)
                        HudText(v?.let { c.dayText(it) } ?: chartMissing(c), size = 7.sp, color = t.dim, spacing = 0.12.em, raw = v != null)
                    }
                }
            }
        }
    }
}

/** A chart's icon on the card and in its sheet. */
fun chartIcon(c: HourChart) = when (c) {
    HourChart.SCREEN -> Lucide.HOURGLASS; HourChart.STEPS -> Lucide.STEPS; HourChart.POWER -> Lucide.BATTERY
    HourChart.SIGNALS -> Lucide.BELL; HourChart.UNLOCKS -> Lucide.LOCK_OPEN; HourChart.TEMP -> Lucide.THERMOMETER
}

/** What a chart needs before it can show anything. */
fun chartMissing(c: HourChart) = when (c) {
    HourChart.SCREEN, HourChart.UNLOCKS -> "NEEDS USAGE ACCESS (20)"
    HourChart.STEPS -> "NEEDS PHYSICAL ACTIVITY (20)"
    HourChart.SIGNALS -> "NEEDS NOTIFICATION ACCESS (20)"
    HourChart.TEMP -> "TURN ATMOS ON FOR THE WEATHER (08)"
    HourChart.POWER -> "FILLS IN AS THE DAY GOES"
}

/** 24 bars scaled to the day's range; an hour with nothing seen (negative) stays empty. [hit] lights one. */
@Composable
fun Bars(values: List<Int>?, modifier: Modifier, gap: androidx.compose.ui.unit.Dp = 3.dp, strong: Boolean = false, hit: Int? = null, floor: Boolean = false) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val seen = values.orEmpty().filter { it >= 0 }
    val lo = if (floor && seen.isNotEmpty()) seen.min() - 2 else 0
    val hi = (seen.maxOrNull() ?: 1).coerceAtLeast(lo + 1)
    Row(modifier, Arrangement.spacedBy(gap)) {
        repeat(24) { h ->
            val v = values?.getOrNull(h) ?: -1
            val k = if (v < 0) 0f else (v - lo).toFloat() / (hi - lo)
            Box(Modifier.weight(1f).fillMaxHeight(), Alignment.BottomCenter) {
                if (v >= 0) Box(Modifier.fillMaxWidth().fillMaxHeight(maxOf(.08f, k)).clip(RoundedCornerShape(2.dp))
                    .background(if (hit == h) accent else t.fg.copy(alpha = if (strong) .3f + k * .5f else .18f + k * .4f)))
            }
        }
    }
}

/** CLASSIC's widgets; a tap puts one at the top of the page (or the next page with room). */
@Composable
private fun WidgetSheet(kit: HomeKit, sheet: HomeSheet.Widgets, close: () -> Unit) {
    val t = LocalTokens.current
    SheetHead("WIDGETS", "SENTINEL'S OWN · RESIZE THEM AFTER")
    Widget.entries.forEach { w ->
        HudButton({ kit.update { it.copy(classicPages = kit.classicPages().place(sheet.page, Tile.of(w).code, sheet.room, first = true)) }; close() },
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(t.line(.06f)).testTag("widget_${w.name}"), label = w.title) {
            Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                LitIcon(widgetIcon(w), 28.dp)
                HudText(w.title, Modifier.weight(1f), size = 9.sp, spacing = 0.16.em)
                HudText("${w.cols} × ${w.rows}", size = 7.5.sp, color = t.dim, spacing = 0.12.em, raw = true)
            }
        }
    }
    // WIDGETS: any Android or app widget, framed in the LOOK
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val providers by androidx.compose.runtime.produceState(emptyList<android.appwidget.AppWidgetProviderInfo>()) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { dev.tachyon.sentinel.system.AppWidgets.providers(ctx) }
    }
    if (providers.isNotEmpty()) HudText("FROM YOUR APPS", Modifier.padding(top = 10.dp), size = 8.sp, color = t.dim, spacing = 0.16.em)
    providers.forEach { info ->
        val app = remember(info) { runCatching { ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(info.provider.packageName, 0)).toString() }.getOrDefault(info.provider.packageName) }
        val (c, r) = dev.tachyon.sentinel.system.AppWidgets.cells(info)
        HudButton({ dev.tachyon.sentinel.system.AppWidgets.pick(ctx, info, sheet.page, sheet.room); close() },
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(t.line(.06f)), label = info.loadLabel(ctx.packageManager)) {
            Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    HudText(info.loadLabel(ctx.packageManager).uppercase(), size = 9.sp, spacing = 0.14.em, raw = true)
                    HudText(app.uppercase(), size = 7.5.sp, color = t.dim, spacing = 0.12.em, raw = true)
                }
                HudText("$c × $r", size = 7.5.sp, color = t.dim, spacing = 0.12.em, raw = true)
            }
        }
    }
}

fun widgetIcon(w: Widget) = when (w) { Widget.CLOCK -> Lucide.CLOCK; Widget.PLAYER -> Lucide.MUSIC; Widget.NEXT -> Lucide.CALENDAR; Widget.POWER -> Lucide.BATTERY; Widget.WEATHER -> Lucide.CLOUD_SUN }

/** Every app; the ones on this page carry a check. A tap puts an app on the page or takes it off. */
@Composable
private fun AppSheet(kit: HomeKit, sheet: HomeSheet.Apps, close: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val pages = kit.classicPages()
    val here = pages.getOrNull(sheet.page).orEmpty().toSet()
    val apps = kit.apps.filter { it.key !in kit.s.hidden && it.key !in kit.s.privateApps }.sortedBy { it.label(kit.s) }
    SheetHead("APPS · PAGE ${sheet.page + 1}", "TAP ONE TO PUT IT HERE, AGAIN TO TAKE IT OFF") {
        HudButton(close, Modifier.height(30.dp).clip(RoundedCornerShape(11.dp)).background(t.fg).testTag("appsDone"), label = "Done") {
            HudText("DONE", Modifier.padding(horizontal = 12.dp), size = 8.sp, color = t.bg, spacing = 0.16.em)
        }
    }
    LazyVerticalGrid(GridCells.Fixed(4), Modifier.fillMaxWidth().heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(apps, key = { it.key }) { a ->
            val on = a.key in here
            HudButton({ kit.update { it.copy(classicPages = kit.classicPages().toggleApp(sheet.page, a.key, sheet.room)) } },
                Modifier.fillMaxWidth().alpha(if (on) 1f else .55f).testTag("addApp_${a.key}"), label = a.label(kit.s)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box {
                        AppIcon(a.key, kit.s, kit.icon, 46.dp)
                        if (on) Box(Modifier.align(Alignment.TopEnd).size(18.dp).clip(CircleShape).background(accent), Alignment.Center) {
                            LineIcon(Icons.CHECK, size = 10.dp, color = onColor(accent), stroke = 3f)
                        }
                    }
                    HudText(a.label(kit.s), size = 7.sp, spacing = 0.1.em, raw = true)
                }
            }
        }
    }
}
