package dev.tachyon.sentinel.data

import android.graphics.Bitmap

/** Where the player shows while music plays: nowhere, as a bar above the dock, or as a tab beside the clock. */
enum class MediaMode { OFF, BAR, TAB }

/** How the DOCK BAR player looks: the original strip, a card with the cover, or one thin line. */
enum class BarStyle { CLASSIC, COVER, SLIM }

/** How the full player looks: the original HUD sheet, art that fills the top and fades, or the tidy console. Video always uses CLASSIC. */
enum class PlayerLook { CLASSIC, IMMERSE, CONSOLE }

enum class MediaAction { PREV, TOGGLE, NEXT, STOP }

/** What the phone is playing. Times are in ms; [updatedAt] is on the elapsed-realtime clock, like Android's playback state. */
data class Track(
    val title: String, val artist: String, val art: Bitmap?, val playing: Boolean, val app: String,
    val pkg: String = "", val duration: Long = 0, val position: Long = 0, val updatedAt: Long = 0, val speed: Float = 1f,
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

fun clockText(ms: Long) = "%02d:%02d".format(ms / 60_000, ms / 1000 % 60)
