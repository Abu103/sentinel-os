package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ThemeCodeTest {
    private val look = Settings(face = Face.RADAR, accent = 0xFF3AD6E0, palette = "NORD", font = FontId.ORBITRON, wallpaper = Wallpaper.LANES, wpAccent = true, night = Night.SCHEDULE)

    @Test fun aCodeCarriesTheLookAndNothingElse() {
        val code = themeCode(look.copy(unitId = "ACE-07", favs = listOf("a/b#0"), wxCity = "Recife"))
        assertTrue(code.startsWith("SN3-") && code.length < 40, code)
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
        assertEquals(AppLook.PAPER, applyThemeCode(Settings(), themeCode(Settings(look = AppLook.PAPER)))?.look)
        assertEquals(listOf("SOFT", "CLASSIC", "PAPER"), AppLook.entries.map { it.name })
    }

    @Test fun ownImagesAndFontsStayHome() {
        val worn = applyThemeCode(Settings(), themeCode(Settings(wallpaper = Wallpaper.CUSTOM, font = FontId.CUSTOM)))
        assertEquals(Wallpaper.NONE, worn?.wallpaper); assertEquals(FontId.MICHROMA, worn?.font)
    }

    @Test fun oldCodesStillWork() {
        assertEquals(applyThemeCode(Settings(), themeCode(look)), applyThemeCode(Settings(), themeCodeV1(look)))
        assertEquals(applyThemeCode(Settings(), themeCode(look)), applyThemeCode(Settings(), themeCodeV2(look)))
    }

    // a real SN2 code from Ace's phone: 214 characters then, a fraction of that now, and the same look either way
    @Test fun aBusyLookFitsInAShortCode() {
        val old = "SN2-NZFLC8IwEIT_y5wXaa1e9lZsCoFWoVbQo4IFXyj4VvzvTpKGXL7NTjaTyRdraJgp2EC_vQdNk0R6E5pm5NY0tZ3SWWhFO6HyPoPOWwvox_ZoKmtKX_wEW-jNJYqOl_sUBDvoMBPsoWPBgftd6hY7p6g-R7iwHfMWXN2Q_s2CG6vwcsHdcVmSHu6EnU-IT2gyoKUXdCR4x5kfKtomX1FB_1i6QHJC-DrB0XE1WxTk0mltZebkglzbpvEi440xpN8f"
        val worn = applyThemeCode(Settings(), old)!!
        val code = themeCode(worn)
        assertTrue(code.length < 70, code)
        // only the face in use brings its size along
        assertEquals(worn.copy(faceSizes = mapOf(Face.ROLL to 130)), applyThemeCode(Settings(), code))
    }

    // SN3 stores a choice as its place in its list, so these lists may only grow at the end
    @Test fun choicesKeepTheirPlaces() {
        val faces = "ORBIT DIAL BLOCK TAPE WORDS BINARY SEGMENT TERMINAL MATRIX ROLL SLAB RADAR ECLIPSE RELIEF COORD".split(" ")
        assertEquals(faces, Face.entries.take(faces.size).map { it.name })
    }

    @Test fun aPaletteOfYourOwnTravelsInAShortCode() {
        val mine = MyPalette("VIOLET", Colors5(0xFF020208, 0xFF070C18, 0xFFEEF0FF, 0xFF8C93E0, 0xFF5864FF))
        val s = look.copy(palette = mine.key, myPalettes = listOf(mine), accent2 = 0xFF67017A, twoAccents = true, uiIcons = UiIcons.DUOTONE)
        val code = themeCode(s)
        assertTrue(code.length < themeCodeV1(s).length * 2 / 3, code)
        val worn = applyThemeCode(Settings(), code)
        assertEquals(listOf(mine), worn?.myPalettes); assertEquals(0xFF67017A, worn?.accent2); assertEquals(UiIcons.DUOTONE, worn?.uiIcons)
    }

    @Test fun aCodeCarriesScheduledLooksAndTheirCustomPalettes() {
        val mine = MyPalette("VIOLET", Colors5(0xFF020208, 0xFF070C18, 0xFFEEF0FF, 0xFF8C93E0, 0xFF5864FF))
        val slots = listOf(LookSlot(7, mine.key, Theme.LIGHT, Wallpaper.RINGS), LookSlot(22, "MATERIAL YOU", Theme.DARK, Wallpaper.CUSTOM))
        val s = look.copy(myPalettes = listOf(mine), lookSlots = slots)
        val code = themeCode(s)
        assertTrue(code.startsWith("SN3-") && code.length < 260, code)
        val worn = applyThemeCode(Settings(), code)!!
        assertEquals(listOf(LookSlot(7, mine.key, Theme.LIGHT, Wallpaper.RINGS), LookSlot(22, "MATERIAL YOU", Theme.DARK, Wallpaper.NONE)), worn.lookSlots)
        assertEquals(listOf(mine), worn.myPalettes)
        assertEquals(applyThemeCode(Settings(), code), applyThemeCode(Settings(), themeCodeV2(s)))
    }

    @Test fun anythingElseIsNotACode() {
        assertNull(applyThemeCode(Settings(), "hello"))
        assertNull(applyThemeCode(Settings(), "SNTL1-!!!"))
        assertNull(applyThemeCode(Settings(), "SN2-!!!"))
    }
}
