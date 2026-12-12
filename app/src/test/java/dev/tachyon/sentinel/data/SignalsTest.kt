package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals

class SignalsTest {
    private fun sig(key: String, pkg: String, user: Int = 0, ongoing: Boolean = false, summary: Boolean = false, time: Long = 0, media: Boolean = false) =
        Signal(key, pkg, user, "T", "x", time, ongoing, summary, media)

    @Test fun relevantSkipsOngoingAndSummariesNewestFirst() {
        val list = listOf(sig("a", "p", time = 1), sig("b", "p", ongoing = true), sig("c", "p", summary = true), sig("d", "q", time = 5))
        assertEquals(listOf("d", "a"), relevant(list).map { it.key })
    }

    @Test fun mediaIsShownAsThePlayerNotAsASignal() {
        assertEquals(listOf("a"), relevant(listOf(sig("a", "p"), sig("m", "music", media = true))).map { it.key })
    }

    @Test fun appNameUsesLabelWithReadableSystemNames() {
        assertEquals("Screenshot", appName("com.samsung.android.app.smartcapture", "Smart capture"))
        assertEquals("Bank", appName("com.bank", "Bank"))
        assertEquals("com.bank", appName("com.bank", null))
    }

    @Test fun alertedAppsMatchPackageAndUser() {
        val personal = AppEntry("p/.M#0", "p", "P", 0); val work = AppEntry("p/.M#10", "p", "P", 10); val other = AppEntry("q/.M#0", "q", "Q", 0)
        assertEquals(mapOf(work.key to 1), alerted(listOf(personal, work, other), listOf(sig("a", "p", user = 10))))
    }

    // five messages from one person arrive as one notification; the badge still says five
    @Test fun aChatCountsItsMessages() {
        assertEquals(5, messageCount(number = 5, listed = 3))
        assertEquals(3, messageCount(number = 0, listed = 3))
        assertEquals(1, messageCount(number = 0, listed = 0))
        val chat = AppEntry("w/.M#0", "w", "W", 0)
        assertEquals(mapOf(chat.key to 7), alerted(listOf(chat), listOf(sig("a", "w").copy(count = 5), sig("b", "w").copy(count = 2))))
    }

    // the badge shows how many signals an app has waiting
    @Test fun alertedAppsCountTheirSignals() {
        val chat = AppEntry("c/.M#0", "c", "C", 0)
        assertEquals(mapOf(chat.key to 3), alerted(listOf(chat), listOf(sig("a", "c"), sig("b", "c"), sig("d", "c"))))
    }
}
