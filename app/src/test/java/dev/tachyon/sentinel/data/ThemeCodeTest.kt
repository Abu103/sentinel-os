package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ThemeCodeTest {
    private val look = Settings(face = Face.RADAR, accent = 0xFF3AD6E0, palette = "NORD", font = FontId.ORBITRON, wallpaper = Wallpaper.LANES, wpAccent = true, night = Night.SCHEDULE)

    @Test fun aCodeCarriesTheLookAndNothingElse() {
        val code = themeCode(look.copy(unitId = "ACE-07", favs = listOf("a/b#0"), wxCity = "Recife"))
        assertTrue(code.startsWith("SN2-") && code.length < 90, code)
        val mine = Settings(unitId = "TACHY-01", favs = listOf("x/y#0"))
        val worn = applyThemeCode(mine, " $code\n")
        assertEquals(mine.copy(face = Face.RADAR, accent = 0xFF3AD6E0, palette = "NORD", font = FontId.ORBITRON, wallpaper = Wallpaper.LANES, wpAccent = true, night = Night.SCHEDULE), worn)
    }

    @Test fun aCodeCarriesThePlayerLook() {
        assertEquals(PlayerLook.CLASSIC, Settings().playerLook)
        assertEquals(PlayerLook.IMMERSE, applyThemeCode(Settings(), themeCode(Settings(playerLook = PlayerLook.IMMERSE)))?.playerLook)
    }

    @Test fun aCodeCarriesTheAppLook() {
        assertEquals(AppLook.SOFT, Settings().look)
        assertEquals(AppLook.CLASSIC, applyThemeCode(Settings(), themeCode(Settings(look = AppLook.CLASSIC)))?.look)
    }

    @Test fun ownImagesAndFontsStayHome() {
        val worn = applyThemeCode(Settings(), themeCode(Settings(wallpaper = Wallpaper.CUSTOM, font = FontId.CUSTOM)))
        assertEquals(Wallpaper.NONE, worn?.wallpaper); assertEquals(FontId.MICHROMA, worn?.font)
    }

    @Test fun oldCodesStillWork() {
        assertEquals(applyThemeCode(Settings(), themeCode(look)), applyThemeCode(Settings(), themeCodeV1(look)))
    }

    @Test fun aPaletteOfYourOwnTravelsInAShortCode() {
        val mine = MyPalette("VIOLET", Colors5(0xFF020208, 0xFF070C18, 0xFFEEF0FF, 0xFF8C93E0, 0xFF5864FF))
        val s = look.copy(palette = mine.key, myPalettes = listOf(mine), accent2 = 0xFF67017A, twoAccents = true, uiIcons = UiIcons.DUOTONE)
        val code = themeCode(s)
        assertTrue(code.length < themeCodeV1(s).length * 2 / 3, code)
        val worn = applyThemeCode(Settings(), code)
        assertEquals(listOf(mine), worn?.myPalettes); assertEquals(0xFF67017A, worn?.accent2); assertEquals(UiIcons.DUOTONE, worn?.uiIcons)
    }

    @Test fun anythingElseIsNotACode() {
        assertNull(applyThemeCode(Settings(), "hello"))
        assertNull(applyThemeCode(Settings(), "SNTL1-!!!"))
        assertNull(applyThemeCode(Settings(), "SN2-!!!"))
    }
}
