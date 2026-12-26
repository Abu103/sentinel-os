package dev.tachyon.sentinel.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** One line under UPDATES on SYSTEM: off, a newer release waiting, or up to date. */
fun updateTip(available: String?, enabled: Boolean): String = when {
    !enabled -> "UPDATE CHECK IS OFF · TURN IT ON IN SYSTEM"
    available != null -> "UPDATE ${available.removePrefix("v")} IS OUT · SEE WHAT'S NEW IN SIGNALS"
    else -> "UP TO DATE"
}

enum class CheckState { GOOD, WATCH }

/** One CHECKUP card: what it read, a line under it, whether it needs a look, and the tip it opens to. */
data class CheckCard(val code: String, val value: String, val note: String, val state: CheckState, val tip: String)

/**
 * CHECKUP from what Android already gives a launcher: the battery's health and charge cycles, free storage,
 * the battery's temperature, and how old the security patch is.
 */
fun checkup(health: String, cycles: Int?, freeBytes: Long, totalBytes: Long, tempC: Float?, android: String, patch: LocalDate?, today: LocalDate): List<CheckCard> {
    val worn = health != "GOOD" && health != "--" || (cycles ?: 0) >= 800
    val battery = CheckCard("BATTERY", if (health == "--") "UNKNOWN" else health, cycles?.let { "$it CHARGE CYCLES" } ?: "HEALTH", if (worn) CheckState.WATCH else CheckState.GOOD,
        if (worn) "It reports wear. Charging to about 80% and keeping it out of the heat slows it down; a repair shop can test how much is left."
        else "Healthy. Keeping it between 20% and 80% when you can, and off the charger once full, keeps it that way longer.")
    val free = freeBytes.coerceAtLeast(0); val part = if (totalBytes > 0) free.toFloat() / totalBytes else 1f
    val tight = part < .1f || free < 5L * 1024 * 1024 * 1024
    val storage = CheckCard("STORAGE", "${dataText(free)} FREE", "${((1 - part) * 100).toInt()}% USED", if (tight) CheckState.WATCH else CheckState.GOOD,
        if (tight) "Running low. Clearing downloads, old videos and the cache of your biggest apps frees the most; the phone slows down when it's nearly full."
        else "Plenty of room. Below a tenth free the phone starts to slow down, so it's worth a tidy before then.")
    val hot = (tempC ?: 0f) >= 40f
    val warmth = CheckCard("TEMPERATURE", tempC?.let { "%.0f°C".format(it) } ?: "--", if (hot) "WARM" else "NORMAL", if (hot) CheckState.WATCH else CheckState.GOOD,
        if (hot) "Warm. Take it off the charger, close games and the camera, and keep it out of the sun until it cools down."
        else "Cool enough. Heat is what ages a battery fastest, so charging in a cool spot helps.")
    val months = patch?.let { ChronoUnit.MONTHS.between(it, today) }
    val old = months == null || months >= 6
    val system = CheckCard("SYSTEM", "ANDROID $android", months?.let { if (it < 1) "PATCH THIS MONTH" else "PATCH $it MONTHS OLD" } ?: "PATCH UNKNOWN", if (old) CheckState.WATCH else CheckState.GOOD,
        if (old) "The security patch is getting old. Look in Settings › System › Software update; if nothing comes, the phone may be past its updates."
        else "Up to date enough. Security patches usually come monthly or quarterly from your phone's maker.")
    return listOf(battery, storage, warmth, system)
}

/** The line on top of CHECKUP: all good, or how many cards need a look. */
fun checkupSummary(cards: List<CheckCard>): String = cards.count { it.state == CheckState.WATCH }.let { n -> if (n == 0) "ALL GOOD" else if (n == 1) "1 THING TO LOOK AT" else "$n THINGS TO LOOK AT" }
