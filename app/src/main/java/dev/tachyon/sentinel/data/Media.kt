package dev.tachyon.sentinel.data

import android.graphics.Bitmap

/** Where the player shows while music plays: nowhere, as a bar above the dock, or as a tab beside the clock. */
enum class MediaMode { OFF, BAR, TAB }

/** How the DOCK BAR player looks: the original strip, a card with the cover, or one thin line. */
enum class BarStyle { CLASSIC, COVER, SLIM }

/** How the full player looks: the original HUD sheet, art that fills the top and fades, or the tidy console. Video always uses CLASSIC. */
enum class PlayerLook { CLASSIC, IMMERSE, CONSOLE, VINYL, TAPE, ORBIT, TILES }

enum class MediaAction { PREV, TOGGLE, NEXT, STOP }

/** What the phone is playing. Times are in ms; [updatedAt] is on the elapsed-realtime clock, like Android's playback state. */
data class Track(
    val title: String, val artist: String, val art: Bitmap?, val playing: Boolean, val app: String,
    val pkg: String = "", val duration: Long = 0, val position: Long = 0, val updatedAt: Long = 0, val speed: Float = 1f,
    val next: String = "",
) {
    val id get() = "$pkg/$title"
}

/** Position at [now], counting forward while playing and stopping at the end of the track. */
fun Track.elapsed(now: Long): Long {
    val at = if (playing) position + ((now - updatedAt) * speed).toLong() else position
    return if (duration > 0) at.coerceIn(0, duration) else at.coerceAtLeast(0)
}

/** A dismissed player stays away until the next track. */
fun Track.visible(dismissed: String?) = id != dismissed

/** The title after the [active] item in a player's queue, or "" at the end or with no queue. */
fun upNext(queue: List<Pair<Long, String>>, active: Long): String =
    queue.indexOfFirst { it.first == active }.takeIf { it >= 0 }?.let { queue.getOrNull(it + 1)?.second }.orEmpty()

/** When a sleep timer of [minutes] set at [now] ends: never for 0, at the end of the song ([left] ms away) for -1. */
fun sleepAt(minutes: Int, now: Long, left: Long?): Long? = when {
    minutes > 0 -> now + minutes * 60_000L
    minutes < 0 -> left?.takeIf { it > 0 }?.let { now + it }
    else -> null
}

fun clockText(ms: Long) = "%02d:%02d".format(ms / 60_000, ms / 1000 % 60)
