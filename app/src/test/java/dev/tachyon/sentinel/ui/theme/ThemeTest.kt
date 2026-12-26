package dev.tachyon.sentinel.ui.theme

import androidx.compose.ui.graphics.Color
import dev.tachyon.sentinel.data.AutoBy
import dev.tachyon.sentinel.data.AppLook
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

    @Test fun highContrastStrengthensDimsAndEdges() {
        val h = DarkTokens.highContrast()
        assertEquals(DarkTokens.bg, h.bg); assertEquals(DarkTokens.fg, h.fg)
        assertTrue(contrast(h.dim, h.bg) > contrast(DarkTokens.dim, DarkTokens.bg))
        assertTrue(contrast(h.mute, h.bg) > contrast(DarkTokens.mute, DarkTokens.bg))
        assertEquals(h.fg, h.ink)
        assertTrue(h.edge.alpha > 0f)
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

    @Test fun paperLookUsesItsWarmTokens() {
        val s = Settings(look = AppLook.PAPER, palette = "NORD")
        assertEquals(PaperTokens, tokensFor(s, light = false))
        assertEquals(PaperTokens, tokensFor(s, light = true))
        assertEquals(PaperTokens.bg, tokensFor(s, false).bg)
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
        assertEquals(listOf(2132, 2102, 1668).map { "HERB $it" }, herbs.map { it.name })
        for (p in herbs) for ((_, hex) in p.colors) for (light in listOf(false, true)) {
            val s = Settings(palette = p.name, accent = hex)
            val accent = paletteAccent(s, light) ?: error("${p.name} has no accent")
            assertTrue(contrast(accent, tokensFor(s, light).bg) >= 3.0, "${p.name} ${hex.toString(16)} light=$light")
        }
    }

    @Test fun limelightReadsOnBothSides() {
        val p = Palettes.first { it.name == "LIMELIGHT" }
        for ((_, hex) in p.colors) for (light in listOf(false, true)) {
            val s = Settings(palette = p.name, accent = hex); val t = tokensFor(s, light)
            assertTrue(contrast(paletteAccent(s, light)!!, t.bg) >= 3.0, "${hex.toString(16)} light=$light")
            assertTrue(contrast(t.fg, t.bg) >= 4.5 && contrast(t.dim, t.bg) >= 3.0, "text light=$light")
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

    @Test fun aPaletteBringsItsOwnPairAndOthersGetTheFurthestHue() {
        val ayu = Palettes.first { it.name == "AYU" }
        assertEquals(0xFF59C2FF, pairFor(ayu, 0xFFE6B450))
        assertEquals(0xFFE6B450, pairFor(ayu, 0xFF59C2FF))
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
        val names = listOf("CLOUD", "SHADES", "JET STREAM", "SATOSHI", "NOT YELLOW", "LOUD", "GRAPHIC GARDEN", "HOMETEAM", "AMBER", "NEBULA", "INDIGO",
            "OXOCARBON", "KANAGAWA", "MOONFLY", "POIMANDRES", "AYU", "VITESSE", "EVERBLUSH")
        for (n in names) {
            val p = Palettes.first { it.name == n }
            assertTrue(p.dark != null && p.light != null && p.pair != null, n)
            for (t in listOfNotNull(p.dark, p.light)) assertTrue(contrast(t.dim, t.bg) >= 4.5, n)
        }
    }

    @Test fun ayuWearsItsOwnLightAccents() {
        val s = Settings(palette = "AYU", accent = 0xFFE6B450)
        assertEquals(Color(0xFFE6B450), paletteAccent(s, light = false))
        assertTrue(contrast(paletteAccent(s, light = true)!!, tokensFor(s, light = true).bg) >= 3.0)
    }

    @Test fun oledTurnsTheBackgroundBlack() {
        val t = tokensFor(Settings(palette = "SATOSHI"), light = false).oled(Color(SENTINEL_RED))
        assertEquals(Color.Black, t.bg)
        assertEquals(Color(0xFFFFFFFF), t.fg)
    }

    // on pure black the panels would vanish, so they get a quiet outline leaning to the accent; without OLED they keep their own
    @Test fun oledOutlinesPanelsInTheAccent() {
        val plain = tokensFor(Settings(), light = false); val oled = plain.oled(Color(SENTINEL_RED))
        assertTrue(oled.edge.red > oled.edge.blue, "the edge leans to the red accent")
        assertEquals(oled.edge, oled.edgeOr(Color.White))
        assertEquals(Color.White, plain.edgeOr(Color.White))
    }

    // every palette on OLED lands in the same place: the same step for panels and edges, and dim text readable on the black
    @Test fun oledLooksTheSameOnEveryPalette() = Palettes.filter { it.dark != null }.forEach { p ->
        val t = p.dark!!.oled(Color(p.colors.first().second or 0xFF000000))
        assertTrue(contrast(t.panel, Color.Black) in 1.2..1.32, "${p.name} panel ${contrast(t.panel, Color.Black)}")
        assertTrue(contrast(t.dim, Color.Black) >= 4.5, "${p.name} dim text ${contrast(t.dim, Color.Black)}")
        assertTrue(contrast(t.edge, Color.Black) in 1.5..1.62, "${p.name} edge ${contrast(t.edge, Color.Black)}")
    }

    @Test fun darkAccentsAreLiftedOnBlack() {
        assertTrue(contrast(liftOnBlack(Color(0xFF004A80)), Color.Black) >= 3.0)
        assertEquals(Color(SENTINEL_RED), liftOnBlack(Color(SENTINEL_RED)))
    }

    @Test fun favoritesResolveInStarOrderAndWearWithTheirFirstAccent() {
        val s = Settings(favPalettes = listOf("NORD", "GONE", "SENTINEL"), palette = "NORD", accent = 0xFF8FBCBB)
        val favs = favorites(s)
        // a palette that no longer exists drops out
        assertEquals(listOf("NORD", "SENTINEL"), favs.map { it.key })
        assertEquals(listOf(true, false), favs.map { it.worn })
        val worn = favs[1].wear(s)
        assertEquals("", worn.palette)
        assertEquals(SENTINEL_RED, worn.accent)
    }
}
