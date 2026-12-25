package dev.tachyon.sentinel.ui.settings

import androidx.compose.runtime.Composable
import dev.tachyon.sentinel.data.Saver
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.sheets.Update

/** BATTERY SAVER: the saver look off, always on, or by itself under 20 %. */
@Composable
fun SaverSection(s: Settings, onUpdate: Update) {
    Group("BATTERY SAVER") {
        OptionGroup("BATTERY SAVER", choices(s.saver, Saver.OFF to "OFF", Saver.ON to "ON", Saver.AUTO to "AUTO") { v -> onUpdate { it.copy(saver = v) } }, 3,
            hint = when (s.saver) {
                Saver.OFF -> "OFF · EVERYTHING MOVES AS USUAL"
                Saver.ON -> "ON · PURE BLACK, DIM ACCENT, NO MOTION"
                Saver.AUTO -> "AUTO · ON BY ITSELF UNDER 20%"
            })
    }
}
