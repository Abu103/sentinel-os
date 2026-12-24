package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsSearchTest {
    private val signals = "SIGNALS NOTIFICATIONS ON HOME notifications badges preview text silent run do not disturb dnd mute quiet"
    private val display = "DISPLAY THEME, NIGHT MODE AND MOTION night mode red dim schedule theme dark light auto motion animation"

    @Test fun accentsDontMatter() {
        assertTrue(searchMatches("icones", "ÍCONES"))
        assertTrue(searchMatches("ícones", "ICONS ICONES"))
    }

    @Test fun describingASettingFindsIt() {
        assertTrue(searchMatches("don't disturb", signals))
        assertTrue(searchMatches("Don’t disturb me", signals))
        assertTrue(searchMatches("quiet mode", signals + " mode"))
        assertTrue(searchMatches("make it red at night", display))
        assertTrue(searchMatches("notification", signals))
    }

    @Test fun typosAndPluralsStillFind() {
        assertTrue(searchMatches("notifcations", signals))
        assertTrue(searchMatches("badge", signals))
        assertTrue(searchMatches("animations", display))
    }

    @Test fun unrelatedWordsDoNot() {
        assertFalse(searchMatches("weather", signals))
        assertFalse(searchMatches("red disturb", signals))
    }
}
