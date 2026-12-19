package dev.tachyon.sentinel.ui.faces

private val hours = listOf("TWELVE", "ONE", "TWO", "THREE", "FOUR", "FIVE", "SIX", "SEVEN", "EIGHT", "NINE", "TEN", "ELEVEN")
private val steps = listOf("", "FIVE", "TEN", "QUARTER", "TWENTY", "TWENTY FIVE", "HALF")

/** The time as a word clock says it, in five-minute steps: "TWENTY FIVE PAST NINE". */
fun wordTime(hour: Int, minute: Int): String {
    val five = minute / 5 * 5
    return when {
        five == 0 -> "${hours[hour % 12]} O'CLOCK"
        five <= 30 -> "${steps[five / 5]} PAST ${hours[hour % 12]}"
        else -> "${steps[(60 - five) / 5]} TO ${hours[(hour + 1) % 12]}"
    }
}

/** The five-minute phrase as two lines: "FIVE TO" over "TWELVE", or "NINE" over "O'CLOCK". */
fun wordLines(hour: Int, minute: Int): List<String> = wordTime(hour, minute).replace("TWENTY FIVE", "TWENTY-FIVE").let { w ->
    if (w.endsWith("O'CLOCK")) listOf(w.removeSuffix(" O'CLOCK"), "O'CLOCK") else listOf(w.substringBeforeLast(" "), w.substringAfterLast(" "))
}

private val ones = listOf("ZERO", "ONE", "TWO", "THREE", "FOUR", "FIVE", "SIX", "SEVEN", "EIGHT", "NINE", "TEN", "ELEVEN", "TWELVE",
    "THIRTEEN", "FOURTEEN", "FIFTEEN", "SIXTEEN", "SEVENTEEN", "EIGHTEEN", "NINETEEN")
private val tens = listOf("", "", "TWENTY", "THIRTY", "FORTY", "FIFTY")

/** 0–59 in words: 7 → "SEVEN", 56 → "FIFTY-SIX". */
fun numberWord(n: Int): String = if (n < 20) ones[n] else tens[n / 10] + if (n % 10 == 0) "" else "-" + ones[n % 10]

/** The exact time in words, hour then minutes: 11:56 → ELEVEN / FIFTY-SIX, 9:05 → NINE / OH FIVE, 9:00 → NINE / O'CLOCK. */
fun exactWords(hour24: Int, minute: Int, h24: Boolean): Pair<String, String> =
    numberWord(if (h24) hour24 else (hour24 % 12).takeIf { it != 0 } ?: 12) to when {
        minute == 0 -> "O'CLOCK"
        minute < 10 -> "OH ${ones[minute]}"
        else -> numberWord(minute)
    }

private val cuts = mapOf(
    '0' to "41 20 59 80", '1' to "0 20 34 80, 68 0 100 80", '2' to "0 30 80 42, 20 58 100 70", '3' to "0 30 80 42, 0 58 80 70",
    '4' to "39 0 61 42, 0 58 61 100", '5' to "20 30 100 42, 0 58 80 70", '6' to "20 30 100 42, 39 58 61 70", '7' to "0 20 62 100",
    '8' to "39 24 61 42, 39 58 61 76", '9' to "39 24 61 42, 0 58 80 70",
)

/** The slits cut out of a SLAB digit's block, as left, top, right, bottom fractions of the block. */
fun slabCuts(digit: Char): List<List<Float>> =
    cuts[digit].orEmpty().split(", ").filter { it.isNotBlank() }.map { r -> r.split(" ").map { it.toFloat() / 100f } }

/** [n] as [width] bits, most significant first. */
fun bits(n: Int, width: Int): List<Boolean> = (width - 1 downTo 0).map { n shr it and 1 == 1 }

/** Lit segments of a seven-segment digit: 0 top, 1 top right, 2 bottom right, 3 bottom, 4 bottom left, 5 top left, 6 middle. */
fun segments(digit: Char): Set<Int> = when (digit) {
    '0' -> setOf(0, 1, 2, 3, 4, 5); '1' -> setOf(1, 2); '2' -> setOf(0, 1, 6, 4, 3); '3' -> setOf(0, 1, 6, 2, 3)
    '4' -> setOf(5, 6, 1, 2); '5' -> setOf(0, 5, 6, 2, 3); '6' -> setOf(0, 5, 6, 4, 3, 2); '7' -> setOf(0, 1, 2)
    '8' -> (0..6).toSet(); '9' -> setOf(0, 1, 2, 3, 5, 6); else -> emptySet()
}

private val matrix = mapOf(
    '0' to "01110 10001 10011 10101 11001 10001 01110", '1' to "00100 01100 00100 00100 00100 00100 01110",
    '2' to "01110 10001 00001 00010 00100 01000 11111", '3' to "11111 00010 00100 00010 00001 10001 01110",
    '4' to "00010 00110 01010 10010 11111 00010 00010", '5' to "11111 10000 11110 00001 00001 10001 01110",
    '6' to "00110 01000 10000 11110 10001 10001 01110", '7' to "11111 00001 00010 00100 01000 01000 01000",
    '8' to "01110 10001 10001 01110 10001 10001 01110", '9' to "01110 10001 10001 01111 00001 00010 01100",
)

/** A digit as seven rows of five dots, for the MATRIX face. */
fun glyph(digit: Char): List<String> = matrix[digit]?.split(" ") ?: List(7) { "00000" }

private val blocks = mapOf(
    '0' to "111101101101111", '1' to "010110010010111", '2' to "111001111100111", '3' to "111001011001111", '4' to "101101111001001",
    '5' to "111100111001111", '6' to "111100111101111", '7' to "111001001001001", '8' to "111101111101111", '9' to "111101111001111",
)

/** A digit as 3×5 blocks, row by row, for the RELIEF face; anything else is blank. */
fun blockGlyph(digit: Char): String = blocks[digit] ?: "0".repeat(15)

/** RELIEF's key press over [p] from 0 to 1: sinks fast, then rises back without overshoot. */
fun pressDepth(p: Float): Float = if (p < .35f) p / .35f else kotlin.math.cos((p - .35f) / .65f * Math.PI.toFloat() / 2f)

/** A place's short code for ROLL's world line: initials for names of more words (NY, LA), else the first three letters (LON). */
fun cityCode(name: String): String = name.trim().uppercase().split(Regex("\\s+")).let { w -> if (w.size > 1) w.joinToString("") { it.take(1) } else w[0].take(3) }

private val tiny = mapOf(
    'A' to "010101111101101", 'D' to "110101101101110", 'E' to "111100110100111", 'F' to "111100110100100", 'H' to "101101111101101",
    'I' to "111010010010111", 'M' to "101111111101101", 'N' to "110101101101101", 'O' to "010101101101010", 'P' to "110101110100100",
    'R' to "110101110101101", 'S' to "011100010001110", 'T' to "111010010010010", 'U' to "101101101101111", 'W' to "101101111111101",
    '.' to "000000000000010", '-' to "000000111000000",
)

/** A letter, digit or mark as 3×5 dots for the small lines on MATRIX's board; anything unknown is blank. */
fun tinyGlyph(ch: Char): String = tiny[ch] ?: blocks[ch] ?: "0".repeat(15)
