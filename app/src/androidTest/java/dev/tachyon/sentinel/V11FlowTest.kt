package dev.tachyon.sentinel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.AppShortcut
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Wallpaper
import dev.tachyon.sentinel.ui.settings.WallpaperPicker
import dev.tachyon.sentinel.ui.settings.FontPicker
import dev.tachyon.sentinel.data.FontId
import dev.tachyon.sentinel.ui.index.IndexScreen
import dev.tachyon.sentinel.ui.settings.SystemConfig
import dev.tachyon.sentinel.ui.sheets.SignalsPanel
import dev.tachyon.sentinel.ui.sheets.UnitMenu
import dev.tachyon.sentinel.ui.sheets.UpdateCard
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import dev.tachyon.sentinel.ui.settings.CreatorCard
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** What 1.1 adds: icons in the INDEX, app shortcuts, the pinned update and the creator card. */
class V11FlowTest {
    @get:Rule val rule = createComposeRule()

    private fun app(name: String) = AppEntry("pkg.${name.lowercase()}/.Main#0", "pkg.${name.lowercase()}", name, 0)
    private val apps = listOf(app("Calendar"), app("Camera"), app("Music"))

    @Test fun indexShowsIconsOnlyWhenTurnedOn() {
        var s by mutableStateOf(Settings())
        rule.setContent { HudTheme(s, 12, null) { IndexScreen(apps, s, emptyMap(), { null }, {}, {}, {}, {}) } }
        rule.onAllNodesWithTag("rowIcon", useUnmergedTree = true).assertCountEquals(0)
        s = Settings(indexIcons = true)
        rule.onAllNodesWithTag("rowIcon", useUnmergedTree = true).assertCountEquals(apps.size)
    }

    @Test fun holdMenuRunsAnAppsShortcut() {
        var started: String? = null
        rule.setContent {
            HudTheme(Settings(), 12, null) {
                UnitMenu(apps[1], Settings(), {}, {}, {}, {}, {}, listOf(AppShortcut("selfie", "SELFIE"), AppShortcut("video", "VIDEO"))) { started = it }
            }
        }
        rule.onAllNodesWithTag("shortcut").assertCountEquals(2)
        rule.onNodeWithText("VIDEO").performClick()
        rule.runOnIdle { assertEquals("video", started) }
    }

    @Test fun pinnedUpdateCanBeMarkedRead() {
        var read = false
        val card = UpdateCard("1.1.0", "UPDATED TODAY 11:28", listOf("SEVEN HERB PALETTES"), {}, { read = true })
        rule.setContent { HudTheme(Settings(), 12, null) { SignalsPanel(emptyList(), emptyList(), Settings(), { _, _ -> null }, {}, {}, {}, update = card) } }
        rule.onNodeWithText("SENTINEL OS · v1.1.0").assertExists()
        rule.onNodeWithTag("markRead").performClick()
        rule.runOnIdle { assertTrue(read) }
    }

    @Test fun settingsEndWithTheCreator() {
        rule.setContent { HudTheme(Settings(), 12, null) { SystemConfig(Settings(), apps, {}, {}) } }
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("creator"))
        rule.onNodeWithTag("creator").assertExists()
        rule.onNodeWithContentDescription("Open Tachyon's GitHub profile").assertExists()
    }

    @Test fun wallpaperPickerAppliesThePickedOne() {
        var s by mutableStateOf(Settings())
        rule.setContent { HudTheme(s, 12, null) { WallpaperPicker(s, { s = it(s) }, {}, null, null) {} } }
        rule.onNodeWithTag("wallRail").performScrollToNode(hasTestTag("wall_HORIZON"))
        rule.onNodeWithTag("wall_HORIZON").performClick()
        rule.onNodeWithTag("wallApply").performClick()
        rule.runOnIdle { assertEquals(Wallpaper.HORIZON, s.wallpaper) }
    }

    @Test fun fontPickerSetsBothTypefaces() {
        var s by mutableStateOf(Settings())
        rule.setContent { HudTheme(s, 12, null) { FontPicker(s, { s = it(s) }, {}, null) {} } }
        rule.onNodeWithTag("font_ORBITRON_display").performScrollTo().performClick()
        rule.onNodeWithTag("slot_text").performScrollTo().performClick()
        rule.onNodeWithTag("jump_ROUND").performScrollTo().performClick()
        rule.onNodeWithTag("font_NUNITO_text").performScrollTo().performClick()
        rule.runOnIdle { assertEquals(FontId.ORBITRON, s.font); assertEquals(FontId.NUNITO, s.body) }
    }

    @Test fun settingsOpenFromTheEndOfTheIndex() {
        var opened = false
        rule.setContent { HudTheme(Settings(), 12, null) { IndexScreen(apps, Settings(), emptyMap(), { null }, {}, {}, {}, {}, onSettings = { opened = true }) } }
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("indexSettings"))
        rule.onNodeWithTag("indexSettings").performClick()
        rule.runOnIdle { assertTrue(opened) }
    }

    @Test fun creatorCardOpensKoFiAndCoffee() {
        val opened = mutableListOf<String>()
        val links = object : UriHandler { override fun openUri(uri: String) { opened += uri } }
        rule.setContent { HudTheme(Settings(), 12, null) { CompositionLocalProvider(LocalUriHandler provides links) { CreatorCard() } } }
        rule.onNodeWithTag("support_KO-FI").performClick()
        rule.onNodeWithTag("support_COFFEE").performClick()
        rule.runOnIdle { assertEquals(listOf("https://ko-fi.com/tachyonos", "https://buymeacoffee.com/Tachyonos"), opened) }
    }
}
