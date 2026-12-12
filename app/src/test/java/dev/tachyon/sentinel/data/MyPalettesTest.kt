package dev.tachyon.sentinel.data

import dev.tachyon.sentinel.ui.theme.contrast
import dev.tachyon.sentinel.ui.theme.lightFrom
import dev.tachyon.sentinel.ui.theme.lowContrast
import dev.tachyon.sentinel.ui.theme.tokensFor
import dev.tachyon.sentinel.ui.theme.effectiveAccent
import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MyPalettesTest {
    private val ops = MyPalette("NIGHT OPS", Colors5(0xFF0B0F0C, 0xFF121915, 0xFFD7F5DD, 0xFF7FA48A, 0xFF38E07B))

    @Test fun savingNamesItUniquelyAndReplacesWhatWasEdited() {
        val (one, first) = savePalette(emptyList(), ops.copy(name = " night ops "), null)
        assertEquals("NIGHT OPS", first.name)
        val (two, second) = savePalette(one, ops, null)
        assertEquals("NIGHT OPS 2", second.name); assertEquals(2, two.size)
        val (three, edited) = savePalette(two, ops.copy(name = "NIGHT OPS 2", dark = ops.dark.copy(accent = 0xFFFFB020)), "NIGHT OPS 2")
        assertEquals(2, three.size); assertEquals(0xFFFFB020, three.last().dark.accent); assertEquals("NIGHT OPS 2", edited.name)
    }

    @Test fun aPaletteInUsePaintsTheHud() {
        val s = Settings(myPalettes = listOf(ops), palette = ops.key, accent = ops.dark.accent)
        assertEquals(Color(0xFF0B0F0C), tokensFor(s, light = false).bg)
        assertEquals(Color(0xFF38E07B), effectiveAccent(s, light = false))
        // the made-up light side still reads
        assertTrue(contrast(effectiveAccent(s, light = true), tokensFor(s, light = true).bg) >= 3.0)
    }

    @Test fun theLightSideAndTheContrastCheckRead() {
        val l = lightFrom(ops.dark)
        assertEquals(emptyList(), lowContrast(l))
        assertEquals(listOf("TEXT", "DIM TEXT"), lowContrast(ops.dark.copy(text = 0xFF2A2A2A, dim = 0xFF202020)))
    }
}
