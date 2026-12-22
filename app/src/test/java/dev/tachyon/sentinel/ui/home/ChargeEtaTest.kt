package dev.tachyon.sentinel.ui.home

import kotlin.test.Test
import kotlin.test.assertEquals

class ChargeEtaTest {
    @Test fun hoursAndMinutesUntilFull() = assertEquals("FULL IN 1H 20M", chargeEta(44, 80))
    @Test fun underAnHourShowsMinutes() = assertEquals("FULL IN 35M", chargeEta(80, 35))
    @Test fun aFullBatterySaysFull() = assertEquals("FULL", chargeEta(100, null))
    @Test fun noEstimateJustSaysCharging() = assertEquals("CHARGING", chargeEta(50, null))
}
