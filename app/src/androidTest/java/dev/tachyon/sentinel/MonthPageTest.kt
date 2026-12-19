package dev.tachyon.sentinel

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.tachyon.sentinel.data.CalEvent
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.home.MonthPage
import dev.tachyon.sentinel.ui.home.MonthPeek
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** The month peek's full page: cards for the picked day, the grid, the list and the bar. */
class MonthPageTest {
    @get:Rule val rule = createComposeRule()

    private val today = LocalDate.of(2026, 12, 19)
    private fun at(d: LocalDate, h: Int) = d.atTime(h, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val plans = listOf(
        CalEvent(today, at(today, 10), "Design review", "WORK", 0xFF6FB6FF.toInt(), end = at(today, 12), place = "Studio, room 2"),
        CalEvent(today, at(today, 19), "Gym", "GYM", 0xFFF2C14E.toInt()),
        CalEvent(today.plusDays(2), at(today.plusDays(2), 9), "Standup", "WORK", 0xFF6FB6FF.toInt()),
    )

    @Test fun itOpensOnTodaysCardsAndMovesBetweenViews() {
        var added: LocalDate? = null; var collapsed = false
        rule.setContent { HudTheme(Settings(), 12, null) { MonthPage(today, YearMonth.of(2026, 12), plans, {}, { added = it }) { collapsed = true } } }
        rule.onNodeWithText("TODAY · 2 PLANS").assertExists()
        rule.onNodeWithText("Studio, room 2").assertExists()
        rule.onNodeWithTag("date_2026-12-21").performClick()
        rule.onNodeWithText("1 PLAN").assertExists(); rule.onNodeWithTag("plan_Standup").assertExists()
        rule.onNodeWithTag("tab_MONTH").performClick(); rule.onNodeWithTag("day_2026-12-19").performClick()
        rule.onNodeWithText("TODAY · 2 PLANS").assertExists()
        rule.onNodeWithTag("tab_LIST").performClick(); rule.onNodeWithTag("monthList").assertExists()
        rule.onNodeWithTag("pageAdd").performClick()
        rule.onNodeWithTag("monthCollapse").performClick()
        rule.runOnIdle { assertEquals(today, added); assertEquals(true, collapsed) }
    }

    @Test fun thePeekOpensTheFullPage() {
        var full = false
        rule.setContent { HudTheme(Settings(), 12, null) { MonthPeek(today, YearMonth.of(2026, 12), plans, {}, {}, {}, { full = true }) {} } }
        rule.onNodeWithTag("monthFull").performClick()
        rule.runOnIdle { assertEquals(true, full) }
    }
}
