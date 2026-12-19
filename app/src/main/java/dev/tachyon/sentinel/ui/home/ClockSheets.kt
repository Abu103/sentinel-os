package dev.tachyon.sentinel.ui.home

import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.Lucide
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import java.time.YearMonth
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Face
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.monthDates
import dev.tachyon.sentinel.data.calendarsIn
import dev.tachyon.sentinel.data.CalEvent
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.Hatch
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.faces.ClockState
import dev.tachyon.sentinel.ui.faces.FacePreview
import dev.tachyon.sentinel.ui.sheets.Sheet
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import java.time.LocalDate

/** Hold the clock: every face drawn live in a row; a tap wears it. */
@Composable
fun FaceSwitcher(clock: State<ClockState>, s: Settings, onPick: (Face) -> Unit, onClose: () -> Unit) = Sheet(onClose, edge = LocalAccent.current) {
    val t = LocalTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
        HudText("FACES", size = 18.sp, display = true, spacing = 0.06.em)
        Caption("TAP ONE TO WEAR IT · ${Face.entries.size} FACES")
    }
    LazyRow(Modifier.fillMaxWidth().testTag("faceRow"), rememberLazyListState(Face.entries.indexOf(s.face).coerceAtLeast(0)), PaddingValues(horizontal = Gap.Xs), horizontalArrangement = Arrangement.spacedBy(Gap.M)) {
        items(Face.entries) { f ->
            val on = f == s.face
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.S)) {
                HudButton({ onPick(f) }, Modifier.size(132.dp, 150.dp).border(if (on) 2.dp else 1.dp, if (on) t.fg else t.line(.18f)).testTag("face_${f.name}"), label = "${f.name} face") {
                    FacePreview(clock.value, s.copy(face = f), .4f)
                }
                HudText(f.name, size = 10.sp, color = if (on) t.fg else t.dim, spacing = 0.25.em)
            }
        }
    }
}

internal val weekNames = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")
internal fun clock(ms: Long) = java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneId.systemDefault()).toLocalTime().let { "%02d:%02d".format(it.hour, it.minute) }

/**
 * Tap the clock: the month as a grid of day tiles. A day with plans fills in and lists the first two, today is outlined,
 * a tapped day shows its plans below; flip months, switch to a list, keep to one calendar, or go to the clock's settings.
 */
@Composable
fun MonthPeek(
    today: LocalDate, month: YearMonth, events: List<CalEvent>?, onMonth: (Int) -> Unit, onAdd: (LocalDate) -> Unit,
    onClockSettings: () -> Unit, onFull: () -> Unit = {}, onClose: () -> Unit,
) = Sheet(onClose, edge = LocalTokens.current.fg) {
    val t = LocalTokens.current
    var picked by remember(month) { mutableStateOf(if (YearMonth.from(today) == month) today else month.atDay(1)) }
    var list by rememberSaveable { mutableStateOf(false) }
    var only by remember { mutableStateOf<String?>(null) }
    val days = remember(events, only) { events.orEmpty().filter { only == null || it.cal == only }.groupBy { it.date } }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
            HudText("${month.month.name} ${month.year}", size = 16.sp, display = true, spacing = 0.02.em, maxLines = 1)
            Hatch(Modifier.size(64.dp, 5.dp))
        }
        Tool(Lucide.PREV, "Previous month") { onMonth(-1) }
        Tool(Lucide.NEXT, "Next month", Modifier.testTag("nextMonth")) { onMonth(1) }
        Tool(if (list) Lucide.GRID else Lucide.LIST, if (list) "Show the grid" else "Show a list", Modifier.testTag("monthView")) { list = !list }
        Tool(Lucide.MAXIMIZE, "Full page", Modifier.testTag("monthFull"), lit = true, onClick = onFull)
    }
    Column(Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()).testTag("monthPeek"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (list) MonthList(month, today, days)
        else {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) { weekNames.forEach { Caption(it.take(1), Modifier.weight(1f), color = t.mute) } }
            monthDates(month).chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
                    week.forEach { d -> DayTile(d, YearMonth.from(d) == month, today, d == picked, days[d].orEmpty(), Modifier.weight(1f)) { picked = d } }
                }
            }
            DayPlans(picked, days[picked].orEmpty()) { onAdd(picked) }
        }
    }
    if (events == null) Caption("PLANS NEED CALENDAR ACCESS (19)", color = t.mute)
    else {
        val cals = remember(events, month) { calendarsIn(events, month) }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(Gap.Xs)) {
            CalChip("ALL", null, cals.sumOf { it.third }, only == null) { only = null }
            cals.forEach { (name, color, n) -> CalChip(name, Color(color), n, only == name) { only = if (only == name) null else name } }
        }
    }
    HudButton(onClockSettings, Modifier.fillMaxWidth().height(44.dp).border(1.dp, t.line(.3f)).testTag("clockSettings")) { HudText("CLOCK SETTINGS ›", size = 10.sp, spacing = 0.2.em) }
}

