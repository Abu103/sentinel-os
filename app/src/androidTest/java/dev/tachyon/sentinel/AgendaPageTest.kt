package dev.tachyon.sentinel

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.data.CalEvent
import dev.tachyon.sentinel.data.Language
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.home.AgendaPage
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/** AGENDA: plans from today on grouped by day, the today highlight, empty states and the page switch. */
class AgendaPageTest {
    @get:Rule val rule = createComposeRule()
    private val zone = ZoneId.of("UTC")
    private val today = LocalDate.of(2026, 12, 25)
    private fun at(date: LocalDate, hour: Int) = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
    private fun event(date: LocalDate, hour: Int, title: String) = CalEvent(date, at(date, hour), title, "CAL", 0xFF3366FF.toInt())
    private val s = Settings(language = Language.ENGLISH)

    @Test fun plansShowByDayWithTodayMarked() {
        val events = listOf(event(today, 9, "Stand-up"), event(today.plusDays(1), 15, "Dentist"))
        rule.setContent { HudTheme(s, 12, null) { AgendaPage(events, today, {}, {}) } }
        rule.onNodeWithTag("agendaPage").assertExists()
        rule.onNodeWithTag("agendaDay_$today").assertExists()
        rule.onNodeWithTag("agendaDay_${today.plusDays(1)}").assertExists()
        rule.onNodeWithText("Stand-up").assertExists()
        rule.onNodeWithText("Dentist").assertExists()
    }

    @Test fun emptyStatesSayWhy() {
        var s2 = s
        rule.setContent { HudTheme(s2, 12, null) { AgendaPage(null, today, {}, {}) } }
        rule.onNodeWithText("PLANS NEED CALENDAR ACCESS (20)").assertExists()
    }

    @Test fun pageSwitchAndCloseCallBack() {
        var closed = 0; var page: Action? = null
        rule.setContent { HudTheme(s, 12, null) { AgendaPage(emptyList(), today, { closed++ }, { page = it }) } }
        rule.onNodeWithText("NOTHING COMING UP").assertExists()
        rule.onNodeWithTag("sidePrev").performClick()
        rule.onNodeWithTag("sideClose").performClick()
        rule.runOnIdle { assertEquals(Action.MONTH, page); assertEquals(1, closed) }
    }
}
