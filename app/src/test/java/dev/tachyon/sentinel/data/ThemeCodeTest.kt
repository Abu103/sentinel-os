package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ThemeCodeTest {
    private val look = Settings(face = Face.RADAR, accent = 0xFF3AD6E0, palette = "NORD", font = FontId.ORBITRON, wallpaper = Wallpaper.LANES, wpAccent = true, night = Night.SCHEDULE)

    @Test fun aCodeCarriesTheLookAndNothingElse() {
        val code = themeCode(look.copy(unitId = "ACE-07", favs = listOf("a/b#0"), wxCity = "Recife"))
        assertTrue(code.startsWith("SNTL1-") && code.length < 200, code)
        val mine = Settings(unitId = "TACHY-01", favs = listOf("x/y#0"))
        val worn = applyThemeCode(mine, " $code\n")
        assertEquals(mine.copy(face = Face.RADAR, accent = 0xFF3AD6E0, palette = "NORD", font = FontId.ORBITRON, wallpaper = Wallpaper.LANES, wpAccent = true, night = Night.SCHEDULE), worn)
    }

    @Test fun aCodeCarriesThePlayerLook() {
        assertEquals(PlayerLook.CLASSIC, Settings().playerLook)
        assertEquals(PlayerLook.IMMERSE, applyThemeCode(Settings(), themeCode(Settings(playerLook = PlayerLook.IMMERSE)))?.playerLook)
    }

    @Test fun ownImagesAndFontsStayHome() {
        val worn = applyThemeCode(Settings(), themeCode(Settings(wallpaper = Wallpaper.CUSTOM, font = FontId.CUSTOM)))
        assertEquals(Wallpaper.NONE, worn?.wallpaper); assertEquals(FontId.MICHROMA, worn?.font)
    }

    @Test fun anythingElseIsNotACode() {
        assertNull(applyThemeCode(Settings(), "hello"))
        assertNull(applyThemeCode(Settings(), "SNTL1-!!!"))
    }
}
