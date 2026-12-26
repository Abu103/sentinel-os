package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppearanceTest {
    private fun app(name: String, kind: AppCategory) = AppEntry("pkg.${name.lowercase()}/.Main#0", "pkg.${name.lowercase()}", name, 0, kind)

    @Test fun everyHomeHasItsOwnIndex() {
        assertEquals(IndexStyle.COLUMNS, HomeStyle.POSTER.index)
        HomeStyle.entries.filter { it != HomeStyle.POSTER }.forEach { assertEquals(it.name, it.index.name) }
    }

    @Test fun theIndexFollowsTheHomeUntilAnotherIsPicked() {
        val brief = Settings().pickHome(HomeStyle.BRIEF)
        assertEquals(IndexStyle.BRIEF, brief.indexNow)
        val picked = brief.pickIndex(IndexStyle.DECK)
        assertFalse(picked.matchIndex)
        // the picked INDEX stays through a home change while MATCH THE HOME is off
        assertEquals(IndexStyle.DECK, picked.pickHome(HomeStyle.SIGNAL).indexNow)
        assertEquals(IndexStyle.SIGNAL, picked.pickHome(HomeStyle.SIGNAL).matchHome(true).indexNow)
        // picking the home's own INDEX turns matching back on
        assertTrue(picked.pickIndex(IndexStyle.BRIEF).matchIndex)
    }

    @Test fun posterBriefAndBandsHaveNoDock() {
        assertEquals(setOf(HomeStyle.POSTER, HomeStyle.BRIEF, HomeStyle.BANDS), HomeStyle.entries.filter { it.dockless }.toSet())
        assertFalse(Settings(homeStyle = HomeStyle.BANDS).dockOn)
        assertTrue(Settings(homeStyle = HomeStyle.DECK).dockOn)
        assertFalse(Settings(homeStyle = HomeStyle.DECK, showDock = false).dockOn)
    }

    @Test fun aPhoneThatHadDashKeepsItsOtherSettings() {
        val saved = """{"homeStyle":"DASH","indexStyle":"DASH","accent":4294198070,"homeSlots":{"DASH":["ALARM","SUN","SCREEN"],"DECK":["PWR","NOTIF","STEPS","NEXT","WX","MOON"]},"homeFaces":{"DASH":"GREETING"},"homeCards":{"DASH":["MODE"]}}"""
        val s = decodeSettings(saved)
        assertEquals(HomeStyle.SENTINEL, s.homeStyle); assertEquals(IndexStyle.SENTINEL, s.indexStyle)
        assertEquals(Readout.MOON, s.slotsOf(HomeStyle.DECK)[5])
        assertEquals(4294198070, s.accent)
    }

    @Test fun stylesSurviveASaveAndLoad() {
        val s = Settings(homeStyle = HomeStyle.SIGNAL, indexStyle = IndexStyle.BANDS, matchIndex = false, hourChart = HourChart.UNLOCKS,
            classicPages = listOf(listOf("w:CLOCK@2x1", "pkg.a/.Main#0")))
            .pickHomeSlot(HomeStyle.POSTER, 0, null).pickHomeSlot(HomeStyle.DECK, 2, Readout.MOON)
        val back = decodeSettings(encodeSettings(s))
        assertEquals(HomeStyle.SIGNAL, back.homeStyle); assertEquals(IndexStyle.BANDS, back.indexNow); assertEquals(HourChart.UNLOCKS, back.hourChart)
        assertEquals(s.slotsOf(HomeStyle.POSTER), back.slotsOf(HomeStyle.POSTER)); assertEquals(Readout.MOON, back.slotsOf(HomeStyle.DECK)[2])
        assertEquals(s.classicPages, back.classicPages)
    }

    @Test fun eachHomeKeepsItsOwnReadouts() {
        val s = Settings()
        assertEquals(s.slots, s.slotsOf(HomeStyle.SENTINEL))
        assertEquals(listOf(Readout.PWR, Readout.NET, Readout.ALARM), s.slotsOf(HomeStyle.SIGNAL))
        assertEquals(listOf(Readout.DAY, Readout.PWR, Readout.WX, Readout.NEXT, Readout.STEPS, Readout.NOTIF), s.slotsOf(HomeStyle.BANDS))
        // one already on the home swaps places instead of showing twice
        val swapped = s.pickHomeSlot(HomeStyle.SIGNAL, 0, Readout.ALARM)
        assertEquals(listOf(Readout.ALARM, Readout.NET, Readout.PWR), swapped.slotsOf(HomeStyle.SIGNAL))
        assertEquals(s.slots, swapped.slots)
        // SENTINEL's go to READOUTS' own three; only POSTER takes the seconds
        assertEquals(Readout.MOON, s.pickHomeSlot(HomeStyle.SENTINEL, 1, Readout.MOON).slots[1])
        assertEquals(s, s.pickHomeSlot(HomeStyle.BRIEF, 0, null))
        assertEquals(null, s.pickHomeSlot(HomeStyle.POSTER, 0, null).slotsOf(HomeStyle.POSTER)[0])
        // a saved list of the wrong length falls back to the default
        assertEquals(defaultSlots(HomeStyle.DECK), Settings(homeSlots = mapOf(HomeStyle.DECK to listOf(Readout.PWR))).slotsOf(HomeStyle.DECK))
    }

    @Test fun aHomesSkyReadoutFetchesTheWeather() {
        assertTrue(Settings(weather = WxMode.OFF, slots = listOf(Readout.PWR, Readout.NOTIF, Readout.NET), homeStyle = HomeStyle.CLASSIC).needsWeather)
        assertFalse(Settings(weather = WxMode.OFF, slots = listOf(Readout.PWR, Readout.NOTIF, Readout.NET), homeStyle = HomeStyle.SIGNAL).needsWeather)
    }

    @Test fun eachHomeKeepsItsOwnCards() {
        val s = Settings()
        assertEquals(listOf(HomeCard.ORB, HomeCard.CHART), s.cardsOf(HomeStyle.SIGNAL))
        assertEquals(listOf(HomeCard.PLAYER), s.cardsOf(HomeStyle.BANDS))
        // one already on the home swaps places instead of showing twice
        val swapped = s.pickHomeCard(HomeStyle.DECK, 0, HomeCard.WEATHER)
        assertEquals(listOf(HomeCard.WEATHER, HomeCard.PLAYER), swapped.cardsOf(HomeStyle.DECK))
        assertEquals(s.cardsOf(HomeStyle.BANDS), swapped.cardsOf(HomeStyle.BANDS))
        // a saved list of the wrong length (an older version) falls back to the default
        assertEquals(s.cardsOf(HomeStyle.DECK), Settings(homeCards = mapOf(HomeStyle.DECK to listOf(HomeCard.DAY))).cardsOf(HomeStyle.DECK))
    }

    @Test fun theOrbOnlyFitsItsOwnHome() {
        assertTrue(HomeCard.ORB in cardsFor(HomeStyle.SIGNAL) && HomeCard.ORB !in cardsFor(HomeStyle.DECK))
        assertEquals(Settings(), Settings().pickHomeCard(HomeStyle.DECK, 0, HomeCard.ORB))
    }

    @Test fun aHomeLoadsWhatItsCardsNeed() {
        assertTrue(Settings(homeStyle = HomeStyle.SIGNAL).usesCard(HomeCard.CHART))
        assertFalse(Settings(homeStyle = HomeStyle.DECK).usesCard(HomeCard.CHART))
        assertTrue(Settings(homeStyle = HomeStyle.DECK).pickHomeCard(HomeStyle.DECK, 1, HomeCard.CHART).usesCard(HomeCard.CHART))
    }
}
