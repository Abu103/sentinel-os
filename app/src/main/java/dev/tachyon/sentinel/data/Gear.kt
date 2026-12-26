package dev.tachyon.sentinel.data

/** A connected Bluetooth device and its battery, when it reports one. */
data class Gear(val name: String, val battery: Int?)

/** The DEVS readout's value: the lowest battery among what's connected, or how many are on when none report one. */
fun gearText(list: List<Gear>?): String = when {
    list == null -> "--"
    list.isEmpty() -> "NONE"
    else -> list.mapNotNull { it.battery }.minOrNull()?.let { "$it%" } ?: "${list.size} ON"
}
