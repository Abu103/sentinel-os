package dev.tachyon.sentinel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.IndexStyle
import dev.tachyon.sentinel.data.HomeStyle
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.index.IndexScreen
import dev.tachyon.sentinel.ui.home.StyledHome
import dev.tachyon.sentinel.ui.home.previewKit
import dev.tachyon.sentinel.ui.settings.AppearancePage
import dev.tachyon.sentinel.ui.settings.FontPicker
import dev.tachyon.sentinel.ui.settings.NewPalette
import dev.tachyon.sentinel.ui.settings.PaletteEditor
import dev.tachyon.sentinel.ui.settings.SystemConfig
import dev.tachyon.sentinel.ui.settings.VisualizerPicker
import dev.tachyon.sentinel.ui.settings.WallpaperPicker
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

    /** Hosts [screen] in a window whose physical width is exactly [widthDp], regardless of the emulator's own density. */
    private fun hostAt(widthDp: Float, initial: Settings = Settings(), heightDp: Float = 700f, screen: @Composable (Settings, ((Settings) -> Settings) -> Unit) -> Unit) = rule.setContent {
        var s by remember { mutableStateOf(initial) }
        CompositionLocalProvider(LocalDensity provides Density(.5f, 1f)) {
            HudTheme(s, 12, null) {
                val scale = LocalScale.current
                Box(Modifier.requiredWidth((widthDp / scale).dp).requiredHeight((heightDp / scale).dp)) {
                    screen(s) { change -> s = change(s) }
                }
            }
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

    @Test fun settingsAt600UsesOneColumnTilesAndKeepsSearchAndSectionsWorking() {
        hostAt(600f, heightDp = 800f) { s, update -> SystemConfig(s, apps, update, {}) }
        rule.onNodeWithTag("settingsRail").assertExists()
        val display = rule.onNodeWithTag("section_DISPLAY").getUnclippedBoundsInRoot()
        val palette = rule.onNodeWithTag("section_PALETTE").getUnclippedBoundsInRoot()
        // single column: the second tile starts below the first instead of beside it
        assertTrue("tiles should stack in the medium rail", palette.top.value >= display.bottom.value - 1f)
        rule.onNodeWithTag("section_DISPLAY").performClick()
        rule.onNodeWithTag("sectionBack").assertExists()
        rule.onNodeWithTag("settingsSearch").performTextInput("vibration")
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasTestTag("section_SYSTEM"))
        rule.onNodeWithTag("section_SYSTEM").assertExists()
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

    @Test fun indexAt600ShortWindowScrollsItsRailWithoutOverflow() {
        val work = AppEntry("pkg.workmail/.Main#10", "pkg.workmail", "Work Mail", 10)
        val list = apps + work
        hostAt(600f, Settings(favs = listOf(apps[0].key), autoFocus = false), heightDp = 360f) { s, update ->
            IndexScreen(list, s, emptyMap(), { null }, onLaunch = {}, onHold = {}, onUpdate = update, onClose = {})
        }
        rule.onNodeWithTag("indexRail").assertExists()
        rule.onNodeWithTag("tab_WORK").assertExists()
        rule.onNodeWithTag("showFavs").performClick()
        rule.onNodeWithTag("indexCount").assertTextEquals("1 OF ${list.size}")
        rule.onNodeWithTag("showAll").performClick()
        rule.onNodeWithTag("sortTab").performClick()
        rule.onNodeWithText("SMART").assertExists()
        rule.onNodeWithTag("indexRailFoot").performScrollTo()
        rule.onNodeWithTag("indexRailFoot").assertExists()
    }

    @Test fun indexSheetStaysACompactDrawerAtPhoneWidth() {
        hostAt(420f, Settings(autoFocus = false, indexAsSheet = true)) { s, update ->
            IndexScreen(apps, s, emptyMap(), { null }, onLaunch = {}, onHold = {}, onUpdate = update, onClose = {})
        }
        rule.onNodeWithTag("indexSheet").assertExists()
        rule.onNodeWithTag("sheetHandle").assertExists()
    }

    @Test fun indexSheetSettingIsIgnoredAt600AndUsesTheTwoPaneIndex() {
        hostAt(600f, Settings(autoFocus = false, indexAsSheet = true)) { s, update ->
            IndexScreen(apps, s, emptyMap(), { null }, onLaunch = {}, onHold = {}, onUpdate = update, onClose = {})
        }
        rule.onNodeWithTag("indexSheet").assertDoesNotExist()
        rule.onNodeWithTag("indexList").assertExists()
        rule.onNodeWithTag("indexRail").assertExists()
    }

    @Test fun indexSheetSettingIsIgnoredOnExpandedScreens() {
        var closed = 0
        hostAt(840f, Settings(autoFocus = false, indexAsSheet = true)) { s, update ->
            IndexScreen(apps, s, emptyMap(), { null }, onLaunch = {}, onHold = {}, onUpdate = update, onClose = { closed++ })
        }
        rule.onNodeWithTag("indexSheet").assertDoesNotExist()
        rule.onNodeWithTag("indexList").assertExists()
        rule.onNodeWithTag("indexRail").assertExists()
        rule.onNodeWithContentDescription("Close the INDEX").performClick()
        rule.runOnIdle { assertTrue(closed == 1) }
    }

    @Test fun styledHomeWideUsesACenteredPane() {
        val s = Settings(homeStyle = HomeStyle.DECK)
        hostAt(900f) { _, _ -> StyledHome(previewKit(s, apps, { null })) }
        rule.onNodeWithTag("home_DECK").assertExists()
        val pane = rule.onNodeWithTag("styledWide").getUnclippedBoundsInRoot()
        val paneW = pane.right.value - pane.left.value
        assertTrue("styled home should stay readable", paneW <= 561f)
        assertTrue("styled home should be centered with margins", pane.left.value > 0f)
    }

    @Test fun styledIndexWideUsesACenteredPane() {
        val s = Settings(indexStyle = IndexStyle.DECK, matchIndex = false, autoFocus = false)
        hostAt(900f, s) { state, update ->
            IndexScreen(apps, state, emptyMap(), { null }, onLaunch = {}, onHold = {}, onUpdate = update, onClose = {})
        }
        rule.onNodeWithTag("index_DECK").assertExists()
        val pane = rule.onNodeWithTag("styledIndexWide").getUnclippedBoundsInRoot()
        assertTrue("styled index should stay readable", pane.right.value - pane.left.value <= 641f)
        assertTrue("styled index should be centered with margins", pane.left.value > 0f)
    }

    private fun paneWidth(tag: String) = rule.onNodeWithTag(tag).getUnclippedBoundsInRoot().let { it.right.value - it.left.value }

    @Test fun dedicatedSettingsPagesAreCenteredOnWideScreens() {
        hostAt(900f) { s, _ -> AppearancePage(s, apps, {}, {}) }
        rule.onNodeWithTag("appearance").assertExists()
        assertTrue(paneWidth("appearancePane") <= 721f)
    }

    @Test fun fontPickerIsCenteredOnWideScreens() {
        hostAt(900f) { s, _ -> FontPicker(s, {}, {}, null) {} }
        assertTrue(paneWidth("fontPane") <= 721f)
    }

    @Test fun wallpaperPickerIsCenteredOnWideScreens() {
        hostAt(900f) { s, _ -> WallpaperPicker(s, {}, {}, null, null) {} }
        assertTrue(paneWidth("wallpaperPane") <= 721f)
    }

    @Test fun visualizerPickerIsCenteredOnWideScreens() {
        rule.mainClock.autoAdvance = false
        hostAt(900f) { s, _ -> VisualizerPicker(s, {}, true, {}, {}) }
        rule.mainClock.advanceTimeBy(300)
        assertTrue(paneWidth("visualizerPane") <= 721f)
    }

    @Test fun paletteEditorUsesTwoPanesOnWideScreens() {
        hostAt(900f) { _, _ -> PaletteEditor(NewPalette, true, {}) {} }
        assertTrue(paneWidth("palettePane") <= 721f)
        val name = rule.onNodeWithTag("paletteName").getUnclippedBoundsInRoot()
        val hex = rule.onNodeWithTag("paletteHex").getUnclippedBoundsInRoot()
        assertTrue("hex field should be in the right column", hex.left.value > name.left.value + 100f)
    }
}
