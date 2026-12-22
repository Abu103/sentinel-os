package dev.tachyon.sentinel.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

class RecolorTest {
    private val dark = Color(0xFF1F1F28); private val light = Color(0xFFE6C384)

    // what the matrix makes of one opaque pixel, channels 0 to 255
    private fun apply(m: FloatArray, r: Float, g: Float, b: Float) = (0..2).map { k -> m[k * 5] * r + m[k * 5 + 1] * g + m[k * 5 + 2] * b + m[k * 5 + 4] }

    @Test fun blackBecomesTheDarkColor() {
        val out = apply(recolor(dark, light), 0f, 0f, 0f)
        listOf(dark.red, dark.green, dark.blue).zip(out).forEach { (want, got) -> assertEquals(want * 255, got, .5f) }
    }

    @Test fun whiteBecomesTheLightColor() {
        val out = apply(recolor(dark, light), 255f, 255f, 255f)
        listOf(light.red, light.green, light.blue).zip(out).forEach { (want, got) -> assertEquals(want * 255, got, .5f) }
    }

    @Test fun alphaIsKept() = assertEquals(1f, recolor(dark, light)[18])
}
