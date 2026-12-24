package dev.tachyon.sentinel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.Face
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.dockApps
import dev.tachyon.sentinel.data.swapDock
import dev.tachyon.sentinel.ui.faces.ClockFace
import dev.tachyon.sentinel.ui.faces.clockState
import dev.tachyon.sentinel.ui.home.Dock
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDateTime

/** Drag to swap on the dock, LAYOUT LOCK guarding it, and the clock's own date target. */
class HomeTargetsTest {
    @get:Rule val rule = createComposeRule()

    private fun app(name: String) = AppEntry("pkg.${name.lowercase()}/.Main#0", "pkg.${name.lowercase()}", name, 0)
    private val apps = listOf(app("Phone"), app("Chat"), app("Maps"))
    private val keys = apps.map { it.key }
    private var s by mutableStateOf(Settings(dock = keys))
    private val held = mutableListOf<String>()

    private fun dock() = rule.setContent {
        HudTheme(s, 12, null) {
            Box(Modifier.width(330.dp)) { Dock(dockApps(apps, s), s, emptyMap(), { null }, {}, { held += it }, onSwap = if (s.layoutLock) null else { a, b -> s = s.swapDock(a, b) }) }
        }
    }

    // hold the first app, then slide it right onto the last one in small steps
    private fun holdAndDrag(steps: Int) {
        val from = rule.onNodeWithTag("dock_${keys[0]}").fetchSemanticsNode().boundsInRoot.center
        val to = rule.onNodeWithTag("dock_${keys[2]}").fetchSemanticsNode().boundsInRoot.center
        rule.onNodeWithTag("dock_${keys[0]}").performTouchInput {
            down(center); advanceEventTime(900)
            repeat(steps) { moveBy(Offset((to.x - from.x) / steps, 0f)); advanceEventTime(16) }
            up()
        }
        rule.waitForIdle()
    }

    @Test fun holdAndDragSwapsTwoDockApps() {
        dock()
        holdAndDrag(8)
        assertEquals(listOf(keys[2], keys[1], keys[0]), s.dock)
        assertEquals(emptyList<String>(), held)
    }

    @Test fun holdAndLetGoOpensTheMenuInstead() {
        dock()
        holdAndDrag(0)
        assertEquals(keys, s.dock)
        assertEquals(listOf(keys[0]), held)
    }

    @Test fun layoutLockKeepsTheDockWhereItIs() {
        s = Settings(dock = keys, layoutLock = true)
        dock()
        holdAndDrag(8)
        assertEquals(keys, s.dock)
        assertEquals(listOf(keys[0]), held)
    }

    @Test fun aTapUnderTheTimeGoesToTheDate() {
        var clock = 0; var date = 0
        val face = Settings(face = Face.BLOCK)
        rule.setContent { HudTheme(face, 12, null) { ClockFace(clockState(LocalDateTime.of(2026, 12, 24, 10, 38), face), face, { clock++ }, Modifier.testTag("face"), onDate = { date++ }) } }
        rule.onNodeWithTag("face").performTouchInput { click(Offset(centerX, height * .2f)) }
        rule.onNodeWithTag("face").performTouchInput { click(Offset(centerX, height * .9f)) }
        rule.runOnIdle { assertEquals(1, clock); assertEquals(1, date) }
    }
}
