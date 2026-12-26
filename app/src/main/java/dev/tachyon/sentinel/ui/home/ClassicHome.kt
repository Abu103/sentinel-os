package dev.tachyon.sentinel.ui.home

import dev.tachyon.sentinel.data.place
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import dev.tachyon.sentinel.data.HomeStyle
import dev.tachyon.sentinel.data.faceOf
import dev.tachyon.sentinel.data.StyleFace
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.MediaAction
import dev.tachyon.sentinel.data.Pages
import dev.tachyon.sentinel.data.Tile
import dev.tachyon.sentinel.data.Widget
import dev.tachyon.sentinel.data.defaultPages
import dev.tachyon.sentinel.data.mostUsed
import dev.tachyon.sentinel.data.resize
import dev.tachyon.sentinel.data.shown
import dev.tachyon.sentinel.data.swap
import dev.tachyon.sentinel.data.takeOff
import dev.tachyon.sentinel.system.clockOf
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.LitIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.onColor
import dev.tachyon.sentinel.ui.readoutIcon
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlin.math.roundToInt

/** CLASSIC's pages as they stand: what was made in edit mode, or before any edit the favorites and most used around the widgets. */
fun HomeKit.classicPages(): Pages {
    val keys = apps.filter { it.key !in s.hidden && it.key !in s.privateApps }.map { it.key }.toSet()
    return s.classicPages.ifEmpty {
        val docked = dock.map { it.key }.toSet()
        defaultPages((s.favs.filter { it in keys } + mostUsed(apps, s, uses, 28).map { it.key }).distinct().filter { it !in docked }.take(20))
    }.shown(keys)
}

private val CellGap = 10.dp

/**
 * Widgets and apps on pages you swipe. Hold an empty spot to edit, like on Android: − takes a spot off, a tap on two swaps them,
 * a widget's corner drags to resize it, and the bar adds widgets and apps. A double tap still reaches GESTURES.
 */
