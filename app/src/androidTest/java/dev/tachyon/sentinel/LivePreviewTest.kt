package dev.tachyon.sentinel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.HomeStyle
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.settings.AppearancePage
import dev.tachyon.sentinel.ui.settings.SystemConfig
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** The sticky live preview on LOOK pages follows the settings live and stays pinned while they scroll. */
class LivePreviewTest {
    @get:Rule val rule = createComposeRule()
    private var current = Settings()
    private val apps = listOf(AppEntry("pkg.camera/.Main#0", "pkg.camera", "Camera", 0))

    private fun host(initial: Settings, screen: @Composable (Settings, ((Settings) -> Settings) -> Unit) -> Unit) = rule.setContent {
        var s by remember { mutableStateOf(initial) }
        androidx.compose.runtime.SideEffect { current = s }
        HudTheme(s, 12, null) { screen(s) { change -> s = change(s) } }
    }

    @Test fun displayPreviewFollowsThemeGrainAndStaysPinned() {
        host(Settings()) { s, update -> SystemConfig(s, apps, update, {}) }
        rule.onNodeWithTag("livePreview").assertDoesNotExist()
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("section_DISPLAY"))
        rule.onNodeWithTag("section_DISPLAY").performClick()
        rule.onNodeWithTag("livePreview").assertIsDisplayed()
        rule.onNodeWithTag("livePreviewHome_SENTINEL").assertExists()
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("theme_LIGHT"))
        rule.onNodeWithTag("theme_LIGHT").performClick()
        rule.runOnIdle { assertEquals("LIGHT", current.theme.name) }
        rule.onNodeWithText("SENTINEL · LIGHT · TILES").assertExists()
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("toggle_FILM GRAIN"))
        rule.onNodeWithTag("toggle_FILM GRAIN").performClick()
        rule.runOnIdle { assertEquals(true, current.grain) }
        rule.onNodeWithTag("grain").assertExists()
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("toggle_MOTION"))
        rule.onNodeWithTag("livePreview").assertIsDisplayed()
    }

    @Test fun readoutsPreviewFollowsTheStyle() {
        host(Settings()) { s, update -> SystemConfig(s, apps, update, {}) }
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("section_READOUTS"))
        rule.onNodeWithTag("section_READOUTS").performClick()
        rule.onNodeWithTag("livePreviewReadout_TILES").assertExists()
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("RINGS"))
        rule.onNodeWithText("RINGS").performClick()
        rule.runOnIdle { assertEquals("RINGS", current.readoutStyle.name) }
        rule.onNodeWithTag("livePreviewReadout_RINGS").assertExists()
        rule.onNodeWithTag("livePreview").assertIsDisplayed()
    }

    @Test fun appearancePreviewFollowsTheHomeStyle() {
        host(Settings()) { s, update -> AppearancePage(s, apps, update, {}) }
        rule.onNodeWithTag("livePreview").assertIsDisplayed()
        rule.onNodeWithTag("livePreviewHome_SENTINEL").assertExists()
        rule.onNodeWithTag("pickHome_CLASSIC").performClick()
        rule.runOnIdle { assertEquals(HomeStyle.CLASSIC, current.homeStyle) }
        rule.onNodeWithTag("livePreviewHome_CLASSIC").assertExists()
        rule.onNodeWithTag("livePreview").assertIsDisplayed()
    }
}
