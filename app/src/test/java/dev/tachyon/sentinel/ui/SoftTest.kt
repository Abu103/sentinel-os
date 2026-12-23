package dev.tachyon.sentinel.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import dev.tachyon.sentinel.ui.theme.DarkTokens
import dev.tachyon.sentinel.ui.theme.LightTokens
import dev.tachyon.sentinel.ui.theme.NightTokens
import dev.tachyon.sentinel.ui.theme.Palettes
import dev.tachyon.sentinel.ui.theme.oled
import kotlin.test.Test
import kotlin.test.assertTrue

class SoftTest {
    // every palette, light and dark, OLED black and night mode
    private val all = (Palettes.flatMap { listOfNotNull(it.dark, it.light) } + DarkTokens + LightTokens + NightTokens).let { ts -> ts + ts.filter { it.fg.luminance() > it.bg.luminance() }.map { it.oled(Color.Red) } }

    @Test fun softTilesStandApartOnEveryPalette() = all.forEach { t ->
        val fill = softFillFor(t.bg, t.ink)
        assertTrue(ratio(fill, t.bg) >= 1.1f, "fill too close to ${t.bg} (${ratio(fill, t.bg)})")
        // text stays readable on the tile
        assertTrue(ratio(t.fg, fill) >= 3f, "text unreadable on the fill of ${t.bg}")
        // the hairline stands further out than the fill
        assertTrue(ratio(softEdgeFor(t.bg, t.ink), t.bg) > ratio(fill, t.bg), "edge no stronger than the fill on ${t.bg}")
    }
}