@Composable
fun ColumnScope.ClassicHome(kit: HomeKit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val open = LocalSheet.current
    var editing by rememberSaveable { mutableStateOf(false) }
    var picked by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val pages = kit.classicPages()
    fun save(p: Pages) = kit.update { it.copy(classicPages = p) }
    // WIDGETS: Android widgets are hosted while CLASSIC shows; a picked one is bound, set up and placed here
    val ctx = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.DisposableEffect(Unit) {
        val host = dev.tachyon.sentinel.system.AppWidgets.host(ctx); runCatching { host.startListening() }
        onDispose { runCatching { host.stopListening() } }
    }
    dev.tachyon.sentinel.system.WidgetBinder { page, room, code -> kit.update { it.copy(classicPages = kit.classicPages().place(page, code, room, first = true)) } }
    BackHandler(editing) { editing = false; picked = null }
    HudLine(kit)
    val pager = rememberPagerState { pages.size }
    var room by remember { mutableStateOf(6) }
    BoxWithConstraints(Modifier.weight(1f).padding(top = 12.dp)) {
        // how many rows a page holds, from the rows outside edit mode, so editing never changes what fits
        val fits = ((maxHeight - 4.dp + CellGap) / (76.dp + CellGap)).toInt().coerceAtLeast(2)
        SideEffect { room = fits }
        HorizontalPager(pager, Modifier.fillMaxSize().testTag("classicPages")) { p ->
            Box(Modifier.fillMaxSize().pointerInput(editing) {
                detectTapGestures(onDoubleTap = { if (!editing) kit.act(Gesture.DOUBLE_TAP) }, onLongPress = { editing = true; picked = null }, onTap = { picked = null })
            }.padding(horizontal = if (editing) 22.dp else 2.dp, vertical = if (editing) 14.dp else 2.dp).then(if (editing) Modifier.dashed(t.fg.copy(alpha = .24f)) else Modifier)) {
                PageGrid(kit, pages, p, if (editing) 66.dp else 76.dp, editing, picked, room,
                    onPick = { at -> picked = when (val was = picked) { null -> at; at -> null; else -> { save(pages.swap(was, at)); null } } },
                    onRemove = { i -> Tile.parse(pages[p][i])?.hosted?.let { dev.tachyon.sentinel.system.AppWidgets.remove(ctx, it) }; save(pages.takeOff(p, i)); picked = null },
                    onResize = { i, c, r -> save(pages.resize(p, i, c, r, room)) })
            }
        }
    }
    Row(Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp), Arrangement.spacedBy(6.dp)) {
        repeat(pages.size) { i -> Box(Modifier.size(if (pager.currentPage == i) 16.dp else 6.dp, 6.dp).clip(CircleShape).background(if (pager.currentPage == i) t.fg else t.line(.22f))) }
    }
    if (!editing) return HomeFoot(kit)
    Row(Modifier.fillMaxWidth().padding(top = 10.dp, start = 4.dp, end = 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        HudText(if (picked != null) "NOW TAP WHERE IT GOES" else "TAP TWO TO SWAP · DRAG A CORNER TO RESIZE", Modifier.weight(1f), size = 7.sp, color = t.dim, spacing = 0.14.em, maxLines = 2)
        HudButton({ editing = false; picked = null }, Modifier.height(30.dp).clip(RoundedCornerShape(11.dp)).background(accent).testTag("editDone"), label = "Done") {
            HudText("DONE", Modifier.padding(horizontal = 12.dp), size = 8.sp, color = onColor(accent), spacing = 0.16.em)
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp), Arrangement.spacedBy(6.dp)) {
        val bar: List<Triple<String, String, () -> Unit>> = listOf(Triple(Lucide.IMAGE, "WALLPAPER", { kit.config("WALLPAPER") }), Triple(Lucide.GRID, "WIDGETS", { open(HomeSheet.Widgets(pager.currentPage, room)) }),
            Triple(Lucide.PLUS, "APPS", { open(HomeSheet.Apps(pager.currentPage, room)) }), Triple(Lucide.SYSTEM, "SETTINGS", { kit.config(null) }))
        bar.forEach { (icon, name, go) ->
            HudButton(go, Modifier.weight(1f).softPanel(16.dp).testTag("edit_$name"), label = name) {
                Column(Modifier.padding(vertical = 13.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LineIcon(icon, size = 17.dp, stroke = 2f)
                    HudText(name, size = 7.sp, spacing = 0.14.em)
                }
            }
        }
    }
}

/** A dashed rounded outline around the page while editing. */
private fun Modifier.dashed(color: androidx.compose.ui.graphics.Color) = drawBehind {
    val w = 1.5.dp.toPx(); val out = 9.dp.toPx()
    drawRoundRect(color, androidx.compose.ui.geometry.Offset(-out, -out), androidx.compose.ui.geometry.Size(size.width + out * 2, size.height + out * 2), CornerRadius(24.dp.toPx()),
        style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))))
}

/**
 * One page: its spots packed four across, each in the first gap it fits. While editing each spot gets −, a tap picks it to swap,
 * and a widget's corner grip resizes it: the drag is followed here, on the page, so the grip moving under the finger can't throw it.
 */
