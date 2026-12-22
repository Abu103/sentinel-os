package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SupportTest {
    @Test fun theCardWaitsUntilItsTime() {
        assertFalse(supportDue(Settings(supportAt = 0), 1_000))
        assertFalse(supportDue(Settings(supportAt = 2_000), 1_000))
        assertTrue(supportDue(Settings(supportAt = 1_000), 1_000))
    }

    @Test fun dontAskAgainIsForGood() = assertFalse(supportDue(Settings(supportAt = 1, supportNever = true), 1_000))

    @Test fun theWaitIsThreeWeeks() = kotlin.test.assertEquals(21L * 86_400_000, SUPPORT_EVERY)
}
