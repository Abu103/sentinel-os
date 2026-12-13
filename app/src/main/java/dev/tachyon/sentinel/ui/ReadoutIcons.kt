package dev.tachyon.sentinel.ui

import dev.tachyon.sentinel.data.Readout

/*
 * Readout icons from Lucide (lucide.dev), on its 24 grid and drawn with round 2-wide strokes.
 * ISC License. Copyright (c) for portions of Lucide are held by Cole Bemis 2013-2026 as part of Feather (MIT).
 * All other copyright (c) for Lucide are held by Lucide Contributors 2026. Permission to use, copy, modify, and/or
 * distribute this software for any purpose with or without fee is hereby granted, provided that the above copyright
 * notice and this permission notice appear in all copies.
 */
object Lucide {
    const val LIST = "M3 5h.01M3 12h.01M3 19h.01M8 5h13M8 12h13M8 19h13"
    const val GRID = "M5 3h4a2 2 0 0 1 2 2v4a2 2 0 0 1 -2 2h-4a2 2 0 0 1 -2 -2v-4a2 2 0 0 1 2 -2ZM15 3h4a2 2 0 0 1 2 2v4a2 2 0 0 1 -2 2h-4a2 2 0 0 1 -2 -2v-4a2 2 0 0 1 2 -2ZM5 13h4a2 2 0 0 1 2 2v4a2 2 0 0 1 -2 2h-4a2 2 0 0 1 -2 -2v-4a2 2 0 0 1 2 -2ZM15 13h4a2 2 0 0 1 2 2v4a2 2 0 0 1 -2 2h-4a2 2 0 0 1 -2 -2v-4a2 2 0 0 1 2 -2Z"
    const val PREV = "m15 18-6-6 6-6"
    const val NEXT = "m9 18 6-6-6-6"
    const val PLUS = "M5 12h14M12 5v14"
    const val SEARCH = "m21 21-4.34-4.34M3 11a8 8 0 1 0 16 0a8 8 0 1 0 -16 0"
    const val SORT = "m3 16 4 4 4-4M7 20V4M11 4h10M11 8h7M11 12h4"
    const val FILTER = "M10 5H3M12 19H3M14 3v4M16 17v4M21 12h-9M21 19h-5M21 5h-7M8 10v4M8 12H3"
    const val BATTERY = "M10 14v-4M22 14v-4M6 14v-4M4 6h12a2 2 0 0 1 2 2v8a2 2 0 0 1 -2 2h-12a2 2 0 0 1 -2 -2v-8a2 2 0 0 1 2 -2Z"
    const val BATTERY_CHARGING = "m11 7-3 5h4l-3 5M14.856 6H16a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-2.935M22 14v-4M5.14 18H4a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h2.936"
    const val FUEL = "M14 13h2a2 2 0 0 1 2 2v2a2 2 0 0 0 4 0v-6.998a2 2 0 0 0-.59-1.42L18 5M14 21V5a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2v16M2 21h13M3 9h11"
    const val WIFI = "M12 20h.01M2 8.82a15 15 0 0 1 20 0M5 12.859a10 10 0 0 1 14 0M8.5 16.429a5 5 0 0 1 7 0"
    const val WIFI_OFF = "M12 20h.01M8.5 16.429a5 5 0 0 1 7 0M5 12.859a10 10 0 0 1 5.17-2.69M19 12.859a10 10 0 0 0-2.007-1.523M2 8.82a15 15 0 0 1 4.177-2.643M22 8.82a15 15 0 0 0-11.288-3.764m2 2 20 20"
    const val DRIVE = "M10 16h.01M2.212 11.577a2 2 0 0 0-.212.896V18a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-5.527a2 2 0 0 0-.212-.896L18.55 5.11A2 2 0 0 0 16.76 4H7.24a2 2 0 0 0-1.79 1.11zM21.946 12.013H2.054M6 16h.01"
    const val DATA = "m3 16 4 4 4-4M7 20V4m21 8-4-4-4 4M17 4v16"
    const val SUNSET = "M12 9V3m15 6-3 3-3-3M16 17a4 4 0 00-8 0m19.07 9.93-1.41 1.41M2 17h2M20 17h2M22 21H2m4.93 9.93 1.41 1.41"
    const val SUNRISE = "M12 3v6M16 17a4 4 0 00-8 0m19.07 9.93-1.41 1.41M2 17h2M20 17h2M22 21H2m4.93 9.93 1.41 1.41m9 6 3-3 3 3"
    const val HOURGLASS = "M5 22h14M5 2h14M17 22v-4.172a2 2 0 0 0-.586-1.414L12 12l-4.414 4.414A2 2 0 0 0 7 17.828V22M7 2v4.172a2 2 0 0 0 .586 1.414L12 12l4.414-4.414A2 2 0 0 0 17 6.172V2"
    const val CALENDAR = "M16 2v3M17 15.5v1.7l1 .625M21 8.936V5a2 2 0 00-2-2H5a2 2 0 00-2 2v14a2 2 0 002 2h3.935M3 9h9.873M8 2v3M12 17a5 5 0 1 0 10 0a5 5 0 1 0 -10 0"
    const val BELL = "M10.268 21a2 2 0 0 0 3.464 0M3.262 15.326A1 1 0 0 0 4 17h16a1 1 0 0 0 .74-1.673C19.41 13.956 18 12.499 18 8A6 6 0 0 0 6 8c0 4.499-1.411 5.956-2.738 7.326"
    const val BELL_DOT = "M10.268 21a2 2 0 0 0 3.464 0M11.68 2.009A6 6 0 0 0 6 8c0 4.499-1.411 5.956-2.738 7.326A1 1 0 0 0 4 17h16a1 1 0 0 0 .74-1.673c-.824-.85-1.678-1.731-2.21-3.348M15 5a3 3 0 1 0 6 0a3 3 0 1 0 -6 0"
    const val ALARM = "M4 13a8 8 0 1 0 16 0a8 8 0 1 0 -16 0M12 9v4l2 2M5 3 2 6m22 6-3-3M6.38 18.7 4 21M17.64 18.67 20 21"
    const val STEPS = "M4 16v-2.38C4 11.5 2.97 10.5 3 8c.03-2.72 1.49-6 4.5-6C9.37 2 10 3.8 10 5.5c0 3.11-2 5.66-2 8.68V16a2 2 0 1 1-4 0ZM20 20v-2.38c0-2.12 1.03-3.12 1-5.62-.03-2.72-1.49-6-4.5-6C14.63 6 14 7.8 14 9.5c0 3.11 2 5.66 2 8.68V20a2 2 0 1 0 4 0ZM16 17h4M4 13h4"
    const val COMPASS = "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0m16.24 7.76-1.804 5.411a2 2 0 0 1-1.265 1.265L7.76 16.24l1.804-5.411a2 2 0 0 1 1.265-1.265z"
    const val SUN = "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0M12 2v2M12 20v2m4.93 4.93 1.41 1.41m17.66 17.66 1.41 1.41M2 12h2M20 12h2m6.34 17.66-1.41 1.41m19.07 4.93-1.41 1.41"
    const val MOON = "M20.985 12.486a9 9 0 1 1-9.473-9.472c.405-.022.617.46.402.803a6 6 0 0 0 8.268 8.268c.344-.215.825-.004.803.401"
    const val CLOUD = "M17.5 19H9a7 7 0 1 1 6.71-9h1.79a4.5 4.5 0 1 1 0 9Z"
    const val FOG = "M4 14.899A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 2.5 8.242M16 17H7M17 21H9"
    const val DRIZZLE = "M4 14.899A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 2.5 8.242M8 19v1M8 14v1M16 19v1M16 14v1M12 21v1M12 16v1"
    const val RAIN = "M4 14.899A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 2.5 8.242M16 14v6M8 14v6M12 16v6"
    const val SNOW = "M4 14.899A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 2.5 8.242M8 15h.01M8 19h.01M12 17h.01M12 21h.01M16 15h.01M16 19h.01"
    const val STORM = "M6 16.326A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 .5 8.973m13 12-3 5h4l-3 5"}

