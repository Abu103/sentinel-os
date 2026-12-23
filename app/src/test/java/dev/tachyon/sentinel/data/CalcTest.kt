package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CalcTest {
    @Test fun sumsAnswer() {
        assertEquals(100.0, calc("12*8+4"))
        assertEquals(1024.0, calc("2^10"))
        assertEquals(12.0, calc("15%*80"))
        assertEquals(2.5, calc("5 ÷ 2"))
        assertEquals(-6.0, calc("-(2+4)"))
        assertEquals(7.5, calc("2,5×3"))
        assertEquals(14.0, calc("2+3*4"))
    }

    @Test fun wordsAndPlainNumbersAreNotMath() {
        assertNull(calc("camera")); assertNull(calc("42")); assertNull(calc("12*")); assertNull(calc("(2+3")); assertNull(calc("1/0"))
    }

    @Test fun answersReadWell() {
        assertEquals("1,024", calcText(1024.0)); assertEquals("0.33333333", calcText(1.0 / 3)); assertEquals("2.5", calcText(2.5))
    }
}
