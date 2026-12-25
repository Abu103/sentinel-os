package dev.tachyon.sentinel.data

import kotlin.math.roundToInt

/** One line of the CHECKUP page: an area, its value now, a tip and whether it wants attention. */
data class CheckupRow(val area: String, val value: String, val tip: String, val warn: Boolean)

fun batteryTip(level: Int?, charging: Boolean): String = when {
    charging -> "CHARGING · UNPLUG ONCE IT'S FULL"
    level == null -> "NO READING YET"
    level <= 15 -> "LOW · PLUG IT IN SOON"
    level >= 80 -> "PLENTY LEFT · TOP UP OVERNIGHT"
    else -> "IN GOOD SHAPE · KEEP IT BETWEEN 20 AND 80"
}

fun storageTip(used: Int): String = when {
    used >= 90 -> "ALMOST FULL · CLEAR SOME SPACE"
    used >= 75 -> "GETTING FULL · REMOVE OLD BACKUPS"
    else -> "ROOM TO SPARE"
}

fun updateTip(available: String?, enabled: Boolean): String = when {
    !enabled -> "UPDATE CHECK IS OFF · TURN IT ON IN SYSTEM"
    available != null -> "UPDATE ${available.removePrefix("v")} IS OUT · SEE WHAT'S NEW IN SIGNALS"
    else -> "UP TO DATE"
}

fun temperatureTip(tempC: Float?): String = when {
    tempC == null -> "NO READING YET"
    tempC >= 40f -> "HOT · TAKE IT OFF THE CHARGER OR OUT OF THE SUN"
    tempC >= 35f -> "WARM · LET IT COOL DOWN"
    else -> "COOL AND NORMAL"
}

/** The four CHECKUP lines from the state now; [version] and the newer release (null when none) head the updates line. */
fun checkupRows(level: Int?, charging: Boolean, tempC: Float?, storageUsed: Int, version: String, available: String?, updatesEnabled: Boolean): List<CheckupRow> {
    val batteryValue = when { level == null -> "--"; charging -> "$level% · CHARGING"; else -> "$level%" }
    val updatesValue = if (updatesEnabled && available != null) "v$version → ${available.removePrefix("v")}" else "v$version"
    return listOf(
        CheckupRow("BATTERY", batteryValue, batteryTip(level, charging), level != null && !charging && level <= 15),
        CheckupRow("STORAGE", "$storageUsed%", storageTip(storageUsed), storageUsed >= 90),
        CheckupRow("UPDATES", updatesValue, updateTip(available, updatesEnabled), available != null && updatesEnabled),
        CheckupRow("TEMPERATURE", tempC?.let { "${it.roundToInt()}°" } ?: "--", temperatureTip(tempC), tempC != null && tempC >= 40f),
    )
}
