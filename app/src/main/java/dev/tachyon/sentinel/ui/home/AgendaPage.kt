package dev.tachyon.sentinel.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.data.CalEvent
import dev.tachyon.sentinel.data.Lingo
import dev.tachyon.sentinel.data.agendaDays
import dev.tachyon.sentinel.data.planTime
import dev.tachyon.sentinel.system.clockOf
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.LitIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import java.time.LocalDate

/** AGENDA: the plans from today on, grouped by day, today marked; the header switches between side pages. */
@Composable
fun AgendaPage(events: List<CalEvent>?, today: LocalDate, onClose: () -> Unit, onPage: (Action) -> Unit) {
    val t = LocalTokens.current
    BackHandler(onBack = onClose)
    val days = remember(events, today) { agendaDays(events.orEmpty(), today) }
    Column(Modifier.fillMaxSize().background(t.bg).testTag("agendaPage")) {
        SidePageHeader(Action.AGENDA, "AGENDA", onClose, onPage)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Gap.Page).padding(bottom = Gap.Xl), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            when {
                events == null -> Empty("PLANS NEED CALENDAR ACCESS (20)")
                days.isEmpty() -> Empty("NOTHING COMING UP")
                else -> days.forEach { day ->
                    val isToday = day.date == today
                    Row(Modifier.fillMaxWidth().padding(top = Gap.M).testTag("agendaDay_${day.date}"), Arrangement.spacedBy(Gap.S), Alignment.Bottom) {
                        HudText("${day.date.dayOfMonth}", size = 18.sp, display = true, spacing = 0.em, color = if (isToday) LocalAccent.current else t.fg)
                        HudText(Lingo.day(day.date.dayOfWeek) + " · " + if (isToday) "TODAY" else Lingo.month(day.date.month), size = 9.sp, color = if (isToday) LocalAccent.current else t.dim, spacing = 0.2.em)
                        Box(Modifier.weight(1f))
                        HudText("${day.plans.size}", size = 9.sp, color = t.dim, spacing = 0.12.em)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { day.plans.forEach { PlanRow(it, isToday) } }
                }
            }
        }
    }
}

/** One plan's time, title and place as a soft card; today's times sit in the accent. */
@Composable
private fun PlanRow(p: CalEvent, today: Boolean) {
    val t = LocalTokens.current; val color = Color(p.color)
    Row(Modifier.fillMaxWidth().softPanel(18.dp).padding(12.dp).testTag("agendaPlan_${p.title}"), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(color), Alignment.Center) { HudText(p.cal.take(1), size = 9.sp, color = t.bg, spacing = 0.em) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            HudText(planTime(p, ::clockOf), size = 8.sp, color = if (today) LocalAccent.current else t.dim, spacing = 0.12.em)
            HudText(p.title, size = 12.sp, spacing = 0.04.em, maxLines = 2, raw = true)
            if (p.place.isNotEmpty()) HudText(p.place, size = 8.sp, color = t.dim, spacing = 0.04.em, maxLines = 1, raw = true)
        }
    }
}

@Composable
private fun Empty(text: String) {
    val t = LocalTokens.current
    Column(Modifier.fillMaxWidth().padding(top = Gap.L).softPanel(22.dp).padding(24.dp).testTag("agendaEmpty"), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        LitIcon(Lucide.CALENDAR)
        HudText(text, size = 8.sp, color = t.dim, spacing = 0.16.em, maxLines = 2)
    }
}
