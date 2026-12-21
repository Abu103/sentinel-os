package dev.tachyon.sentinel.ui.theme

import androidx.compose.ui.graphics.Color
import dev.tachyon.sentinel.data.AutoBy
import dev.tachyon.sentinel.data.FontId
import dev.tachyon.sentinel.data.Night
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Theme
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ThemeTest {
    private val schedule = Settings(theme = Theme.AUTO, autoBy = AutoBy.SCHEDULE)

    @Test fun autoScheduleSwitchesAt7And19() {
        assertEquals(false, isLight(schedule, 6, systemDark = false))
        assertEquals(true, isLight(schedule, 7, systemDark = true))
        assertEquals(true, isLight(schedule, 18, systemDark = true))
        assertEquals(false, isLight(schedule, 19, systemDark = false))
    }

    @Test fun autoSystemFollowsDeviceSetting() {
        val s = Settings(theme = Theme.AUTO)
        assertEquals(false, isLight(s, 12, systemDark = true))
        assertEquals(true, isLight(s, 12, systemDark = false))
        assertEquals(false, isLight(Settings(theme = Theme.DARK), 12, systemDark = false))
        assertEquals(true, isLight(Settings(theme = Theme.LIGHT), 0, systemDark = true))
    }

    @Test fun whiteAccentFlipsInLight() {
        val white = Settings(accent = 0xFFFBFAF2)
        assertEquals(Color(0xFF111111), effectiveAccent(white, light = true))
        assertEquals(Color(0xFFFBFAF2), effectiveAccent(white, light = false))
        assertEquals(Color(0xFFFF5A60), effectiveAccent(Settings(), light = true))
    }

    @Test fun nightModeRunsAcrossMidnightOrAlways() {
        val sched = Settings(night = Night.SCHEDULE, nightFrom = 22, nightTo = 7)
        assertTrue(isNight(sched, 23)); assertTrue(isNight(sched, 3)); assertTrue(!isNight(sched, 7)); assertTrue(!isNight(sched, 21))
        assertTrue(isNight(Settings(night = Night.ON), 12)); assertTrue(!isNight(Settings(), 23))
        assertTrue(isNight(Settings(night = Night.SCHEDULE, nightFrom = 1, nightTo = 5), 2))
    }

    @Test fun nightRedStaysReadableOnBlack() {
        assertTrue(contrast(NightTokens.fg, NightTokens.bg) >= 4.5)
        assertTrue(contrast(NightTokens.dim, NightTokens.bg) >= 3.0)
    }

    @Test fun contrastMatchesWcag() {
        assertEquals(21.0, contrast(Color.Black, Color.White), 0.01)
        assertTrue(contrast(Color(0xFFFF5A60), Color(0xFF050505)) >= 4.5)
    }

    @Test fun presetPaletteIsReadable() {
        for (t in listOf(DarkTokens, LightTokens)) for (bg in listOf(t.bg, t.panel)) for (fg in listOf(t.fg, t.dim, t.mute, t.soft))
            assertTrue(contrast(fg, bg) >= 4.5, "$fg on $bg")
    }

    @Test fun missingCustomFontFallsBack() {
        assertEquals(FontId.MICHROMA, resolveFont(FontId.CUSTOM, File("gone.ttf"), { it.exists() }, FontId.MICHROMA))
        assertEquals(FontId.SHARE, resolveFont(FontId.CUSTOM, null, { true }, FontId.SHARE))
        assertEquals(FontId.CUSTOM, resolveFont(FontId.CUSTOM, File("x.ttf"), { true }, FontId.SHARE))
        assertEquals(FontId.INTER, resolveFont(FontId.INTER, null, { false }, FontId.SHARE))
    }
}

class PaletteTest {
    @Test fun sentinelPresetsComeFirstThenCatppuccin() {
        assertEquals("SENTINEL", Palettes.first().name)
        val mocha = Palettes.first { it.name == "CATPPUCCIN · MOCHA" }
        assertEquals(14, mocha.colors.size)
        assertEquals(0xFFCBA6F7, mocha.colors.first { it.first == "MAUVE" }.second)
        assertEquals(setOf("LATTE", "FRAPPÉ", "MACCHIATO", "MOCHA"), Palettes.filter { it.name.startsWith("CATPPUCCIN") }.map { it.name.substringAfter("· ") }.toSet())
    }

