package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertTrue

class CrashIssueTest {
    private val log = "Sentinel OS 1.3.0 · Pixel 9 · Android 17 · 2026-12-22 00:20\n\njava.lang.IllegalStateException: no clock\n\tat dev.tachyon.Foo.bar(Foo.kt:1)"

    @Test fun theIssueOpensOnTheRepoWithTheErrorAsItsTitle() {
        val url = crashIssueUrl(log)
        assertTrue(url.startsWith("https://github.com/Tachyon-os/sentinel-os/issues/new?title=Crash%3A%20java.lang.IllegalStateException"))
        assertTrue("&body=" in url && "no%20clock" in url)
    }

    @Test fun aLongLogIsCutSoTheLinkStillOpens() = assertTrue(crashIssueUrl(log + "x".repeat(20_000)).length < 8_000)
}
