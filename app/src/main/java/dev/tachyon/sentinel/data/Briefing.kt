package dev.tachyon.sentinel.data

import java.time.LocalDate

/** The morning briefing shows once a day, from 05:00, until it is dismissed. */
fun briefingDue(lastShown: String?, today: LocalDate, hour: Int) = hour >= 5 && lastShown != today.toString()

/** The briefing's rows as label and value: weather, the next event today, battery and waiting signals. */
fun briefingRows(weather: Weather?, next: String?, battery: Int?, signals: Int): List<Pair<String, String>> = listOfNotNull(
    weather?.let { "ATMOS" to "${it.temp}° ${it.cond} · H${it.hi} L${it.lo} · RAIN ${it.rain}%" },
    "NEXT" to (next ?: "NOTHING PLANNED TODAY"),
    battery?.let { "FUEL" to "$it%${if (it <= BINGO) " · BINGO" else ""}" },
    "SIGNALS" to if (signals == 0) "ALL CLEAR" else "${signals.toString().padStart(2, '0')} WAITING",
)
