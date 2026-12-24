package dev.tachyon.sentinel

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import dev.tachyon.sentinel.data.AlphaMode
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.index.IndexScreen
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** FOCUS SEARCH: hold the strip for only that letter's apps; slide off onto one to open it, or let go and the letter stays. */
class FocusSearchTest {
    @get:Rule val rule = createComposeRule()
    private val apps = listOf("Atlas", "Audio", "Bank", "Books", "Camera", "Clock", "Coffee", "Drive", "Files", "Games", "Mail", "Maps", "Music", "Notes", "Phone", "Wallet")
        .map { AppEntry("pkg.${it.lowercase()}/.Main#0", "pkg.${it.lowercase()}", it, 0) }
    private val camera = apps[4].key

    private fun open(list: List<AppEntry> = apps, onLaunch: (String) -> Unit = {}) {
        val s = Settings(focusSearch = true, alphabet = AlphaMode.ALWAYS, autoFocus = false)
        rule.setContent { HudTheme(s, 12, null) { IndexScreen(list, s, emptyMap(), { null }, onLaunch, {}, {}, {}) } }
    }

    // the strip holds # A–Z and the gear, evenly spaced; C is the fourth
    private fun letterY(height: Int, i: Int) = height * (i + .5f) / 28

    @Test fun slidingOffTheStripOntoAnAppOpensIt() {
        var launched: String? = null
        open(onLaunch = { launched = it })
        // a slide along the letters (not a swipe in from the edge, which is Android's Back) shows them
        rule.onNodeWithTag("alphabet").performTouchInput { down(Offset(center.x, letterY(height, 2))); moveTo(Offset(center.x, letterY(height, 3))) }
        rule.onNodeWithTag("focusPanel").assertExists()
        rule.onNodeWithTag("focus_$camera").assertExists()
        rule.onNodeWithTag("focus_${apps[2].key}").assertDoesNotExist()
        val strip = rule.onNodeWithTag("alphabet").fetchSemanticsNode().boundsInRoot
        val spot = rule.onNodeWithTag("focus_$camera").fetchSemanticsNode().boundsInRoot
        rule.onNodeWithTag("alphabet").performTouchInput { moveTo(Offset(spot.center.x - strip.left, spot.center.y - strip.top)); up() }
        rule.runOnIdle { assertEquals(camera, launched) }
        rule.onNodeWithTag("focusPanel").assertDoesNotExist()
    }

    @Test fun lettingGoOnTheStripKeepsTheLetterUntilAllUnits() {
        var launched: String? = null
        open(onLaunch = { launched = it })
        rule.onNodeWithTag("alphabet").performTouchInput { down(Offset(center.x, letterY(height, 3))); up() }
        rule.onNodeWithTag("focusPanel").assertExists()
        rule.onNodeWithTag("focus_$camera").performClick()
        rule.runOnIdle { assertEquals(camera, launched) }
        rule.onNodeWithTag("alphabet").performTouchInput { down(Offset(center.x, letterY(height, 2))); up() }
        rule.onNodeWithTag("focus_${apps[2].key}").assertExists()
        rule.onNodeWithTag("focusAll").performClick()
        rule.onNodeWithTag("focusPanel").assertDoesNotExist()
    }

    // a thumb that wobbles sideways while sliding the letters keeps changing letter; only a finger well off the strip holds it
    @Test fun aSidewaysWobbleNeverHoldsTheLetter() {
        open()
        rule.onNodeWithTag("alphabet").performTouchInput {
            down(Offset(center.x, letterY(height, 3)))
            moveTo(Offset(center.x, letterY(height, 4)))
            moveTo(Offset(-30.dp.toPx(), letterY(height, 6)))
        }
        rule.onNodeWithTag("focus_${apps[8].key}").assertExists() // FILES, under F
        rule.onNodeWithTag("alphabet").performTouchInput { up() }
    }

    // Android's back swipe starts on the screen's edge, where the strip is: a swipe in sideways is left to it
    @Test fun aSwipeInFromTheEdgeIsLeftForBack() {
        open()
        rule.onNodeWithTag("alphabet").performTouchInput { down(Offset(center.x, letterY(height, 3))); moveBy(Offset(-40.dp.toPx(), 0f)); up() }
        rule.onNodeWithTag("focusPanel").assertDoesNotExist()
    }

    // a letter with many apps shows every one of them, not just what fits above the ALL UNITS button
    @Test fun aBusyLetterShowsAllItsApps() {
        val many = listOf("Seal", "Settings", "Shizuku", "Snapseed", "Shop", "Signal", "Sky", "Slack", "Sleep", "Smart", "Sound", "Steam")
            .map { AppEntry("pkg.${it.lowercase()}/.Main#0", "pkg.${it.lowercase()}", it, 0) }
        open(apps + many)
        rule.onNodeWithTag("alphabet").performTouchInput { down(Offset(center.x, letterY(height, 19))); up() }
        many.forEach { rule.onNodeWithTag("focus_${it.key}").assertIsDisplayed() }
    }
}
