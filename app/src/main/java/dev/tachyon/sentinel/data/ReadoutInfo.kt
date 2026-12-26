package dev.tachyon.sentinel.data

/** The groups readouts are listed in on the READOUTS page. */
enum class ReadoutGroup { DEVICE, YOU, OUTSIDE }

/** Where a readout is listed and what it shows, in plain words, so nobody has to know HDG or STOR by heart. */
fun readoutInfo(r: Readout): Pair<ReadoutGroup, String> = when (r) {
    Readout.PWR -> ReadoutGroup.DEVICE to "Battery level"
    Readout.TEMP -> ReadoutGroup.DEVICE to "How warm the battery is"
    Readout.RAM -> ReadoutGroup.DEVICE to "Memory in use"
    Readout.STOR -> ReadoutGroup.DEVICE to "Storage in use"
    Readout.NET -> ReadoutGroup.DEVICE to "Connection and speed"
    Readout.DEVS -> ReadoutGroup.DEVICE to "Earbuds, watch and other Bluetooth gear, with their battery"
    Readout.DATA -> ReadoutGroup.DEVICE to "Mobile data used this month"
    Readout.NOTIF -> ReadoutGroup.YOU to "Notifications waiting"
    Readout.STEPS -> ReadoutGroup.YOU to "Steps walked today"
    Readout.ALARM -> ReadoutGroup.YOU to "Next alarm"
    Readout.NEXT -> ReadoutGroup.YOU to "Next event in your calendar"
    Readout.COUNT -> ReadoutGroup.YOU to "Days left to a date you set"
    Readout.SCREEN -> ReadoutGroup.YOU to "Screen time today"
    Readout.DAY -> ReadoutGroup.YOU to "How much of the day has passed"
    Readout.WX -> ReadoutGroup.OUTSIDE to "Weather now"
    Readout.RAIN -> ReadoutGroup.OUTSIDE to "Highest chance of rain today"
    Readout.UV -> ReadoutGroup.OUTSIDE to "UV index now"
    Readout.AIR -> ReadoutGroup.OUTSIDE to "Air quality, US index"
    Readout.MOON -> ReadoutGroup.OUTSIDE to "How much of the moon is lit"
    Readout.SUN -> ReadoutGroup.OUTSIDE to "Next sunrise or sunset"
    Readout.HDG -> ReadoutGroup.OUTSIDE to "Compass heading"
}

/** Puts [r] in slot [i]; when it already sits in another slot the two swap, so nothing shows twice. */
fun <T> pickSlot(slots: List<T>, i: Int, r: T): List<T> = slots.toMutableList().apply {
    val at = indexOf(r)
    if (at >= 0 && at != i) this[at] = this[i]
    this[i] = r
}

/** A readout's value as a 0 to 1 share when it is written as a percentage ("84%"); null for anything else. */
fun percentValue(text: String): Float? {
    val t = text.trim()
    if (!t.endsWith("%")) return null
    val n = t.removeSuffix("%").trim().toFloatOrNull() ?: return null
    return (n / 100f).coerceIn(0f, 1f)
}