@Composable
private fun PageGrid(
    kit: HomeKit, pages: Pages, p: Int, rowH: Dp, editing: Boolean, picked: Pair<Int, Int>?, room: Int,
    onPick: (Pair<Int, Int>) -> Unit, onRemove: (Int) -> Unit, onResize: (Int, Int, Int) -> Unit,
) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val density = LocalDensity.current; val open = LocalSheet.current
    var ghost by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) }
    val spots = pages.getOrNull(p).orEmpty().mapIndexedNotNull { i, code -> Tile.parse(code)?.let { i to it } }
        .map { (i, tile) -> i to (ghost?.takeIf { it.first == i }?.let { tile.copy(cols = it.second, rows = it.third) } ?: tile) }
    val at = dev.tachyon.sentinel.data.pack(spots.map { it.second })
    val cw = (maxWidth - CellGap * 3) / 4
    val grips = with(density) {
        spots.zip(at).filter { (s, _) -> s.second.sized }.map { (s, rc) ->
            val (i, tile) = s
            val right = (cw + CellGap) * rc.second + cw * tile.cols + CellGap * (tile.cols - 1); val bottom = (rowH + CellGap) * rc.first + rowH * tile.rows + CellGap * (tile.rows - 1)
            Rect(right.toPx() - 30.dp.toPx(), bottom.toPx() - 30.dp.toPx(), right.toPx() + 14.dp.toPx(), bottom.toPx() + 14.dp.toPx()) to (i to tile)
        }
    }
    val grip by rememberUpdatedState(grips)
    val cell = with(density) { (cw + CellGap).toPx() to (rowH + CellGap).toPx() }
    Box(Modifier.fillMaxSize().pointerInput(editing, room, cell) {
        if (!editing) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val (i, tile) = grip.firstOrNull { it.first.contains(down.position) }?.second ?: return@awaitEachGesture
            down.consume()
            drag(down.id) { ch ->
                val d = ch.position - down.position
                ghost = Triple(i, (tile.cols + (d.x / cell.first).roundToInt()).coerceIn(2, 4), (tile.rows + (d.y / cell.second).roundToInt()).coerceIn(1, room))
                ch.consume()
            }
            ghost?.let { onResize(it.first, it.second, it.third) }
            ghost = null
        }
    }) {
        spots.zip(at).forEach { (spot, rc) ->
            val (i, tile) = spot
            if (rc.first + tile.rows > room) return@forEach
            key(p, i) {
                Box(Modifier.offset((cw + CellGap) * rc.second, (rowH + CellGap) * rc.first).size(cw * tile.cols + CellGap * (tile.cols - 1), rowH * tile.rows + CellGap * (tile.rows - 1))
                    .then(if (picked == p to i) Modifier.border(2.dp, accent, RoundedCornerShape(20.dp)) else Modifier)) {
                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)), Alignment.Center) { TileBody(kit, tile, editing) }
                    if (editing) {
                        Box(Modifier.fillMaxSize().pointerInput(p, i) { detectTapGestures { onPick(p to i) } }.testTag("spot_${p}_$i"))
                        HudButton({ onRemove(i) }, Modifier.align(Alignment.TopStart).offset((-10).dp, (-10).dp), label = "Take it off") {
                            Box(Modifier.size(24.dp).clip(CircleShape).background(t.fg), Alignment.Center) { LineIcon(Lucide.MINUS, size = 13.dp, color = t.bg, stroke = 2.5f) }
                        }
                        if (tile.widget == Widget.CLOCK) HudButton({ open(HomeSheet.Face(HomeStyle.CLASSIC)) }, Modifier.align(Alignment.TopEnd).padding(8.dp).testTag("clockFace"), label = "Change the clock face") {
                            Box(Modifier.clip(RoundedCornerShape(10.dp)).background(accent).padding(horizontal = 10.dp, vertical = 6.dp)) { HudText("FACE", size = 8.sp, color = onColor(accent), spacing = 0.16.em) }
                        }
                        if (tile.sized) Box(Modifier.align(Alignment.BottomEnd).offset(7.dp, 7.dp).size(26.dp).clip(CircleShape).background(accent).testTag("grip_$i"), Alignment.Center) {
                            LineIcon(Lucide.RESIZE, size = 13.dp, color = onColor(accent), stroke = 2.5f)
                        }
                        if (ghost?.first == i) Box(Modifier.align(Alignment.Center).clip(RoundedCornerShape(10.dp)).background(accent).padding(horizontal = 10.dp, vertical = 6.dp)) {
                            HudText("${tile.cols} × ${tile.rows}", size = 8.sp, color = onColor(accent), spacing = 0.12.em, raw = true)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TileBody(kit: HomeKit, tile: Tile, editing: Boolean) {
    val app = tile.app?.let(kit::app)
    if (tile.hosted != null) return HostedWidget(tile.hosted)
    when (tile.widget) {
        null -> if (app != null) AppCell(kit, app, kit.s.iconSize.dp.dp)
        Widget.CLOCK -> ClockWidget(kit, tile.cols, tile.rows)
        Widget.PLAYER -> PlayerWidget(kit, tile.cols, tile.rows)
        Widget.NEXT -> NextWidget(kit, tile.rows)
        Widget.POWER -> PowerWidget(kit, tile.rows)
        Widget.WEATHER -> WeatherWidget(kit, tile.cols, tile.rows)
    }
}

/** The CLASSIC clock face, shrunk to the widget's size, with two readouts under it when there's room (hold one to change it). EDIT's FACE picks the face. */
@Composable
private fun ClockWidget(kit: HomeKit, cols: Int, rows: Int) {
    val t = LocalTokens.current; val open = LocalSheet.current
    Column(Modifier.fillMaxSize().softPanel(22.dp).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Fit(Modifier.fillMaxWidth().weight(1f).clickable(remember { MutableInteractionSource() }, null, onClickLabel = "The clock") { kit.tapClock() }) {
            StyleClock(kit, kit.s.faceOf(HomeStyle.CLASSIC) ?: StyleFace.STACKED)
        }
        if (cols < 4 || rows < 2) return@Column
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            val r0 = kit.slot(0)
            HudButton({ r0?.let(kit.tapReadout) }, label = r0?.name ?: "Readout", onLongClick = { open(HomeSheet.Slot(0)) }) { Chip("${kit.value(r0)} ${r0?.name ?: ""}".trim(), r0?.let { readoutIcon(it) }) }
            val r = kit.slot(1)
            HudButton({ r?.let(kit.tapReadout) }, label = r?.name ?: "Readout", onLongClick = { open(HomeSheet.Slot(1)) }) { Chip("${r?.name ?: ""} ${kit.value(r)}".trim(), r?.let { readoutIcon(it) }) }
        }
    }
}

/**
 * The player at any size: one row is the cover, the song (when there's width) and play; taller, the cover grows, the song sits
 * under it with how far in it is, and the controls fill the bottom.
 */
@Composable
private fun PlayerWidget(kit: HomeKit, cols: Int, rows: Int) {
    val t = LocalTokens.current; val track = kit.track
    if (track == null) return Row(Modifier.fillMaxSize().softPanel(20.dp).padding(horizontal = 12.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        LitIcon(Lucide.MUSIC, 30.dp)
        HudText("NOTHING PLAYING", size = 8.sp, color = t.dim, spacing = 0.14.em, maxLines = 2)
    }
    HudButton(kit.player, Modifier.fillMaxSize().softPanel(20.dp), label = "Open the player") {
        if (rows == 1) Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            TrackCover(track, 44.dp)
            if (cols >= 3) Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                HudText(track.title, size = 10.sp, display = true, spacing = 0.em, raw = true)
                HudText(track.artist.uppercase(), size = 7.sp, color = t.dim, spacing = 0.14.em, raw = true)
            } else Spacer(Modifier.weight(1f))
            PlayButton(kit, track.playing, 40.dp)
        } else Column(Modifier.fillMaxSize().padding(14.dp), Arrangement.SpaceBetween) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                TrackCover(track, if (cols >= 3) 72.dp else 56.dp)
                if (cols >= 3) Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    HudText(if (track.playing) "NOW PLAYING" else "PAUSED", size = 7.sp, color = t.dim, spacing = 0.14.em)
                    HudText(track.title, size = 13.sp, display = true, spacing = 0.em, maxLines = 2, raw = true)
                    HudText(track.artist.uppercase(), size = 7.sp, color = t.dim, spacing = 0.14.em, raw = true)
                }
            }
            if (cols < 3) Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                HudText(track.title, size = 10.sp, display = true, spacing = 0.em, maxLines = 2, raw = true)
                HudText(track.artist.uppercase(), size = 7.sp, color = t.dim, spacing = 0.14.em, raw = true)
            }
            val k = if (track.duration > 0) (track.position.toFloat() / track.duration).coerceIn(0f, 1f) else 0f
            Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(t.line(.14f))) { Box(Modifier.fillMaxWidth(k).fillMaxHeight().background(t.fg)) }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
                HudButton({ kit.media(MediaAction.PREV) }, label = "Previous") { LineIcon(Icons.PREV, size = 18.dp, stroke = 2f) }
                PlayButton(kit, track.playing, 44.dp)
                HudButton({ kit.media(MediaAction.NEXT) }, label = "Next") { LineIcon(Icons.NEXT, size = 18.dp, stroke = 2f) }
            }
        }
    }
}

