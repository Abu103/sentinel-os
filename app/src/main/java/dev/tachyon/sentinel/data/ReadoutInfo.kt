package dev.tachyon.sentinel.data

/** The groups readouts are listed in on the READOUTS page. */
enum class ReadoutGroup { DEVICE, YOU, OUTSIDE }

/** Where a readout is listed and what it shows, in plain words, so nobody has to know HDG or STOR by heart. */
fun readoutInfo(r: Readout): Pair<ReadoutGroup, String> = when (r) {
    Readout.PWR -> ReadoutGroup.DEVICE to "Battery level"
    Readout.FUEL -> ReadoutGroup.DEVICE to "Battery time left at this pace"
    Readout.STOR -> ReadoutGroup.DEVICE to "Storage in use"
    Readout.NET -> ReadoutGroup.DEVICE to "Connection and speed"
    Readout.DATA -> ReadoutGroup.DEVICE to "Mobile data used this month"
    Readout.NOTIF -> ReadoutGroup.YOU to "Notifications waiting"
    Readout.STEPS -> ReadoutGroup.YOU to "Steps walked today"
    Readout.ALARM -> ReadoutGroup.YOU to "Next alarm"
    Readout.NEXT -> ReadoutGroup.YOU to "Next event in your calendar"
    Readout.COUNT -> ReadoutGroup.YOU to "Days left to a date you set"
    Readout.WX -> ReadoutGroup.OUTSIDE to "Weather now"
    Readout.SUN -> ReadoutGroup.OUTSIDE to "Next sunrise or sunset"
    Readout.HDG -> ReadoutGroup.OUTSIDE to "Compass heading"
}

/** Puts [r] in slot [i]; when it already sits in another slot the two swap, so nothing shows twice. */
fun pickSlot(slots: List<Readout>, i: Int, r: Readout): List<Readout> = slots.toMutableList().apply {
    val at = indexOf(r)
    if (at >= 0 && at != i) this[at] = this[i]
    this[i] = r
}
