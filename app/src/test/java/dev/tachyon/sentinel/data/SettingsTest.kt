package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsTest {
    @Test fun defaultsMatchMockup() {
        val s = Settings()
        assertEquals(Face.ORBIT, s.face)
        assertEquals(0xFFFF5A60, s.accent)
        assertEquals(listOf(Readout.PWR, Readout.NOTIF, Readout.NET), s.slots)
        assertEquals("USER-01", s.unitId)
        assertEquals(Action.INDEX, s.swipeUp)
        assertEquals(Action.QUICK, s.hold)
    }

    @Test fun roundTrip() {
        val s = Settings(face = Face.SLAB, favs = listOf("a/b#0"), labels = mapOf("a/b#0" to "WORK MAIL"), wpDim = 0.7f)
        assertEquals(s, decodeSettings(encodeSettings(s)))
    }

    @Test fun decodesOldAndUnknownKeys() {
        val s = decodeSettings("""{"face":"TAPE","legacyThing":1}""")
        assertEquals(Settings(face = Face.TAPE), s)
    }

    // 1.2: the SENTINEL red is #FF5A60; a phone that had the old red gets the new one
    @Test fun oldRedLoadsAsTheNewRed() {
        assertEquals(0xFFFF5A60, decodeSettings("""{"accent":4293210669}""").accent)
    }

    // 1.2: the wallpaper also goes on Android's home screen unless LAUNCHER ONLY is picked; on by default, for old settings too
    @Test fun systemHomeWallpaperIsOnByDefault() {
        assertEquals(true, Settings().wpSystem)
        assertEquals(true, decodeSettings("""{"wallpaper":"TOPO"}""").wpSystem)
        assertEquals(false, decodeSettings(encodeSettings(Settings(wpSystem = false))).wpSystem)
    }

    // 1.2: night mode, silent run, music-reactive wallpaper, the next-event line and the boot sequence
    @Test fun newOptionsStartQuietAndKeep() {
        val d = Settings()
        assertEquals(Night.OFF, d.night); assertEquals(false, d.silent); assertEquals(false, d.wpReact); assertEquals(false, d.nextLine); assertEquals(true, d.boot)
        val s = Settings(night = Night.SCHEDULE, nightFrom = 21, nightTo = 6, silent = true, wpReact = true, nextLine = true, boot = false, doubleTap = Action.SILENT,
            slots = listOf(Readout.UV, Readout.HDG, Readout.NEXT))
        assertEquals(s, decodeSettings(encodeSettings(s)))
    }

    // 1.3: ten palettes left; whoever wore one gets the closest kept, and its star moves along
    @Test fun cutPalettesMoveToTheirReplacement() {
        val s = decodeSettings("""{"palette":"ONE DARK","accent":4292897909,"accent2":4288201593,"favPalettes":["ONE DARK","TOKYO NIGHT","MOSSY","NORD"]}""")
        assertEquals("TOKYO NIGHT", s.palette); assertEquals(0xFF7AA2F7, s.accent); assertEquals(null, s.accent2)
        assertEquals(listOf("TOKYO NIGHT", "SENTINEL", "NORD"), s.favPalettes)
        val gruv = decodeSettings("""{"palette":"GRUVBOX","accent":4294634804}""")
        assertEquals("", gruv.palette); assertEquals(0xFFFF5A60, gruv.accent)
        assertEquals("NORD", decodeSettings("""{"palette":"NORD"}""").palette)
    }

    // 1.3: FUEL left the readouts and the TODAY icons are called SENTINEL; nothing else in the settings is lost
    @Test fun fuelAndTodayLoadUnderTheirNewNames() {
        val s = decodeSettings("""{"slots":["PWR","FUEL","WX"],"uiIcons":"TODAY","unitId":"ACE-07"}""")
        assertEquals(listOf(Readout.PWR, Readout.NOTIF, Readout.WX), s.slots)
        assertEquals(listOf(Readout.PWR, Readout.HDG, Readout.WX), decodeSettings("""{"slots":["FUEL","HDG","WX"]}""").slots)
        assertEquals(UiIcons.SENTINEL, s.uiIcons); assertEquals("ACE-07", s.unitId)
    }

    @Test fun skyReadoutsAskForWeather() {
        assertEquals(false, Settings().needsWeather)
        assertEquals(true, Settings(slots = listOf(Readout.PWR, Readout.UV, Readout.NET)).needsWeather)
        assertEquals(true, Settings(weather = WxMode.LINE).needsWeather)
    }

    // 1.2: four new wallpapers and an accent switch for them; 1.1 settings load with the accent off
    @Test fun newWallpapersAndTheirAccentKeep() {
        assertEquals(false, decodeSettings("""{"wallpaper":"TRACE","wpBlur":4}""").wpAccent)
        val s = Settings(wallpaper = Wallpaper.LANES, wpAccent = true)
        assertEquals(s, decodeSettings(encodeSettings(s)))
    }

    // Tektur and Quantico left in 1.1: a phone that used one gets the default typeface;
    // Major Mono came back in 1.3 for the clock only, so labels set to it before 1.1 get the default too
    @Test fun removedTypefacesLoadAsTheDefault() {
        assertEquals(FontId.MICHROMA, decodeSettings("""{"font":"TEKTUR"}""").font)
        assertEquals(FontId.SHARE, decodeSettings("""{"body":"MAJOR"}""").body)
        assertEquals(Face.DIAL, decodeSettings("""{"font":"QUANTICO","face":"DIAL"}""").face)
        assertEquals(FontId.MICHROMA, decodeSettings("""{"font":"VT323"}""").font)
        assertEquals(FontId.NUNITO, decodeSettings("""{"font":"NUNITO","body":"NUNITO"}""").body)
    }

    @Test fun theOldWhiteAccentBecomesTheNewOne() = assertEquals(0xFFFBFAF2, decodeSettings("""{"accent":${0xFFE8E8E8}}""").accent)

    // nothing saved is a fresh install: defaults, plus the welcome tour still to see
    @Test fun aRemovedVisualizerStyleLoadsBars() = assertEquals(VizStyle.BARS, decodeSettings("""{"vizStyle":"GLOW"}""").vizStyle)

    @Test fun aDoubleTapThatLockedOpensSignals() = assertEquals(Action.SIGNALS, decodeSettings("""{"doubleTap":"LOCK"}""").doubleTap)

    @Test fun decodesNullAsDefaults() = assertEquals(Settings(toured = false), decodeSettings(null))

    @Test fun corruptJsonFallsBackToDefaults() = assertEquals(Settings(), decodeSettings("{oops"))

    @Test fun unknownEnumValueOnlyResetsThatField() {
        val s = decodeSettings("""{"face":"HOLO","unitId":"X-9","hidden":["a/b#0"]}""")
        assertEquals(Face.ORBIT, s.face)
        assertEquals("X-9", s.unitId)
        assertEquals(listOf("a/b#0"), s.hidden)
    }

    @Test fun feedbackAndBarsDefaults() {
        val s = Settings()
        assertEquals(true, s.haptics)
        assertEquals(true, s.sound)
        assertEquals(false, s.hideStatusBar)
        assertEquals(false, s.hideNavBar)
    }

    @Test fun headerStylesDefaultFullAndOldHiddenHeaderLoadsOff() {
        assertEquals(HeaderStyle.FULL, Settings().headerStyle)
        assertEquals(HeaderStyle.OFF, decodeSettings("""{"showHeader":false}""").headerStyle)
        assertEquals(HeaderStyle.FULL, decodeSettings("""{"showHeader":true}""").headerStyle)
        assertEquals(HeaderStyle.MINIMAL, decodeSettings("""{"headerStyle":"MINIMAL"}""").headerStyle)
        assertEquals(HeaderStyle.FULL, decodeSettings("""{"showHeader":false,"headerStyle":"FULL"}""").headerStyle)
        val s = Settings(headerStyle = HeaderStyle.MINIMAL)
        assertEquals(s, decodeSettings(encodeSettings(s)))
    }

    @Test fun textSizeAndHighContrastDefaults() {
        assertEquals(100, Settings().textSize)
        assertEquals(false, Settings().highContrast)
    }

    @Test fun filmGrainDefaultsOff() {
        assertEquals(false, Settings().grain)
    }

    @Test fun signalDefaults() {
        assertEquals(true, Settings().badges)
        assertEquals(true, Settings().previews)
        assertEquals(emptyMap(), Settings().categories)
    }

    @Test fun weatherStartsOffInCelsiusFollowingTheLocation() {
        assertEquals(WxMode.OFF, Settings().weather)
        assertEquals(WxUnit.C, Settings().wxUnit)
        assertEquals("", Settings().wxCity)
    }

    @Test fun identityDefaultsKeepTheOriginalHeader() {
        val s = Settings()
        assertEquals("SEC_HOME RCN.002", s.unitSub); assertEquals("LIVE", s.statusWord)
        assertEquals(true, s.headerSecs && s.headerStatus && s.hatch)
    }

    @Test fun newOptionDefaults() {
        assertEquals(WxSource.BEST, Settings().wxSource)
        assertEquals(AlphaMode.TOUCH, Settings().alphabet)
        assertEquals(BarStyle.CLASSIC, Settings().barStyle)
    }

    @Test fun dockIconsStartBiggerAndResize() {
        assertEquals(IconSize.L, Settings().iconSize)
        assertEquals(listOf(38, 46, 52, 56), IconSize.entries.map { it.dp })
    }

    @Test fun dockKeepsItsBracketsByDefault() = assertEquals(DockStyle.BRACKETS, Settings().dockStyle)

    @Test fun mediaDefaultsMatchThePrototype() {
        assertEquals(MediaMode.BAR, Settings().media)
        assertEquals(true, Settings().mediaAuto)
        assertEquals(true, Settings().mediaExpand)
    }

    // only a fresh install meets the welcome tour; an update keeps its settings and goes straight home
    @Test fun onlyAFreshInstallGetsTheTour() {
        assertEquals(false, decodeSettings(null).toured)
        assertEquals(true, decodeSettings("""{"face":"TAPE"}""").toured)
        assertEquals(false, decodeSettings(encodeSettings(Settings(toured = false))).toured)
    }

    @Test fun pinsSurviveSaving() {
        val pins = listOf(Pin("k", "pkg.parcel", 0, "Out for delivery", "14:00 to 18:00", 5, "Parcel"))
        assertEquals(pins, decodeSettings(encodeSettings(Settings(pins = pins))).pins)
    }

    @Test fun starringAPaletteTwiceUnstarsItAndNewStarsGoFirst() {
        val favs = starred(starred(emptyList(), "NORD"), "VOLT")
        assertEquals(listOf("VOLT", "NORD"), favs)
        assertEquals(listOf("NORD"), starred(favs, "VOLT"))
    }

    @Test fun dayLineAndAlbumArtAccentStartOffAndKeep() {
        assertEquals(false, Settings().dayLine)
        assertEquals(false, Settings().accentFromArt)
        assertEquals(Settings(dayLine = true), decodeSettings(encodeSettings(Settings(dayLine = true))))
        assertEquals(Settings(accentFromArt = true), decodeSettings(encodeSettings(Settings(accentFromArt = true))))
    }

    @Test fun oldFocusSwitchLoadsAsTimedFocusApps() {
        val on = decodeSettings("""{"focus":true,"focusAllow":["a/b#0","c/d#0"]}""")
        assertEquals(listOf("a/b#0", "c/d#0"), on.focusApps)
        assertEquals(0L, on.focusUntil)
        assertEquals(on, decodeSettings(encodeSettings(on)))
        assertEquals(on, decodeSettings(encodeSettings(decodeSettings(encodeSettings(on)))))
        val off = decodeSettings("""{"focus":false,"focusAllow":["a/b#0"]}""")
        assertEquals(listOf("a/b#0"), off.focusApps)
        assertEquals(0L, off.focusUntil)
        assertEquals(off, decodeSettings(encodeSettings(off)))
        val empty = decodeSettings("""{"focus":true,"focusAllow":[]}""")
        assertEquals(emptyList(), empty.focusApps)
        assertEquals(0L, empty.focusUntil)
        val kept = decodeSettings("""{"focus":true,"focusAllow":["old"],"focusApps":["new"],"focusUntil":1234}""")
        assertEquals(listOf("new"), kept.focusApps)
        assertEquals(1234L, kept.focusUntil)
    }

    @Test fun autoLaunchPauseDefaultsOnAndKeepsItsChoice() {
        assertEquals(true, Settings().autoLaunchPause)
        assertEquals(Settings(autoLaunchPause = false), decodeSettings(encodeSettings(Settings(autoLaunchPause = false))))
        assertEquals(true, decodeSettings("""{"autoLaunch":true}""").autoLaunchPause)
    }

    @Test fun oldDayNightLooksLoadAsHourSlots() {
        val s = decodeSettings("""{"palette":"BASE","theme":"DARK","nightFrom":22,"nightTo":7,"dayPalette":"DAY","nightPalette":"NIGHT","dayWallpaper":"RINGS","nightWallpaper":"STARS"}""")
        assertEquals(listOf(LookSlot(7, "DAY", Theme.DARK, Wallpaper.RINGS), LookSlot(22, "NIGHT", Theme.DARK, Wallpaper.STARS)), s.lookSlots.sortedBy { it.hour })
        val partial = decodeSettings("""{"palette":"BASE","wallpaper":"LANES","nightFrom":22,"nightTo":7,"dayWallpaper":"RINGS"}""")
        assertEquals(LookSlot(7, "BASE", Theme.DARK, Wallpaper.RINGS), lookAt(partial.lookSlots, 12))
        assertEquals(LookSlot(22, "BASE", Theme.DARK, Wallpaper.NONE), lookAt(partial.lookSlots, 23))
        val kept = decodeSettings("""{"lookSlots":[{"hour":5,"palette":"X","theme":"LIGHT"}],"dayPalette":"DAY"}""")
        assertEquals("X", lookAt(kept.lookSlots, 12)?.palette)
        val noon = Settings(lookSlots = listOf(LookSlot(12, "L", Theme.LIGHT, Wallpaper.RINGS)), wallpaper = Wallpaper.LANES)
        assertEquals(noon, decodeSettings(encodeSettings(noon)))
    }
}