/** What's next: one row shows the first; taller shows as many as fit, the first in the accent. */
@Composable
private fun NextWidget(kit: HomeKit, rows: Int) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val now = System.currentTimeMillis()
    val shown = kit.plans.orEmpty().filter { it.at >= now }.map { clockOf(it.at) to it.title }.ifEmpty { listOfNotNull(kit.next?.let { clockOf(it.begin) to it.title }) }
    if (rows == 1) return Row(Modifier.fillMaxSize().softPanel(20.dp).padding(horizontal = 12.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        LitIcon(Lucide.CALENDAR, 26.dp)
        val first = shown.firstOrNull()
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            HudText(first?.first ?: "NOTHING NEXT", size = 9.sp, color = if (first != null) accent else t.dim, spacing = 0.12.em, raw = first != null)
            first?.let { HudText(it.second.uppercase(), size = 8.sp, spacing = 0.1.em, maxLines = 1, raw = true, scroll = false) }
        }
    }
    Column(Modifier.fillMaxSize().softPanel(22.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LitIcon(Lucide.CALENDAR, 26.dp)
        if (shown.isEmpty()) HudText("NOTHING NEXT", size = 8.sp, color = t.dim, spacing = 0.14.em)
        shown.take(rows * 2 - 1).forEachIndexed { i, (at, title) ->
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                HudText(at, size = 9.sp, color = if (i == 0) accent else t.dim, spacing = 0.12.em, raw = true)
                HudText(title.uppercase(), size = 9.sp, spacing = 0.1.em, maxLines = 2, raw = true)
            }
        }
    }
}

