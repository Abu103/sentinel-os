package dev.tachyon.sentinel

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import dev.tachyon.sentinel.data.Fx
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.launch.LaunchFx
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class LaunchFxTest {
    @get:Rule val rule = createComposeRule()

    // home now stays alive under the launch effect, so the effect must keep taps from reaching it
    @Test fun launchCoverKeepsTapsOffHomeUnderneath() {
        var tapped = false
        rule.setContent {
            HudTheme(Settings(), 12, null) {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().testTag("home").clickable { tapped = true })
                    LaunchFx("CAMERA", "com.example.camera", Fx.FULL) {}
                }
            }
        }
        rule.onNodeWithTag("home").performClick()
        rule.runOnIdle { assertFalse(tapped) }
    }
}
