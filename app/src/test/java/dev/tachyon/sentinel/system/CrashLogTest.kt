package dev.tachyon.sentinel.system

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CrashLogTest {
    private val report = crashReport(IllegalStateException("no clock"), "1.3.0", "samsung SM-S928B", "17", "2026-12-21 20:30")

    @Test fun theReportOpensWithTheVersionAndThePhone() =
        assertEquals("Sentinel OS 1.3.0 · samsung SM-S928B · Android 17 · 2026-12-21 20:30", report.lines().first())

    @Test fun theReportCarriesTheStackTrace() = assertTrue(report.lines().any { it.trim().startsWith("at ") })

    @Test fun theHeadlineIsTheErrorItself() = assertEquals("java.lang.IllegalStateException: no clock", crashHeadline(report))
}
