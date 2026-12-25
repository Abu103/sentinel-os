package dev.tachyon.sentinel

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.HomeStyle
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.faces.clockState
import dev.tachyon.sentinel.ui.home.HomeKit
import dev.tachyon.sentinel.ui.home.StyledHome
import dev.tachyon.sentinel.ui.home.previewKit
import dev.tachyon.sentinel.ui.theme.HudTheme
import java.time.LocalDateTime
import org.junit.Rule
import org.junit.Test

/** DECK's widgets: next event, power and weather on the DECK home, with placeholders when the data is missing. */
class DeckWidgetsTest {
    @get:Rule val rule = createComposeRule()

    private fun app(name: String) = AppEntry("pkg.${name.lowercase()}/.Main#0", "pkg.${name.lowercase()}", name, 0)

    @Test fun deckShowsWidgets() {
        val s = Settings(homeStyle = HomeStyle.DECK)
        rule.setContent { HudTheme(s, 12, null) { StyledHome(previewKit(s, listOf(app("Maps")), { null })) } }
        rule.onNodeWithTag("home_DECK").assertExists()
        rule.onNodeWithTag("widgetNext").assertExists()
        rule.onNodeWithTag("widgetPower").assertExists()
        rule.onNodeWithTag("widgetWeather").assertExists()
    }

    @Test fun deckWidgetsCanBeTurnedOff() {
        val s = Settings(homeStyle = HomeStyle.DECK, deckWidgets = false)
        rule.setContent { HudTheme(s, 12, null) { StyledHome(previewKit(s, emptyList(), { null })) } }
        rule.onNodeWithTag("home_DECK").assertExists()
        rule.onNodeWithTag("widgetNext").assertDoesNotExist()
        rule.onNodeWithTag("widgetPower").assertDoesNotExist()
        rule.onNodeWithTag("widgetWeather").assertDoesNotExist()
    }

    @Test fun deckWidgetsShowPlaceholdersWithoutData() {
        val s = Settings(homeStyle = HomeStyle.DECK)
        rule.setContent {
            val clock = remember { mutableStateOf(clockState(LocalDateTime.now(), s)) }
            HudTheme(s, 12, null) {
                StyledHome(HomeKit(s = s, clock = clock, apps = emptyList(), dock = emptyList(), alerts = emptyMap(), icon = { null }, signals = emptyList(),
                    track = null, atmos = null, power = null, uses = emptyMap(), next = null, plans = null, hours = null, units = 0))
            }
        }
        rule.onNodeWithTag("widgetNext").assertExists()
        rule.onNodeWithText("NOTHING NEXT").assertExists()
        rule.onNodeWithText("NO WEATHER").assertExists()
    }
}
