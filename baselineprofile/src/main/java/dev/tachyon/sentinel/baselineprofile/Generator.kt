package dev.tachyon.sentinel.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Records the profile: `./gradlew :app:generateReleaseBaselineProfile` with a device attached. */
@RunWith(AndroidJUnit4::class)
class Generator {
    @get:Rule val rule = BaselineProfileRule()

    @Test fun profile() = rule.collect(SENTINEL, includeInStartupProfile = true) {
        pressHome()
        startActivityAndWait()
        walk()
    }
}
