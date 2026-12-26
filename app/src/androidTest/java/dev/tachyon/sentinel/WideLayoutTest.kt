package dev.tachyon.sentinel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.index.IndexScreen
import dev.tachyon.sentinel.ui.settings.SystemConfig
import dev.tachyon.sentinel.ui.theme.HudTheme
import dev.tachyon.sentinel.ui.theme.LocalScale
import dev.tachyon.sentinel.ui.theme.isTwoPane
import dev.tachyon.sentinel.ui.theme.physicalWidthDp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Wide layouts: the adaptive decisions and the two-pane/two-column screens at tablet width. */
class WideLayoutTest {
    @get:Rule val rule = createComposeRule()

    private fun app(name: String) = AppEntry("pkg.${name.lowercase()}/.Main#0", "pkg.${name.lowercase()}", name, 0)
    private val apps = listOf(app("Camera"), app("Chrome"), app("Calendar"))

    private fun host(initial: Settings, screen: @Composable (Settings, ((Settings) -> Settings) -> Unit) -> Unit) = rule.setContent {
        var s by remember { mutableStateOf(initial) }
        HudTheme(s, 12, null) {
            Box(Modifier.requiredWidth(780.dp).height(900.dp)) { screen(s) { change -> s = change(s) } }
        }
    }

    @Test fun widthClassIsDecidedFromTheLocalWidth() {
        var wide = false
        rule.setContent {
            HudTheme(Settings(), 12, null) {
                Box(Modifier.requiredWidth(760.dp).height(10.dp)) {
                    BoxWithConstraints { wide = isTwoPane(physicalWidthDp(maxWidth.value, LocalScale.current)) }
                }
            }
        }
        rule.waitForIdle()
        assertTrue(wide)
    }

    @Test fun phoneWidthStaysCompactInsideCompose() {
        var wide = true
        rule.setContent {
            HudTheme(Settings(), 12, null) {
                Box(Modifier.requiredWidth(300.dp).height(10.dp)) {
                    BoxWithConstraints { wide = isTwoPane(physicalWidthDp(maxWidth.value, LocalScale.current)) }
                }
            }
        }
        rule.waitForIdle()
        assertFalse(wide)
    }

    @Test fun settingsWideKeepsTheRailAndOpensTheSectionBesideIt() {
        host(Settings()) { s, update -> SystemConfig(s, apps, update, {}) }
        rule.onNodeWithTag("settingsSearch").assertExists()
        rule.onNodeWithTag("section_DISPLAY").assertExists()
        rule.onNodeWithTag("section_PALETTE").assertExists()
        rule.onNodeWithTag("sectionBack").assertDoesNotExist()
        rule.onNodeWithTag("section_DISPLAY").performClick()
        rule.onNodeWithTag("sectionBack").assertExists()
        rule.onNodeWithTag("section_PALETTE").assertExists()
    }

    @Test fun settingsWideSearchFiltersTheRail() {
        host(Settings()) { s, update -> SystemConfig(s, apps, update, {}) }
        rule.onNodeWithTag("settingsSearch").performTextInput("vibration")
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasTestTag("section_SYSTEM"))
        rule.onNodeWithTag("section_SYSTEM").assertExists()
        rule.onNodeWithTag("section_PALETTE").assertDoesNotExist()
    }

    @Test fun settingsWideKeepsCreatorCardInTheRail() {
        host(Settings()) { s, update -> SystemConfig(s, apps, update, {}) }
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasTestTag("creator"))
        rule.onNodeWithTag("creator").assertExists()
    }

    @Test fun indexWideHasAControlRailAndAFilterableListPane() {
        host(Settings(favs = listOf(apps[0].key), autoFocus = false)) { s, update ->
            IndexScreen(apps, s, emptyMap(), { null }, onLaunch = {}, onHold = {}, onUpdate = update, onClose = {})
        }
        rule.onNodeWithTag("indexCount").assertTextEquals("${apps.size} OF ${apps.size}")
        rule.onNodeWithTag("query").assertExists()
        rule.onNodeWithTag("indexList").assertExists()
        rule.onNodeWithTag("showFavs").performClick()
        rule.onNodeWithTag("indexCount").assertTextEquals("1 OF ${apps.size}")
        rule.onNodeWithTag("showAll").performClick()
        rule.onNodeWithTag("indexCount").assertTextEquals("${apps.size} OF ${apps.size}")
    }
}
