package dev.tachyon.sentinel

import android.app.Application
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.data.HeaderStyle
import dev.tachyon.sentinel.data.MediaMode
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.WxMode
import dev.tachyon.sentinel.ui.faces.clockState
import dev.tachyon.sentinel.ui.home.HomeScreen
import dev.tachyon.sentinel.ui.theme.HudTheme
import dev.tachyon.sentinel.ui.theme.LocalScale
import java.time.LocalDateTime
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Wide HomeScreen side pages: full-screen modal at medium, side column with a blocking scrim at expanded. */
class WideHomeSidePageTest {
    @get:Rule val rule = createComposeRule()

    private var scale = 1f
    private var back: OnBackPressedDispatcher? = null

    private fun settings() = Settings(
        slots = emptyList(), weather = WxMode.OFF, briefing = false, showNote = false, media = MediaMode.OFF,
        swipeRight = Action.WEATHER, swipeLeft = Action.MONTH, headerStyle = HeaderStyle.OFF,
        showDock = false, showHint = false,
    )

    private fun host(widthDp: Float, heightDp: Float = 680f) {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        val vm = HudViewModel(app)
        val s = settings()
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(.5f, 1f)) {
                HudTheme(s, 12, null) {
                    scale = LocalScale.current
                    back = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
                    val clock = remember { mutableStateOf(clockState(LocalDateTime.of(2026, 12, 24, 10, 38), s)) }
                    Box(Modifier.requiredWidth((widthDp / scale).dp).requiredHeight((heightDp / scale).dp)) {
                        HomeScreen(UiState(settings = s, apps = emptyList()), clock, vm)
                    }
                }
            }
        }
    }

    private fun openWeather() {
        rule.onNodeWithTag("homeStage").performTouchInput {
            swipeRight(startX = width * .05f, endX = width * .75f, durationMillis = 160)
        }
        rule.waitUntil(3_000) { rule.onAllNodesWithTag("weatherPage").fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
    }

    private fun weatherGone() {
        rule.waitUntil(3_000) { rule.onAllNodesWithTag("weatherPage").fetchSemanticsNodes().isEmpty() }
    }

    @Test fun medium600OpensSidePageFullScreenAndClosesWithItsButton() {
        host(600f)
        openWeather()
        rule.onNodeWithTag("weatherPage").assertExists()
        rule.onNodeWithTag("sidePageScrim").assertExists()
        val root = rule.onNodeWithTag("homeStage").getUnclippedBoundsInRoot()
        val panel = rule.onNodeWithTag("sidePagePanel").getUnclippedBoundsInRoot()
        val rootW = root.right.value - root.left.value
        val panelW = panel.right.value - panel.left.value
        assertTrue("medium side page fills the window", panelW >= rootW * .95f)
        rule.onNodeWithContentDescription("Back to home").performClick()
        weatherGone()
        rule.onNodeWithTag("weatherPage").assertDoesNotExist()
    }

    @Test fun mediumSidePageClosesWithBack() {
        host(600f)
        openWeather()
        rule.onNodeWithTag("weatherPage").assertExists()
        rule.runOnUiThread { back?.onBackPressed() }
        weatherGone()
        rule.onNodeWithTag("weatherPage").assertDoesNotExist()
    }

    @Test fun expanded840OpensUsableSideColumnAndBlocksHomeWithAScrim() {
        host(840f)
        openWeather()
        rule.onNodeWithTag("weatherPage").assertExists()
        val scrim = rule.onNodeWithTag("sidePageScrim")
        scrim.assertExists()
        val panel = rule.onNodeWithTag("sidePagePanel").getUnclippedBoundsInRoot()
        val widthDp = (panel.right.value - panel.left.value) * scale
        assertTrue("expanded side column should be wider than 300dp, was $widthDp", widthDp in 300f..400f)
        // the scrim covers the uncovered home and takes the tap, closing the page instead of hitting home
        scrim.performClick()
        weatherGone()
        rule.onNodeWithTag("weatherPage").assertDoesNotExist()
    }

    @Test fun expandedSidePageStillClosesWithASideDrag() {
        host(840f)
        openWeather()
        rule.onNodeWithTag("sidePagePanel").assertExists()
        rule.onNodeWithTag("sidePagePanel").performTouchInput {
            swipeLeft(startX = width * .85f, endX = width * .15f, durationMillis = 160)
        }
        weatherGone()
        rule.onNodeWithTag("weatherPage").assertDoesNotExist()
    }

    @Test fun expandedPanelIsAlignedToTheLeftEdgeForTheLeftPage() {
        host(840f)
        openWeather()
        rule.onNodeWithTag("weatherPage").assertExists()
        val panel = rule.onNodeWithTag("sidePagePanel").getUnclippedBoundsInRoot()
        assertNotNull(back)
        assertTrue("left side page starts at the left edge", panel.left.value <= 2f)
    }
}
