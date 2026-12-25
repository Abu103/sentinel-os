package dev.tachyon.sentinel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.home.Dock
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** DOCK SWIPE: a sideways pull across the dock runs its action, and a tap still opens the app. */
class DockSwipeTest {
    @get:Rule val rule = createComposeRule()
    private fun app(name: String) = AppEntry("pkg.${name.lowercase()}/.Main#0", "pkg.${name.lowercase()}", name, 0)
    private val apps = listOf(app("Phone"), app("Chat"), app("Maps"))

    @Test fun aSwipeAcrossTheDockRunsItsAction() {
        var acted: Action? = null
        val s = Settings(dockSwipe = Action.SIGNALS)
        rule.setContent {
            HudTheme(s, 12, null) { Box(Modifier.width(330.dp)) { Dock(apps, s, emptyMap(), { null }, {}, {}, onSwipe = { acted = it }) } }
        }
        rule.onNodeWithTag("dock").performTouchInput { swipeLeft() }
        rule.runOnIdle { assertEquals(Action.SIGNALS, acted) }
        acted = null
        rule.onNodeWithTag("dock").performTouchInput { swipeRight() }
        rule.runOnIdle { assertEquals(Action.SIGNALS, acted) }
    }

    @Test fun withNoSwipeActionATapStillOpensTheApp() {
        var opened: String? = null
        val s = Settings(dockSwipe = Action.NONE)
        rule.setContent {
            HudTheme(s, 12, null) { Box(Modifier.width(330.dp)) { Dock(apps, s, emptyMap(), { null }, { opened = it }, {}) } }
        }
        rule.onNodeWithTag("dock_${apps[0].key}").performClick()
        rule.runOnIdle { assertEquals(apps[0].key, opened) }
    }
}
