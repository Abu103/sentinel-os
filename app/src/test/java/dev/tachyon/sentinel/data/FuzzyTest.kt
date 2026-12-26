package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FuzzyTest {
    private fun app(name: String, user: Int = 0) = AppEntry("pkg.${name.lowercase()}/.Main#$user", "pkg.${name.lowercase()}", name, user)

    @Test fun exactLabelRanksFirstAndIgnoresCase() {
        assertEquals(FuzzyKind.EXACT, fuzzyMatch("gmail", "Gmail")?.kind)
        assertEquals(FuzzyKind.EXACT, fuzzyMatch("  CHATGPT  ", "chatgpt")?.kind)
        assertEquals(0, fuzzyMatch("Mail", "MAIL")?.cost)
    }

    @Test fun prefixAndSubstringAnywhereMatch() {
        assertEquals(FuzzyKind.PREFIX, fuzzyMatch("cal", "Calendar")?.kind)
        assertEquals(FuzzyKind.CONTAINS, fuzzyMatch("gpt", "ChatGPT")?.kind)
        assertEquals(FuzzyKind.CONTAINS, fuzzyMatch("mail", "Work Mail")?.kind)
        assertEquals(FuzzyKind.CONTAINS, fuzzyMatch("AIL", "Gmail")?.kind)
    }

    @Test fun subsequenceMatchesInOrder() {
        assertEquals(FuzzyKind.SUBSEQUENCE, fuzzyMatch("wml", "Work Mail")?.kind)
        assertEquals(FuzzyKind.SUBSEQUENCE, fuzzyMatch("cbt", "Cobalt All")?.kind)
        assertNull(fuzzyMatch("lwm", "Work Mail"))
    }

    @Test fun oneTypoAndTranspositionMatch() {
        assertEquals(FuzzyKind.TYPO, fuzzyMatch("celendar", "Calendar")?.kind)
        assertEquals(FuzzyKind.TYPO, fuzzyMatch("chatgtp", "ChatGPT")?.kind)
        assertEquals(FuzzyKind.TYPO, fuzzyMatch("wrok", "Work Mail")?.kind)
        assertNull(fuzzyMatch("xchatgtp", "ChatGPT"))
        assertNull(fuzzyMatch("zzzz", "Gmail"))
    }

    @Test fun shortQueriesDoNotUseTypoOrSubsequenceLoosely() {
        assertEquals(FuzzyKind.PREFIX, fuzzyMatch("c", "Cal")?.kind)
        assertEquals(FuzzyKind.CONTAINS, fuzzyMatch("x", "Excel")?.kind)
        assertNull(fuzzyMatch("x", "Cal"))
        assertNull(fuzzyMatch("cx", "CD"))
        assertNull(fuzzyMatch("", "Gmail"))
        assertNull(fuzzyMatch("   ", "Gmail"))
        assertNull(fuzzyMatch("cal", ""))
    }

    @Test fun matchKindsRankExactPrefixContainsSubsequenceTypo() {
        val exact = fuzzyMatch("mail", "Mail")!!
        val prefix = fuzzyMatch("mail", "Mailbox")!!
        val contains = fuzzyMatch("mail", "Gmail")!!
        val sub = fuzzyMatch("wml", "Work Mail")!!
        val typo = fuzzyMatch("mial", "Mail")!!
        assertTrue(exact.cost < prefix.cost)
        assertTrue(prefix.cost < contains.cost)
        assertTrue(contains.cost < sub.cost)
        assertTrue(sub.cost < typo.cost)
    }

    @Test fun visibleAppsFindsFuzzyMatchesAndFiltersNonMatches() {
        val chat = app("ChatGPT"); val maps = app("Maps")
        assertEquals(listOf("ChatGPT"), visibleApps(listOf(maps, chat), Settings(), "chatgtp", true, emptyMap()).map { it.name })
        assertEquals(listOf("ChatGPT"), visibleApps(listOf(maps, chat), Settings(), "Gpt", true, emptyMap()).map { it.name })
        assertEquals(emptyList(), visibleApps(listOf(maps, chat), Settings(), "zzzz", true, emptyMap()).map { it.name })
    }

    @Test fun visibleAppsRanksCloseMatchesBeforeLooseOnesWithinActiveSort() {
        val exact = app("Cal"); val prefix = app("Calculator"); val contains = app("Xcal")
        val sub = app("Cobalt All"); val typo = app("Cxl")
        val list = listOf(prefix, contains, sub, typo, exact)
        assertEquals(listOf("Cal", "Calculator", "Xcal", "Cobalt All", "Cxl"),
            visibleApps(list, Settings(), "cal", true, emptyMap()).map { it.name })
        // the active sort still breaks ties inside one rank: two prefixes sort A-Z or Z-A
        val a = app("Calendar"); val b = app("Calculator")
        assertEquals(listOf("Calculator", "Calendar"), visibleApps(listOf(a, b), Settings(sort = Sort.AZ), "cal", true, emptyMap()).map { it.name })
        assertEquals(listOf("Calendar", "Calculator"), visibleApps(listOf(a, b), Settings(sort = Sort.ZA), "cal", true, emptyMap()).map { it.name })
    }

    @Test fun visibleAppsFuzzyStillRespectsHiddenAndPrivate() {
        val chat = app("ChatGPT"); val maps = app("Maps")
        assertEquals(emptyList(), visibleApps(listOf(chat), Settings(hidden = listOf(chat.key)), "chatgtp", false, emptyMap()).map { it.name })
        assertEquals(emptyList(), visibleApps(listOf(chat), Settings(privateApps = listOf(chat.key)), "chatgtp", true, emptyMap()).map { it.name })
        assertEquals(listOf("ChatGPT"), visibleApps(listOf(maps, chat), Settings(), "chatgtp", true, emptyMap()).map { it.name })
    }

    @Test fun globalSearchUnitsAreFuzzyRankedThenMostUsed() {
        val mail = app("Mail"); val mailbox = app("Mailbox"); val gmail = app("Gmail")
        val uses = mapOf(gmail.key to 99, mailbox.key to 50, mail.key to 1)
        assertEquals(listOf("Mail", "Mailbox", "Gmail"), searchUnits(listOf(gmail, mailbox, mail), Settings(), "mail", uses).map { it.name })
        val chat = app("ChatGPT"); val insta = app("Instagram")
        assertEquals(listOf("ChatGPT"), searchUnits(listOf(insta, chat), Settings(), "chatgtp", emptyMap()).map { it.name })
        assertEquals(emptyList(), searchUnits(listOf(insta, chat), Settings(), "zzzz", emptyMap()).map { it.name })
        // uses breaks ties inside one rank
        val a = app("A Mail"); val b = app("B Mail")
        assertEquals(listOf("B Mail", "A Mail"), searchUnits(listOf(a, b), Settings(), "mail", mapOf(a.key to 1, b.key to 9)).map { it.name })
    }

    @Test fun autoLaunchAllowsUniqueFuzzyMatchAndRejectsAmbiguousOrHidden() {
        val chat = app("ChatGPT"); val maps = app("Maps")
        assertEquals(chat, autoLaunchTarget(listOf(maps, chat), Settings(), "gpt"))
        assertEquals(chat, autoLaunchTarget(listOf(maps, chat), Settings(), "chatgtp"))
        assertNotNull(autoLaunchTarget(listOf(chat), Settings(), "chatgtp"))
        assertNull(autoLaunchTarget(listOf(chat, app("ChatGPT Work")), Settings(), "chatgtp"))
        assertNull(autoLaunchTarget(listOf(chat), Settings(hidden = listOf(chat.key)), "chatgtp"))
        assertNull(autoLaunchTarget(listOf(chat), Settings(privateApps = listOf(chat.key)), "chatgtp"))
    }
}
