package dev.tachyon.sentinel.ui.home

import dev.tachyon.sentinel.ui.theme.Feel
import dev.tachyon.sentinel.data.Lingo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.CalEvent
import dev.tachyon.sentinel.data.calendarsIn
import dev.tachyon.sentinel.data.monthDates
import dev.tachyon.sentinel.data.nowIndex
import dev.tachyon.sentinel.data.planTime
import dev.tachyon.sentinel.ui.Hatch
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** What the month's full page shows: one day's plans, the grid, or every plan of the month. */
enum class MonthView { DAY, MONTH, LIST }

/**
 * The month peek grown to the whole screen: a strip of the month's dates with the picked one raised, its plans as
 * cards (time, title, place, a disc in the calendar's colour) and a NOW line, a floating bar for TODAY, MONTH and LIST,
 * and a button to add a plan. Collapse or back returns to the peek.
 */
@Composable
fun MonthPage(today: LocalDate, month: YearMonth, events: List<CalEvent>?, onMonth: (Int) -> Unit, onAdd: (LocalDate) -> Unit, onCollapse: () -> Unit) {
    val t = LocalTokens.current; val motion = LocalMotion.current
    BackHandler(onBack = onCollapse)
    var view by rememberSaveable { mutableStateOf(MonthView.DAY) }
    var picked by remember(month) { mutableStateOf(if (YearMonth.from(today) == month) today else month.atDay(1)) }
    var only by remember { mutableStateOf<String?>(null) }
    val days = remember(events, only) { events.orEmpty().filter { only == null || it.cal == only }.groupBy { it.date } }
    val grow = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, tween(Feel.ms(420), easing = CubicBezierEasing(.32f, .72f, 0f, 1f))) }
    val panel = lerp(t.bg, t.fg, .04f)
    Column(
        Modifier.fillMaxSize().graphicsLayer { alpha = grow.value; translationY = (1f - grow.value) * size.height * .12f }
            // eats taps so home underneath stays still; pointerInput adds no semantics, so the plans stay findable
            .background(panel).pointerInput(Unit) { detectTapGestures {} }.statusBarsPadding().navigationBarsPadding().testTag("monthPage"),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = Gap.L, end = Gap.L, top = Gap.L, bottom = Gap.M), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                HudText("${month.month.name} ${month.year}", size = 19.sp, display = true, spacing = 0.02.em, maxLines = 1)
                Hatch(Modifier.size(64.dp, 5.dp))
            }
            Tool(Lucide.PREV, "Previous month") { onMonth(-1) }
            Tool(Lucide.NEXT, "Next month") { onMonth(1) }
            Tool(Lucide.MINIMIZE, "Back to the peek", Modifier.testTag("monthCollapse"), lit = true, onClick = onCollapse)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (view) {
                MonthView.DAY -> DayView(month, today, picked, days) { picked = it }
                MonthView.MONTH -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Gap.M), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) { weekNames.forEach { HudText(Lingo.tr(it).take(1), Modifier.weight(1f), size = 9.sp, color = t.mute, spacing = 0.2.em) } }
                    monthDates(month).chunked(7).forEach { week ->
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
                            week.forEach { d -> DayTile(d, YearMonth.from(d) == month, today, d == picked, days[d].orEmpty(), Modifier.weight(1f)) { picked = d; view = MonthView.DAY } }
                        }
                    }
                }
                MonthView.LIST -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Gap.L).testTag("monthList")) {
                    val shown = days.filterKeys { YearMonth.from(it) == month }.toSortedMap()
                    if (shown.isEmpty()) HudText("NOTHING THIS MONTH", Modifier.padding(vertical = Gap.Xl), size = 10.sp, color = t.mute, spacing = 0.24.em)
                    shown.forEach { (d, plans) ->
                        Row(Modifier.padding(top = Gap.L, bottom = Gap.S), Arrangement.spacedBy(Gap.S), Alignment.Bottom) {
                            HudText("${d.dayOfMonth}", size = 18.sp, display = true, spacing = 0.em, color = if (d == today) LocalAccent.current else t.fg)
                            HudText(weekNames[d.dayOfWeek.value - 1] + if (d == today) " · TODAY" else "", size = 9.sp, color = t.dim, spacing = 0.22.em)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) { plans.forEach { PlanCard(it, false) } }
                    }
                }
            }
        }
        if (events == null) HudText("PLANS NEED CALENDAR ACCESS (20)", Modifier.padding(horizontal = Gap.L), size = 9.sp, color = t.mute, spacing = 0.2.em)
        else {
            val cals = remember(events, month) { calendarsIn(events, month) }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Gap.M, vertical = Gap.S), Arrangement.spacedBy(Gap.Xs)) {
                CalChip("ALL", null, cals.sumOf { it.third }, only == null) { only = null }
                cals.forEach { (name, color, n) -> CalChip(name, Color(color), n, only == name) { only = if (only == name) null else name } }
            }
        }
        Bar(view, picked == today, Modifier.padding(start = Gap.M, end = Gap.M, bottom = Gap.M), onAdd = { onAdd(picked) }) { v ->
            if (v == null) { // TODAY: back to today's month and day
                ChronoUnit.MONTHS.between(month, YearMonth.from(today)).toInt().takeIf { it != 0 }?.let(onMonth)
                picked = today; view = MonthView.DAY
            } else view = v
        }
    }
}