    @Test fun paletteOfFindsTheGroupHoldingTheAccent() {
        assertEquals("DRACULA", paletteOf(0xFFBD93F9)?.name)
        assertEquals(null, paletteOf(0xFF123456))
    }
}

class PaletteThemeTest {
    @Test fun themedPalettesRepaintTheSurfaces() {
        assertEquals(Color(0xFF2E3440), tokensFor(Settings(palette = "NORD"), light = false).bg)
        assertEquals(DarkTokens, tokensFor(Settings(), light = false))
        assertEquals(null, Palettes.first().dark)
    }

    @Test fun everyPaletteHasALightAndADarkSide() {
        assertEquals(Color(0xFFECEFF4), tokensFor(Settings(palette = "NORD"), light = true).bg)
        assertEquals(Color(0xFF1E1E2E), tokensFor(Settings(palette = "CATPPUCCIN · LATTE"), light = false).bg)
        assertEquals(Color(0xFFEFF1F5), tokensFor(Settings(palette = "CATPPUCCIN · MOCHA"), light = true).bg)
        assertEquals(true, Palettes.drop(1).all { it.dark != null && it.light != null })
        assertEquals(false, isLight(Settings(palette = "CATPPUCCIN · LATTE", theme = Theme.DARK), 12, systemDark = true))
    }

    @Test fun catppuccinSwapsToTheMatchingFlavorAccent() {
        assertEquals(Color(0xFF8839EF), effectiveAccent(Settings(accent = 0xFFCBA6F7, palette = "CATPPUCCIN · MOCHA"), light = true))
        assertEquals(Color(0xFFCBA6F7), effectiveAccent(Settings(accent = 0xFF8839EF, palette = "CATPPUCCIN · LATTE"), light = false))
    }

    @Test fun lightAccentsStayReadable() {
        val s = Settings(accent = 0xFF8FBCBB, palette = "NORD")
        assertTrue(contrast(effectiveAccent(s, light = true), tokensFor(s, light = true).bg) >= 3.0)
        assertEquals(Color(0xFF8FBCBB), effectiveAccent(s, light = false))
    }

    @Test fun pickingAColorSetsThePaletteOrClearsIt() {
        val nord = Palettes.first { it.name == "NORD" }
        assertEquals(Settings(accent = 0xFF88C0D0, palette = "NORD"), pick(Settings(), nord, 0xFF88C0D0))
        assertEquals(Settings(accent = 0xFFFF5A60), pick(Settings(palette = "NORD"), Palettes.first(), 0xFFFF5A60))
    }

    @Test fun herbPalettesReadOnBothSides() {
        val herbs = Palettes.filter { it.name.startsWith("HERB ") }
        assertEquals(listOf(1924, 1959, 2132, 2102, 1873, 2254, 1668).map { "HERB $it" }, herbs.map { it.name })
        for (p in herbs) for ((_, hex) in p.colors) for (light in listOf(false, true)) {
            val s = Settings(palette = p.name, accent = hex)
            val accent = paletteAccent(s, light) ?: error("${p.name} has no accent")
            assertTrue(contrast(accent, tokensFor(s, light).bg) >= 3.0, "${p.name} ${hex.toString(16)} light=$light")
        }
    }
}

class SwitchTest {
    private val light = Color(0xFFFBFAF2); private val dark = Color(0xFF050505)

    @Test fun theRingStandsOutOnEveryTrack() {
        // white accent: a dark ring; the dark off track: a light ring; the red accent: dark reads better than off-white
        assertEquals(dark, dev.tachyon.sentinel.ui.settings.switchRing(Color(0xFFFBFAF2), light, dark))
        assertEquals(light, dev.tachyon.sentinel.ui.settings.switchRing(Color(0xFF1A1A1A), light, dark))
        assertEquals(dark, dev.tachyon.sentinel.ui.settings.switchRing(Color(0xFFFF5A60), light, dark))
    }

