package dev.tachyon.sentinel.ui.faces

import kotlin.test.Test
import kotlin.test.assertEquals

class FaceMathTest {
    @Test fun wordsReadTheTimeInFiveMinuteSteps() {
        assertEquals("TWENTY FIVE PAST NINE", wordTime(9, 25))
        assertEquals("NINE O'CLOCK", wordTime(21, 2))
        assertEquals("QUARTER TO TEN", wordTime(9, 47))
        assertEquals("TWENTY TO ONE", wordTime(12, 40))
        assertEquals("HALF PAST TWELVE", wordTime(0, 30))
        assertEquals("FIVE TO TWELVE", wordTime(23, 58))
    }

    @Test fun binaryColumnsAreMostSignificantFirst() {
        assertEquals(listOf(false, true, false, true), bits(5, 4))
        assertEquals(listOf(true, true), bits(3, 2))
    }

    @Test fun matrixDigitsAreFiveByseven() {
        assertEquals(listOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"), glyph('1'))
        assertEquals(true, ('0'..'9').all { d -> glyph(d).size == 7 && glyph(d).all { it.length == 5 } })
    }

    @Test fun sevenSegmentDigits() {
        assertEquals(setOf(1, 2), segments('1'))
        assertEquals(7, segments('8').size)
        assertEquals(setOf(0, 1, 6, 4, 3), segments('2'))
    }

    @Test fun wordLinesSplitThePhrase() {
        assertEquals(listOf("FIVE TO", "TWELVE"), wordLines(23, 56))
        assertEquals(listOf("TWENTY-FIVE PAST", "NINE"), wordLines(9, 27))
        assertEquals(listOf("NINE", "O'CLOCK"), wordLines(21, 2))
    }

    @Test fun portugueseSaysTheTimeTheBrazilianWay() {
        assertEquals(listOf("NOVE E", "VINTE E CINCO"), wordLines(9, 27, pt = true))
        assertEquals(listOf("NOVE E", "MEIA"), wordLines(21, 32, pt = true))
        assertEquals(listOf("VINTE PARA AS", "DEZ"), wordLines(9, 40, pt = true))
        assertEquals(listOf("CINCO PARA A", "UMA"), wordLines(12, 55, pt = true))
        assertEquals(listOf("QUINZE PARA O", "MEIO-DIA"), wordLines(11, 45, pt = true))
        assertEquals(listOf("DEZ PARA A", "MEIA-NOITE"), wordLines(23, 50, pt = true))
        assertEquals(listOf("DUAS", "EM PONTO"), wordLines(14, 3, pt = true))
        assertEquals("É", itsWord(13, 10, pt = true))
        assertEquals("SÃO", itsWord(12, 50, pt = true))
        assertEquals("SÃO", itsWord(9, 5, pt = true))
        assertEquals("VINTE E UMA" to "E CINQUENTA E SEIS", exactWords(21, 56, h24 = true, pt = true))
        assertEquals("UMA" to "EM PONTO", exactWords(13, 0, h24 = false, pt = true))
    }

    @Test fun exactWordsSpellHourAndMinutes() {
        assertEquals("ELEVEN" to "FIFTY-SIX", exactWords(11, 56, h24 = true))
        assertEquals("NINE" to "OH FIVE", exactWords(21, 5, h24 = false))
        assertEquals("TWENTY-ONE" to "O'CLOCK", exactWords(21, 0, h24 = true))
        assertEquals("TWELVE" to "THIRTY", exactWords(0, 30, h24 = false))
        assertEquals("ZERO" to "FORTY", exactWords(0, 40, h24 = true))
    }

    @Test fun everySlabDigitIsCutDifferently() {
        val shapes = ('0'..'9').map { slabCuts(it) }
        assertEquals(10, shapes.toSet().size)
        assertEquals(true, shapes.flatten().all { it.size == 4 && it.all { f -> f in 0f..1f } })
    }

    @Test fun reliefDigitsAreThreeByFiveBlocks() {
        assertEquals(true, "0123456789".all { blockGlyph(it).length == 15 })
        assertEquals("111101111101111", blockGlyph('8'))
        assertEquals("0".repeat(15), blockGlyph(':'))
        // every digit is told apart from the others
        assertEquals(10, "0123456789".map(::blockGlyph).toSet().size)
    }

    @Test fun aPressSinksThenComesBack() {
        assertEquals(0f, pressDepth(0f)); assertEquals(1f, pressDepth(.35f), .001f); assertEquals(0f, pressDepth(1f), .001f)
        assertEquals(true, pressDepth(.6f) in 0f..1f)
    }

    @Test fun citiesGetShortCodes() {
        assertEquals(listOf("LON", "NY", "TOK", "SP", "LA"), listOf("LONDON", "NEW YORK", "Tokyo", "SAO PAULO", " los  angeles ").map(::cityCode))
    }

    @Test fun matrixCanSpellEveryDay() {
        val days = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN", "AM", "PM")
        assertEquals(true, days.joinToString("").all { tinyGlyph(it).contains('1') })
        assertEquals("0".repeat(15), tinyGlyph(' '))
    }
}