/** The strip of the month's dates, the picked one raised, then that day's plans as cards with the NOW line on today. */
@Composable
private fun DayView(month: YearMonth, today: LocalDate, picked: LocalDate, days: Map<LocalDate, List<CalEvent>>, onPick: (LocalDate) -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val dates = remember(month) { (1..month.lengthOfMonth()).map(month::atDay) }
    val strip = rememberLazyListState((picked.dayOfMonth - 3).coerceAtLeast(0))
    LaunchedEffect(picked) { strip.animateScrollToItem((picked.dayOfMonth - 3).coerceAtLeast(0)) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        LazyRow(Modifier.fillMaxWidth().testTag("dateStrip"), strip, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Gap.M), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            items(dates) { d ->
                val on = d == picked
                HudButton({ onPick(d) }, Modifier.width(62.dp).height(80.dp).padding(vertical = 4.dp).offset(y = if (on) (-2).dp else 0.dp)
                    // the picked day is filled with the ink so it stands out even on pure black; today keeps a thin ring
                    .then(when { on -> Modifier.shadow(10.dp, RoundedCornerShape(20.dp)).background(t.fg, RoundedCornerShape(20.dp))
                        d == today -> Modifier.border(1.dp, t.line(.3f), RoundedCornerShape(20.dp)); else -> Modifier }).testTag("date_$d"),
                    label = "${weekNames[d.dayOfWeek.value - 1]} ${d.dayOfMonth}") {
                    Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                        HudText(weekNames[d.dayOfWeek.value - 1], size = 8.sp, color = if (on) t.bg.copy(alpha = .7f) else t.mute, spacing = 0.18.em)
                        HudText("${d.dayOfMonth}", Modifier.padding(top = 5.dp), size = 15.sp, display = true, spacing = 0.em, color = if (on) t.bg else if (d == today) t.fg else t.dim)
                        Box(Modifier.padding(top = 5.dp).size(5.dp).alpha(if (days[d].isNullOrEmpty()) 0f else 1f).background(accent, CircleShape))
                    }
                }
            }
        }
        val plans = days[picked].orEmpty(); val isToday = picked == today
        HudText((if (isToday) "TODAY · " else "") + if (plans.isEmpty()) "NOTHING PLANNED" else "${plans.size} PLAN${if (plans.size > 1) "S" else ""}",
            Modifier.padding(start = Gap.L, top = Gap.M, bottom = Gap.M), size = 9.5.sp, color = t.dim, spacing = 0.2.em)
        Column(Modifier.padding(horizontal = Gap.L).padding(bottom = Gap.M), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            val now = remember(picked) { System.currentTimeMillis() }
            val split = if (isToday) nowIndex(plans, now) else -1
            plans.forEachIndexed { i, p ->
                if (i == split) NowLine()
                PlanCard(p, isToday && i < split && !p.allDay)
            }
            if (isToday && split == plans.size && plans.isNotEmpty()) NowLine()
            if (plans.isEmpty()) Box(Modifier.fillMaxWidth().border(1.dp, t.line(.1f), RoundedCornerShape(18.dp)).padding(vertical = Gap.Xl), Alignment.Center) {
                HudText("A FREE DAY", size = 9.sp, color = t.mute, spacing = 0.24.em)
            }
        }
    }
}

