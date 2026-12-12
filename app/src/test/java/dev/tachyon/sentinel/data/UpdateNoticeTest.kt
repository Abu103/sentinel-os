package dev.tachyon.sentinel.data

import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class UpdateNoticeTest {
    @Test fun saysTodayOrTheDate() {
        val now = LocalDateTime.of(2026, 12, 12, 18, 0)
        assertEquals("UPDATED TODAY 11:28", updatedText(LocalDateTime.of(2026, 12, 12, 11, 28), now))
        assertEquals("UPDATED 10 DEC 09:05", updatedText(LocalDateTime.of(2026, 12, 10, 9, 5), now))
    }

    @Test fun changelogOpensTheVersionsOwnPage() {
        assertEquals("https://github.com/Tachyon-os/sentinel-os/releases/tag/v1.1.0", changelogUrl("1.1.0"))
        assertEquals("https://github.com/Tachyon-os/sentinel-os/releases/tag/v1.0.0-preview.126", changelogUrl("1.0.0-preview.126"))
        assertEquals("https://github.com/Tachyon-os/sentinel-os/releases", changelogUrl("dev.1"))
    }

    @Test fun theNoticeIsShort() = assertTrue(WhatsNew.size in 1..4 && WhatsNew.all { it.length <= 52 })
}
