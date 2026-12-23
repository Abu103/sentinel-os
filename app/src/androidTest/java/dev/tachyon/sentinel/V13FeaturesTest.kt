package dev.tachyon.sentinel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onNode
import androidx.compose.ui.test.hasScrollToNodeAction
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.index.IndexScreen
import dev.tachyon.sentinel.ui.search.GlobalSearch
import dev.tachyon.sentinel.ui.sheets.UnitMenu
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** What 1.3 adds in this beta: SEARCH, PRIVATE units and the new hold menu. */
class V13FeaturesTest {
    @get:Rule val rule = createComposeRule()
    private val camera = AppEntry("pkg.camera/.Main#0", "pkg.camera", "Camera", 0)
    private val wallet = AppEntry("pkg.wallet/.Main#0", "pkg.wallet", "Wallet", 0)

    @Test fun searchAnswersMath() {
        rule.setContent { HudTheme(Settings(), 12, null) { GlobalSearch(listOf(camera, wallet), Settings(), emptyMap(), emptyList(), emptyList(), { null }, {}, { _, _ -> }, {}, {}, {}, {}, {}) } }
        rule.onNodeWithTag("searchAll").performTextInput("12*8+4")
        rule.onNodeWithText("100").assertExists()
    }

    @Test fun searchOpensTheTopHit() {
        var launched: String? = null
        rule.setContent { HudTheme(Settings(), 12, null) { GlobalSearch(listOf(camera, wallet), Settings(), emptyMap(), emptyList(), emptyList(), { null }, { launched = it }, { _, _ -> }, {}, {}, {}, {}, {}, start = "cam") } }
        rule.onNodeWithTag("openTop").performClick()
        rule.runOnIdle { assertEquals(camera.key, launched) }
    }

    @Test fun privateUnitsOpenOnlyAfterTheUnlock() {
        var asked = 0
        val s = Settings(privateApps = listOf(wallet.key))
        rule.setContent { HudTheme(s, 12, null) { IndexScreen(listOf(camera, wallet), s, emptyMap(), { null }, {}, {}, {}, {}, unlock = { ok -> asked++; ok() }) } }
        rule.onAllNodesWithTag("rowLabel", useUnmergedTree = true).assertCountEquals(1)
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("privateUnits"))
        rule.onNodeWithText("PRIVATE").performClick()
        rule.runOnIdle { assertEquals(1, asked) }
        rule.onAllNodesWithTag("rowLabel", useUnmergedTree = true).assertCountEquals(2)
    }

    @Test fun theHoldMenuMovesAUnitIntoPrivate() {
        var s by mutableStateOf(Settings())
        var closed = false
        rule.setContent { HudTheme(s, 12, null) { Box(Modifier.fillMaxSize()) { UnitMenu(wallet, s, { s = it(s) }, {}, {}, { closed = true }) } } }
        rule.onNodeWithTag("toPrivate").performClick()
        rule.runOnIdle { assertEquals(listOf(wallet.key), s.privateApps); assertTrue(closed) }
    }
}
