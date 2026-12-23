package dev.tachyon.sentinel

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.tachyon.sentinel.data.Day
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Weather
import dev.tachyon.sentinel.data.WeatherLook
import dev.tachyon.sentinel.system.Access
import dev.tachyon.sentinel.system.Atmos
import dev.tachyon.sentinel.ui.home.WeatherPage
import dev.tachyon.sentinel.ui.settings.AtmosPage
import dev.tachyon.sentinel.ui.settings.Grants
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** The weather page swiped in from home, and its settings on ATMOS. */
class WeatherPageTest {
    @get:Rule val rule = createComposeRule()
    private val now = System.currentTimeMillis()
    private val sky = Atmos(
        Weather(24, "RAIN", 12, 27, 18, 70, now - 3_600_000, now + 3_600_000, List(12) { now + it * 900_000L to listOf(0, 10, 60, 80, 55, 20)[minOf(it, 5)] },
            List(24) { 18 + it % 9 }, List(24) { it * 3 }, uv = 4, days = List(7) { Day(17 + it % 2, 26 - it % 3, it * 10, "CLOUDY") }, feels = 25, humidity = 64, windFrom = 200),
        "SÃO PAULO", air = null,
    )

    @Test fun theLookIsTheUsersChoice() {
        var s by mutableStateOf(Settings())
        rule.setContent { HudTheme(s, 12, null) { WeatherPage(sky, s, {}, {}, {}) } }
        rule.onNodeWithTag("skyCard").assertExists()
        rule.onNodeWithText("RAIN IN 30 MIN · ABOUT 45 MIN").assertExists()
        rule.onNodeWithText("NEXT 7 DAYS").assertExists()
        s = s.copy(weatherLook = WeatherLook.BIG_SKY)
        rule.onNodeWithTag("bigSky").assertExists()
        rule.onNodeWithTag("skyCard").assertDoesNotExist()
    }

    @Test fun aTileOpensItsDetails() {
        var opened: Readout? = null
        rule.setContent { HudTheme(Settings(), 12, null) { WeatherPage(sky, Settings(), {}, { opened = it }, {}) } }
        rule.onNodeWithContentDescription("UV details").performScrollTo().performClick()
        rule.runOnIdle { assertEquals(Readout.UV, opened) }
    }

    @Test fun atmosTurnsThePageOffAndPicksItsLook() {
        var s by mutableStateOf(Settings())
        rule.setContent { HudTheme(s, 12, null) { Column(Modifier.verticalScroll(rememberScrollState())) { AtmosPage(s, { f -> s = f(s) }, Access(), Grants()) } } }
        rule.onNodeWithTag("wxLook_BIG_SKY").performScrollTo().performClick()
        rule.runOnIdle { assertEquals(WeatherLook.BIG_SKY, s.weatherLook) }
        rule.onNodeWithTag("weatherPageOn").performScrollTo().performClick()
        rule.runOnIdle { assertEquals(false, s.weatherPage) }
        rule.onNodeWithTag("wxLook_BIG_SKY").assertDoesNotExist()
    }
}