@Composable
private fun NowLine() = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    val accent = LocalAccent.current
    HudText("NOW", size = 7.5.sp, color = accent, spacing = 0.24.em); Box(Modifier.weight(1f).height(1.5.dp).background(accent))
}

/** One plan as a soft card: its time span, title and place, and a disc with its calendar's colour and initial. */
@Composable
private fun PlanCard(p: CalEvent, past: Boolean) {
    val t = LocalTokens.current; val card = lerp(t.bg, t.fg, .08f); val color = Color(p.color)
    // an accent edge keeps one plan apart from the next on any palette, OLED black included
    Box(Modifier.fillMaxWidth().alpha(if (past) .45f else 1f).background(card, RoundedCornerShape(18.dp)).border(1.dp, LocalAccent.current.copy(alpha = .55f), RoundedCornerShape(18.dp)).padding(16.dp).testTag("plan_${p.title}")) {
        Column(Modifier.padding(end = 36.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            HudText(planTime(p, ::clock), size = 9.5.sp, color = t.dim, spacing = 0.08.em)
            HudText(p.title, size = 14.sp, spacing = 0.01.em, maxLines = 2, raw = true)
            if (p.place.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                LineIcon(Lucide.PLACE, size = 12.dp, color = t.dim); HudText(p.place, size = 10.sp, color = t.dim, spacing = 0.02.em, maxLines = 1)
            }
        }
        Box(Modifier.align(Alignment.BottomEnd).size(30.dp).border(1.5.dp, color, CircleShape).padding(3.dp).background(color, CircleShape), Alignment.Center) {
            HudText(p.cal.take(1), size = 10.sp, color = t.bg, spacing = 0.em)
        }
    }
}

/** The floating bar: TODAY, MONTH and LIST, and the round add button. A null pick means TODAY. */
@Composable
private fun Bar(view: MonthView, onToday: Boolean, modifier: Modifier, onAdd: () -> Unit, onPick: (MonthView?) -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val pill = lerp(t.bg, t.fg, .07f); val lit = lerp(t.bg, t.fg, .15f)
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Row(Modifier.weight(1f).shadow(16.dp, CircleShape).background(pill, CircleShape).padding(5.dp)) {
            listOf(Triple(null, Lucide.SUN, "TODAY"), Triple(MonthView.MONTH, Lucide.GRID, "MONTH"), Triple(MonthView.LIST, Lucide.LIST, "LIST")).forEach { (v, icon, name) ->
                val on = if (v == null) view == MonthView.DAY && onToday else view == v
                HudButton({ onPick(v) }, Modifier.weight(1f).height(46.dp).background(if (on) lit else Color.Transparent, CircleShape).testTag("tab_$name"), label = name) {
                    Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                        LineIcon(icon, size = 16.dp, color = if (on) t.fg else t.dim)
                        HudText(name, Modifier.padding(top = 4.dp), size = 7.5.sp, color = if (on) t.fg else t.dim, spacing = 0.18.em)
                    }
                }
            }
        }
        HudButton(onAdd, Modifier.size(56.dp).shadow(14.dp, CircleShape).background(accent, CircleShape).testTag("pageAdd"), label = "Add a plan") {
            Box(Modifier.fillMaxSize(), Alignment.Center) { LineIcon(Lucide.PLUS, size = 22.dp, color = t.bg, stroke = 2.4f) }
        }
    }
}