/** A day as a tile: its number, the first two plans with their calendar's color, and how many more. */
@Composable
internal fun DayTile(d: LocalDate, inMonth: Boolean, today: LocalDate, picked: Boolean, plans: List<CalEvent>, modifier: Modifier, onPick: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val shape = RoundedCornerShape(10.dp)
    val busy = inMonth && plans.isNotEmpty(); val now = d == today
    Column(
        modifier.aspectRatio(.76f).alpha(when { !inMonth -> .22f; d.isBefore(today) -> .5f; else -> 1f })
            .then(if (picked && inMonth) Modifier.border(2.dp, accent, RoundedCornerShape(12.dp)).padding(2.dp) else Modifier)
            .clip(shape).background(if (busy) t.fg.copy(alpha = .1f) else t.fg.copy(alpha = .03f))
            .border(if (now) 2.5.dp else if (busy) 2.dp else 1.dp, if (now) t.fg else if (busy) t.fg.copy(alpha = .3f) else t.line(.12f), shape)
            .clickable(enabled = inMonth, onClickLabel = "Plans on ${d.dayOfMonth}", onClick = onPick).padding(horizontal = 4.dp, vertical = 5.dp)
            .testTag("day_${d}"),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        HudText("${d.dayOfMonth}", size = 11.sp, display = true, spacing = 0.em)
        if (inMonth) {
            plans.take(2).forEach { p ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(Modifier.size(2.dp, 7.dp).background(Color(p.color)))
                    HudText(p.title, size = 6.sp, spacing = 0.em, maxLines = 1)
                }
            }
            if (plans.size > 2) HudText("+${plans.size - 2}", size = 6.sp, color = t.mute, spacing = 0.em)
        }
    }
}

/** One plan as a line: its time, its calendar's color and its title. */
@Composable
private fun PlanRow(p: CalEvent) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
    Caption(if (p.allDay) "ALL DAY" else clock(p.begin), Modifier.width(52.dp))
    Box(Modifier.size(3.dp, 16.dp).background(Color(p.color), RoundedCornerShape(2.dp)))
    HudText(p.title, Modifier.weight(1f), size = 12.sp, spacing = 0.02.em, maxLines = 1)
}

/** The picked day's plans under the grid, and a way to add one. */
@Composable
private fun DayPlans(d: LocalDate, plans: List<CalEvent>, onAdd: () -> Unit) {
    val t = LocalTokens.current
    Column(Modifier.fillMaxWidth().padding(top = Gap.S).testTag("dayPlans"), verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(t.line(.15f)))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            HudText("${weekNames[d.dayOfWeek.value - 1]} ${d.dayOfMonth} ${d.month.name.take(3)}", size = 13.sp, display = true, spacing = 0.02.em)
            Caption(if (plans.isEmpty()) "NOTHING PLANNED" else "${plans.size} PLAN${if (plans.size > 1) "S" else ""}")
        }
        plans.forEach { PlanRow(it) }
        HudButton(onAdd, Modifier.height(36.dp).border(1.dp, t.line(.3f), RoundedCornerShape(10.dp)).testTag("addPlan"), label = "Add a plan") {
            Row(Modifier.padding(horizontal = Gap.M), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
                LineIcon(Lucide.PLUS, size = 14.dp, stroke = 2f, round = true); HudText("ADD IN CALENDAR", size = 10.sp, spacing = 0.15.em)
            }
        }
    }
}

/** The list view: only the days with plans, in order. */
@Composable
private fun MonthList(month: YearMonth, today: LocalDate, days: Map<LocalDate, List<CalEvent>>) {
    val t = LocalTokens.current
    val shown = days.filterKeys { YearMonth.from(it) == month }.toSortedMap()
    if (shown.isEmpty()) Caption("NOTHING THIS MONTH", Modifier.padding(vertical = Gap.L), color = t.mute)
    shown.forEach { (d, plans) ->
        Row(Modifier.fillMaxWidth().padding(vertical = Gap.S), Arrangement.spacedBy(Gap.M)) {
            Column(Modifier.width(44.dp)) {
                HudText("${d.dayOfMonth}", size = 18.sp, display = true, spacing = 0.em, color = if (d == today) LocalAccent.current else t.fg)
                Caption(weekNames[d.dayOfWeek.value - 1])
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Gap.S)) { plans.forEach { PlanRow(it) } }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(t.line(.1f)))
    }
}

@Composable
internal fun Tool(path: String, label: String, modifier: Modifier = Modifier, lit: Boolean = false, onClick: () -> Unit) {
    val t = LocalTokens.current; val shape = RoundedCornerShape(11.dp)
    HudButton(onClick, modifier.size(36.dp).then(if (lit) Modifier.background(t.fg, shape) else Modifier.border(1.dp, t.line(.2f), shape)), label = label) {
        LineIcon(path, size = 15.dp, stroke = 2f, round = true, color = if (lit) t.bg else t.fg)
    }
}

/** A calendar to keep to, with how many plans it has this month. */
@Composable
internal fun CalChip(name: String, color: Color?, count: Int, on: Boolean, onClick: () -> Unit) {
    val t = LocalTokens.current
    HudButton(onClick, Modifier.height(30.dp).then(if (on) Modifier.border(1.5.dp, t.fg, CircleShape) else Modifier).background(if (on) t.fg.copy(alpha = .1f) else Color.Transparent, CircleShape)
        .testTag("cal_$name"), label = "$name, $count plans") {
        Row(Modifier.padding(horizontal = Gap.M), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            color?.let { Box(Modifier.size(7.dp).background(it, CircleShape)) }
            HudText(name, size = 10.sp, color = if (on) t.fg else t.mute, spacing = 0.1.em)
            HudText("$count", Modifier.background(t.line(.15f), CircleShape).padding(horizontal = 5.dp), size = 9.sp, spacing = 0.em)
        }
    }
}
