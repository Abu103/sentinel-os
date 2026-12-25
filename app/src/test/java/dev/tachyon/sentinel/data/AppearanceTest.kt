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
        assertEquals(IndexStyle.DECK, picked.pickHome(HomeStyle.DASH).indexNow)
        assertEquals(IndexStyle.DASH, picked.pickHome(HomeStyle.DASH).matchHome(true).indexNow)
        // picking the home's own INDEX turns matching back on
        assertTrue(picked.pickIndex(IndexStyle.BRIEF).matchIndex)
    }

    @Test fun posterBriefAndBandsHaveNoDock() {
        assertEquals(setOf(HomeStyle.POSTER, HomeStyle.BRIEF, HomeStyle.BANDS), HomeStyle.entries.filter { it.dockless }.toSet())
        assertFalse(Settings(homeStyle = HomeStyle.BANDS).dockOn)
        assertTrue(Settings(homeStyle = HomeStyle.DECK).dockOn)
        assertFalse(Settings(homeStyle = HomeStyle.DECK, showDock = false).dockOn)
    }

    @Test fun aModeBringsItsKindsMostUsedFirst() {
        val docs = app("Docs", AppCategory.WORK); val calc = app("Calc", AppCategory.TOOLS); val game = app("Chess", AppCategory.GAMES)
        val apps = listOf(game, calc, docs)
        assertEquals(listOf(calc, docs), modeApps(apps, Settings(), mapOf(calc.key to 3), DashMode.WORK))
        assertEquals(listOf(game), modeApps(apps, Settings(), emptyMap(), DashMode.PLAY))
        assertEquals(listOf(docs), modeApps(apps, Settings(hidden = listOf(calc.key)), emptyMap(), DashMode.WORK))
    }

    @Test fun stylesSurviveASaveAndLoad() {
        val s = Settings(homeStyle = HomeStyle.SIGNAL, indexStyle = IndexStyle.BANDS, matchIndex = false)
        val back = decodeSettings(encodeSettings(s))
        assertEquals(HomeStyle.SIGNAL, back.homeStyle); assertEquals(IndexStyle.BANDS, back.indexNow)
    }
}
