package dev.tachyon.sentinel.data

/** Where an OPEN FROM THE ICON launch animation starts, in the source view's pixels. */
data class LaunchSpot(val x: Int, val y: Int, val size: Int)

/**
 * The reveal square around the last tap, clamped inside the source view; without a tap inside the view it sits in the
 * middle. A tiny or empty view still gets a safe 1 px spot at the corner.
 */
fun launchSpot(tapX: Int?, tapY: Int?, width: Int, height: Int): LaunchSpot {
    val w = width.coerceAtLeast(1); val h = height.coerceAtLeast(1)
    val side = (minOf(w, h) * .22f).toInt().coerceIn(1, 220)
    val inside = tapX != null && tapY != null && tapX in 0 until w && tapY in 0 until h
    val cx = if (inside) tapX!! else w / 2
    val cy = if (inside) tapY!! else h / 2
    val x = (cx - side / 2).coerceIn(0, (w - side).coerceAtLeast(0))
    val y = (cy - side / 2).coerceIn(0, (h - side).coerceAtLeast(0))
    return LaunchSpot(x, y, side)
}