/** Power: the level and a bar; taller, the level gets big. */
@Composable
private fun PowerWidget(kit: HomeKit, rows: Int) {
    val t = LocalTokens.current; val level = kit.power?.level ?: 0
    Column(Modifier.fillMaxSize().softPanel(22.dp).padding(14.dp), if (rows > 1) Arrangement.SpaceBetween else Arrangement.Center, Alignment.Start) {
        if (rows > 1) {
            LitIcon(Lucide.BATTERY, 26.dp)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HudText(kit.pwr, size = 34.sp, display = true, spacing = 0.em, raw = true)
                HudText(if (kit.power?.charging == true) "CHARGING" else "PWR", size = 7.5.sp, color = t.dim, spacing = 0.16.em)
            }
        } else Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            HudText(if (kit.power?.charging == true) "CHARGING" else "PWR", size = 7.5.sp, color = t.dim, spacing = 0.16.em)
            HudText(kit.pwr, size = 15.sp, display = true, spacing = 0.02.em, raw = true)
        }
        Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(6.dp).clip(CircleShape).background(t.line(.12f))) {
            Box(Modifier.fillMaxWidth(level / 100f).fillMaxHeight().clip(CircleShape).background(LocalAccent.current))
        }
    }
}

/** The weather: one row is now; taller, the temperature gets big and the next hours show under it. */
@Composable
private fun WeatherWidget(kit: HomeKit, cols: Int, rows: Int) {
    val t = LocalTokens.current; val wx = kit.atmos?.weather
    HudButton(kit.tapWeather, Modifier.fillMaxSize().softPanel(22.dp), label = "The weather") {
        if (rows == 1 || wx == null) Row(Modifier.fillMaxSize().padding(14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            LitIcon(Lucide.CLOUD_SUN, 26.dp)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                HudText(kit.temp, size = 15.sp, display = true, spacing = 0.02.em, raw = true)
                HudText(wx?.cond ?: "NO WEATHER", size = 7.sp, color = t.dim, spacing = 0.14.em)
            }
        } else Column(Modifier.fillMaxSize().padding(14.dp), Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Top) {
                LitIcon(Lucide.CLOUD_SUN, 26.dp)
                HudText("H${wx.hi} L${wx.lo}", size = 7.5.sp, color = t.dim, spacing = 0.12.em, raw = true)
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                HudText("${wx.temp}°", size = 34.sp, display = true, spacing = 0.em, raw = true)
                HudText(wx.cond, size = 7.5.sp, color = t.dim, spacing = 0.14.em)
            }
            // the next hours, as many as the width holds
            val hour = java.time.LocalTime.now().hour
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                wx.hourTemps.withIndex().drop(hour + 1).take(cols * 2).forEach { (h, v) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        HudText("$v°", size = 8.sp, spacing = 0.04.em, raw = true)
                        HudText("%02d".format(h), size = 7.sp, color = t.dim, spacing = 0.04.em, raw = true)
                    }
                }
            }
        }
    }
}

/** An Android widget on CLASSIC, inside the LOOK's own frame; Material You widgets take the palette. */
@Composable
private fun HostedWidget(id: Int) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val ctx = androidx.compose.ui.platform.LocalContext.current
    Box(Modifier.fillMaxSize().softPanel(20.dp).padding(4.dp)) {
        androidx.compose.ui.viewinterop.AndroidView({ c ->
            dev.tachyon.sentinel.system.AppWidgets.view(c, id, accent.toArgb(), t.fg.toArgb(), t.bg.toArgb()) ?: android.widget.FrameLayout(c)
        }, Modifier.fillMaxSize())
    }
}