/** The badge icon on a readout's line; charging, new signals and the sky change it. */
fun readoutIcon(r: Readout, charging: Boolean = false, alert: Boolean = false, sky: String? = null): String = when (r) {
    Readout.PWR -> if (charging) Lucide.BATTERY_CHARGING else Lucide.BATTERY
    Readout.FUEL -> if (charging) Lucide.BATTERY_CHARGING else Lucide.FUEL
    Readout.NET -> Lucide.WIFI
    Readout.STOR -> Lucide.DRIVE
    Readout.DATA -> Lucide.DATA
    Readout.SUN -> Lucide.SUNSET
    Readout.COUNT -> Lucide.HOURGLASS
    Readout.NEXT -> Lucide.CALENDAR
    Readout.WX -> when (sky) {
        "CLEAR" -> Lucide.SUN; "CLOUDY" -> Lucide.CLOUD; "FOG" -> Lucide.FOG; "DRIZZLE" -> Lucide.DRIZZLE
        "RAIN" -> Lucide.RAIN; "SNOW" -> Lucide.SNOW; "STORM" -> Lucide.STORM; else -> Lucide.CLOUD
    }
    Readout.NOTIF -> if (alert) Lucide.BELL_DOT else Lucide.BELL
    Readout.ALARM -> Lucide.ALARM
    Readout.STEPS -> Lucide.STEPS
    Readout.HDG -> Lucide.COMPASS
}
