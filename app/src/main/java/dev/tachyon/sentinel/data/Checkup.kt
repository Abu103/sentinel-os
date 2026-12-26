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

/** What CHECKUP shows now: reading, unavailable when the phone could not be read, or the four cards. */
data class CheckupState(val cards: List<CheckCard>? = null, val unavailable: Boolean = false) {
    val headline: String get() = when {
        unavailable || (cards != null && cards.isEmpty()) -> "CHECKUP UNAVAILABLE"
        cards == null -> "CHECKING…"
        else -> checkupSummary(cards)
    }
    val subtitle: String get() = when {
        unavailable || (cards != null && cards.isEmpty()) -> "COULD NOT READ THE PHONE · TRY AGAIN"
        cards == null -> ""
        else -> "${cards.count { it.state == CheckState.GOOD }} OF ${cards.size} LOOK FINE · TAP A CARD FOR ITS TIP"
    }
}

/**
 * CHECKUP from what Android already gives a launcher: the battery's health and charge cycles, free storage,
 * the battery's temperature, and how old the security patch is.
 */
fun checkup(health: String, cycles: Int?, freeBytes: Long, totalBytes: Long, tempC: Float?, android: String, patch: LocalDate?, today: LocalDate): List<CheckCard> {
    val worn = health != "GOOD" && health != "--" || (cycles ?: 0) >= 800
    val battery = CheckCard("BATTERY", if (health == "--") "UNKNOWN" else health, cycles?.let { "$it CHARGE CYCLES" } ?: "HEALTH", if (worn) CheckState.WATCH else CheckState.GOOD,
        if (worn) "IT REPORTS WEAR. CHARGING TO ABOUT 80% AND KEEPING IT OUT OF THE HEAT SLOWS IT DOWN; A REPAIR SHOP CAN TEST HOW MUCH IS LEFT."
        else "HEALTHY. KEEPING IT BETWEEN 20% AND 80% WHEN YOU CAN, AND OFF THE CHARGER ONCE FULL, KEEPS IT THAT WAY LONGER.")
    val free = freeBytes.coerceAtLeast(0); val part = if (totalBytes > 0) free.toFloat() / totalBytes else 1f
    val tight = part < .1f || free < 5L * 1024 * 1024 * 1024
    val storage = CheckCard("STORAGE", "${dataText(free)} FREE", "${((1 - part) * 100).toInt()}% USED", if (tight) CheckState.WATCH else CheckState.GOOD,
        if (tight) "RUNNING LOW. CLEARING DOWNLOADS, OLD VIDEOS AND THE CACHE OF YOUR BIGGEST APPS FREES THE MOST; THE PHONE SLOWS DOWN WHEN IT'S NEARLY FULL."
        else "PLENTY OF ROOM. BELOW A TENTH FREE THE PHONE STARTS TO SLOW DOWN, SO IT'S WORTH A TIDY BEFORE THEN.")
    val hot = (tempC ?: 0f) >= 40f
    val warmth = CheckCard("TEMPERATURE", tempC?.let { "%.0f°C".format(it) } ?: "--", if (hot) "WARM" else "NORMAL", if (hot) CheckState.WATCH else CheckState.GOOD,
        if (hot) "WARM. TAKE IT OFF THE CHARGER, CLOSE GAMES AND THE CAMERA, AND KEEP IT OUT OF THE SUN UNTIL IT COOLS DOWN."
        else "COOL ENOUGH. HEAT IS WHAT AGES A BATTERY FASTEST, SO CHARGING IN A COOL SPOT HELPS.")
    val months = patch?.let { ChronoUnit.MONTHS.between(it, today) }
    val old = months == null || months >= 6
    val system = CheckCard("SYSTEM", "ANDROID $android", months?.let { if (it < 1) "PATCH THIS MONTH" else "PATCH $it MONTHS OLD" } ?: "PATCH UNKNOWN", if (old) CheckState.WATCH else CheckState.GOOD,
        if (old) "THE SECURITY PATCH IS GETTING OLD. LOOK IN SETTINGS › SYSTEM › SOFTWARE UPDATE; IF NOTHING COMES, THE PHONE MAY BE PAST ITS UPDATES."
        else "UP TO DATE ENOUGH. SECURITY PATCHES USUALLY COME MONTHLY OR QUARTERLY FROM YOUR PHONE'S MAKER.")
    return listOf(battery, storage, warmth, system)
}

/** The line on top of CHECKUP: all good, or how many cards need a look. */
fun checkupSummary(cards: List<CheckCard>): String = cards.count { it.state == CheckState.WATCH }.let { n -> if (n == 0) "ALL GOOD" else if (n == 1) "1 THING TO LOOK AT" else "$n THINGS TO LOOK AT" }
