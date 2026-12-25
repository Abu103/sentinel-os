package dev.tachyon.sentinel.ui.sheets

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.ui.theme.LocalMotion

/** How many sheets are open over the app, so the screen behind them can blur when BLURRED SHEETS is on. */
class SheetTally {
    var open by mutableIntStateOf(0)
        private set
    fun enter() { open++ }
    fun leave() { open = (open - 1).coerceAtLeast(0) }
}

/** The app's tally; HudApp provides it and every sheet counts itself while composed. */
val LocalSheetTally = compositionLocalOf { SheetTally() }

/** BLURRED SHEETS is on: sheet panels turn slightly translucent so the blurred screen behind them reads through. */
val LocalSheetBlur = compositionLocalOf { false }

/** Whether the layer behind sheets should blur: BLURRED SHEETS on, motion on, and at least one sheet open. */
fun sheetBlurOn(on: Boolean, motion: Boolean, open: Int) = on && motion && open > 0

/** Marks the calling sheet as open for as long as it stays composed. */
@Composable
fun SheetOpen(tally: SheetTally = LocalSheetTally.current) {
    DisposableEffect(tally) {
        tally.enter()
        onDispose { tally.leave() }
    }
}

/** Blur on the layer behind sheets when BLURRED SHEETS is on and a sheet is open; a tag marks the active layer for tests. */
@Composable
fun Modifier.frostedBehindSheets(on: Boolean, tally: SheetTally, radius: Dp = 24.dp): Modifier {
    val active = sheetBlurOn(on, LocalMotion.current, tally.open) && Build.VERSION.SDK_INT >= 31
    return if (active) blur(radius, BlurredEdgeTreatment.Unbounded).testTag("frostedLayer") else this
}
