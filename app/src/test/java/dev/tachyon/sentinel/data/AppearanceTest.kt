package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppearanceTest {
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

    @Test fun aSavedDashLoadsSentinel() {
        // DASH left on 25 Dec: a phone that had it gets the SENTINEL home and INDEX
        val back = decodeSettings("""{"homeStyle":"DASH","indexStyle":"DASH"}""")
        assertEquals(HomeStyle.SENTINEL, back.homeStyle); assertEquals(IndexStyle.SENTINEL, back.indexStyle)
    }

    @Test fun stylesSurviveASaveAndLoad() {
        val s = Settings(homeStyle = HomeStyle.SIGNAL, indexStyle = IndexStyle.BANDS, matchIndex = false)
        val back = decodeSettings(encodeSettings(s))
        assertEquals(HomeStyle.SIGNAL, back.homeStyle); assertEquals(IndexStyle.BANDS, back.indexNow)
    }
}