    @Test fun mossyLeadsWithMatchaOnDeepGreen() {
        val mossy = Palettes.first { it.name == "MOSSY" }
        assertEquals("MATCHA" to 0xFFA9C93E, mossy.colors.first())
        val s = pick(Settings(), mossy, 0xFFA9C93E)
        assertEquals(Color(0xFF0F2A12), tokensFor(s, light = false).bg)
        assertEquals(Color(0xFFFFF4E6), tokensFor(s, light = true).bg)
        // the bright green stays itself on the deep side and turns to its darker twin on the cream one
        assertEquals(Color(0xFFA9C93E), paletteAccent(s, light = false))
        assertEquals(Color(0xFF5E7A10), paletteAccent(s, light = true))
    }

    @Test fun aPaletteBringsItsOwnPairAndOthersGetTheFurthestHue() {
        val mossy = Palettes.first { it.name == "MOSSY" }
        assertEquals(0xFFFF4F6D, pairFor(mossy, 0xFFA9C93E))
        assertEquals(0xFFA9C93E, pairFor(mossy, 0xFFFF4F6D))
        // MOCHA's GREEN is not half of its pair: its partner is the accent furthest round the wheel, never itself
        val mocha = Palettes.first { it.name == "CATPPUCCIN · MOCHA" }
        assertTrue(pairFor(mocha, 0xFFA6E3A1) != 0xFFA6E3A1)
    }

    @Test fun theSecondAccentIsOnlyThereWhenAskedFor() {
        val loud = Settings(palette = "LOUD", accent = 0xFFE2241F)
        assertEquals(null, secondAccent(loud, light = false))
        assertEquals(Color(0xFFF0ECE4), secondAccent(loud.copy(twoAccents = true), light = false))
        // a second picked by hand wins over the pair, and picking a first accent again brings the pair back
        assertEquals(Color(0xFFE2241F), secondAccent(loud.copy(twoAccents = true, accent2 = 0xFFE2241F), light = false))
        assertEquals(null, pick(loud.copy(accent2 = 0xFF111111), Palettes.first { it.name == "LOUD" }, 0xFFE2241F).accent2)
    }

    @Test fun everyNewPaletteHasBothSidesAndAPair() {
        val names = listOf("CLOUD", "SHADES", "JET STREAM", "NOIR", "SATOSHI", "NOT YELLOW", "LOUD", "GRAPHIC GARDEN", "HOMETEAM", "ROSE", "AMBER", "VOLT", "NEBULA", "INDIGO")
        for (n in names) {
            val p = Palettes.first { it.name == n }
            assertTrue(p.dark != null && p.light != null && p.pair != null, n)
            for (t in listOfNotNull(p.dark, p.light)) assertTrue(contrast(t.dim, t.bg) >= 4.5, n)
        }
    }

    @Test fun oledTurnsTheBackgroundBlack() {
        val t = tokensFor(Settings(palette = "SATOSHI"), light = false).oled(Color(SENTINEL_RED))
        assertEquals(Color.Black, t.bg)
        assertEquals(Color(0xFFFFFFFF), t.fg)
    }

    // on pure black the panels would vanish, so they get a faint accent outline; without OLED they keep their own
    @Test fun oledOutlinesPanelsInTheAccent() {
        val plain = tokensFor(Settings(), light = false); val oled = plain.oled(Color(SENTINEL_RED))
        assertEquals(Color(SENTINEL_RED).copy(alpha = .24f), oled.edge)
        assertEquals(oled.edge, oled.edgeOr(Color.White))
        assertEquals(Color.White, plain.edgeOr(Color.White))
    }

    @Test fun favoritesResolveInStarOrderAndWearWithTheirFirstAccent() {
        val s = Settings(favPalettes = listOf("VOLT", "GONE", "SENTINEL"), palette = "VOLT", accent = 0xFFD1FF00)
        val favs = favorites(s)
        // a palette that no longer exists drops out
        assertEquals(listOf("VOLT", "SENTINEL"), favs.map { it.key })
        assertEquals(listOf(true, false), favs.map { it.worn })
        val worn = favs[1].wear(s)
        assertEquals("", worn.palette)
        assertEquals(SENTINEL_RED, worn.accent)
    }
}
