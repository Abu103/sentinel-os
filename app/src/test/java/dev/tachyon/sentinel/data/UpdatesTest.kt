package dev.tachyon.sentinel.data

import kotlin.test.assertFalse
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UpdatesTest {
    @Test fun versionsCompareByNumberThenReleaseThenBeta() {
        assertTrue(compareVersions("v1.10.0", "1.9.3") > 0)
        assertTrue(compareVersions("1.2.0", "1.2.0-beta.201") > 0)
        assertTrue(compareVersions("1.2.0-beta.205", "1.2.0-beta.201") > 0)
        assertTrue(compareVersions("1.2.0-beta.201", "1.1.0") > 0)
        assertEquals(0, compareVersions("v1.1.0", "1.1.0"))
    }

    @Test fun picksTheNewestReleaseOnlyWhenItIsNewer() {
        val list = parseReleases("""[{"tag_name":"v1.2.0-beta.201","html_url":"b","draft":false},{"tag_name":"v1.1.0","html_url":"a"},{"tag_name":"v9.0.0","draft":true}]""")
        assertEquals(listOf("v1.2.0-beta.201", "v1.1.0"), list.map { it.tag })
        assertEquals(Release("v1.2.0-beta.201", "b"), pickUpdate(list, "1.1.0"))
        assertNull(pickUpdate(list, "1.2.0-beta.201"))
        assertEquals(listOf(Release("v1.1.0", "a")), parseReleases("""{"tag_name":"v1.1.0","html_url":"a"}"""))
        assertEquals(emptyList(), parseReleases("not json"))
        // the APK among the assets is what the app downloads; a release without one falls back to its page
        assertEquals("https://x/s.apk", parseReleases("""{"tag_name":"v1.3.0","html_url":"a","assets":[{"browser_download_url":"https://x/notes.txt"},{"browser_download_url":"https://x/s.apk"}]}""").single().apk)
    }

    // an answer, found or not, is trusted for a quarter hour, so a new beta shows up the same afternoon;
    // a channel switch or a clock set back asks again
    @Test fun aCheckIsDueAfterAQuarterHourOrAChannelSwitch() {
        val at = 10_000_000_000L
        assertFalse(checkDue(at, at + 10 * 60_000, sameChannel = true))
        assertTrue(checkDue(at, at + 20 * 60_000, sameChannel = true))
        assertTrue(checkDue(at, at + UPDATE_EVERY, sameChannel = true))
        assertTrue(checkDue(at, at + 60_000, sameChannel = false))
        assertTrue(checkDue(at, at - 60_000, sameChannel = true))
        assertTrue(checkDue(0, at, sameChannel = true))
    }

    // a beta lists commits, grouped by the area before the colon; ids, install help and the "and more" line are left out
    @Test fun betaNotesGroupByArea() {
        val body = "**Beta build**\n\n### New since v1.2.0-beta.255\n\n- Player: four new looks (fb997d2)\n- Player: fit smaller screens (aaaaaaa)\n" +
            "- Double-tap opens SIGNALS (acfeffe)\n- …and 5 more\n\n[Every change](https://x)\n\n### Install\nDownload the APK below.\n- not a change"
        assertEquals(listOf(NoteGroup("PLAYER", listOf("Four new looks", "Fit smaller screens")), NoteGroup("OTHER", listOf("Double-tap opens SIGNALS"))), parseNotes(body))
    }

    // a stable release keeps its own headings, with the bold and links made plain
    @Test fun stableNotesKeepTheirHeadings() {
        val body = "### Player\n- **Four new looks:** VINYL and TAPE\n\n### Fixes\n- See [the page](https://x)\n\n### Install\n- Download it"
        assertEquals(listOf(NoteGroup("PLAYER", listOf("Four new looks: VINYL and TAPE")), NoteGroup("FIXES", listOf("See the page"))), parseNotes(body))
    }
}
