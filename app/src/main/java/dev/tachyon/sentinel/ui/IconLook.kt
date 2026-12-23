package dev.tachyon.sentinel.ui

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import dev.tachyon.sentinel.data.UiIcons
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** One path of an icon: its fill (0 none, 0.4 the soft two-tone layer, 1 solid), whether it is stroked, its fill rule, and its own line width when it has one. */
@Serializable
data class IconPart(val d: String, val f: Float = 0f, val s: Boolean = true, val e: Boolean = false, val w: Float = 0f)

/** An icon set kept as data, by icon name, then style ("stroke", "fill-sharp"…). Custom sets can come in later in the same shape. */
class IconPack(private val art: Map<String, Map<String, List<IconPart>>>) {
    fun art(name: String, style: UiIcons, sharp: Boolean): List<IconPart>? = art[name]?.get(style.folder + if (sharp && !style.core) "-sharp" else "")
    val names get() = art.keys

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        fun parse(text: String) = IconPack(json.decodeFromString(text))
        // read once and kept: the file is parsed off the main thread the first time a Keyline style is worn
        @Volatile private var keyline: IconPack? = null
        /** Keyline's art if it has been read already, without reading it. */
        val loaded get() = keyline
        fun keyline(ctx: Context): IconPack = keyline ?: IconPack(
            // Keyline's styles and Streamline Core's sit side by side under the same icon names
            listOf("icons/keyline.json", "icons/core.json").map { f -> json.decodeFromString<Map<String, Map<String, List<IconPart>>>>(ctx.assets.open(f).bufferedReader().use { it.readText() }) }
                .reduce { a, b -> (a.keys + b.keys).associateWith { k -> a[k].orEmpty() + b[k].orEmpty() } },
        ).also { keyline = it }
    }
}

/** How line icons draw right now: today's paths, or [pack]'s art for them; the weight scales every line. */
data class IconLook(val style: UiIcons = UiIcons.SENTINEL, val sharp: Boolean = false, val weight: Float = 2f, val pack: IconPack? = null) {
    fun art(path: String) = if (style == UiIcons.SENTINEL) null else keylineNames[path]?.let { pack?.art(it, style, sharp) }
}

val LocalIconLook = staticCompositionLocalOf { IconLook() }

/** Each of today's icons and its Keyline counterpart; icons missing here always draw as they are. */
val keylineNames = mapOf(
    Lucide.ALARM to "alarm-clock",
    Lucide.ARCHIVE to "archive",
    Lucide.ATMOS to "cloud-sun",
    Lucide.BATTERY to "battery-medium",
    Lucide.BATTERY_CHARGING to "battery-charging",
    Lucide.BELL to "bell",
    Lucide.BELL_DOT to "bell-dot",
    Lucide.STAR to "star",
    Lucide.CALENDAR to "calendar",
    Lucide.CLOCK to "clock",
    Lucide.CLOUD to "cloud",
    Lucide.COMPASS to "compass",
    Lucide.DATA to "arrow-down-up",
    Lucide.DISPLAY to "monitor",
    Lucide.DOCK to "panel-bottom",
    Lucide.DRIVE to "hard-drive",
    Lucide.DRIZZLE to "cloud-drizzle",
    Lucide.EYE_OFF to "eye-off",
    Lucide.FILTER to "sliders-horizontal",
    Lucide.FOG to "cloud-fog",
    Lucide.GAUGE to "gauge",
    Lucide.GRID to "grid-2x2",
    Lucide.HAND to "hand-pointer",
    Lucide.HOME to "house",
    Lucide.HOURGLASS to "hourglass",
    Lucide.IMAGE to "image",
    Lucide.LIST to "list",
    Lucide.MOON to "moon",
    Lucide.NEXT to "chevron-right",
    Lucide.PALETTE to "palette",
    Lucide.PLUS to "plus",
    Lucide.PREV to "chevron-left",
    Lucide.RAIN to "cloud-rain",
    Lucide.SEARCH to "search",
    Lucide.SHAPES to "shapes",
    Lucide.SHIELD to "shield-check",
    Lucide.SNOW to "cloud-snow",
    Lucide.SORT to "arrow-down-wide-narrow",
    Lucide.STEPS to "footprints",
    Lucide.STORM to "cloud-lightning",
    Lucide.SUN to "sun",
    Lucide.SUNRISE to "sunrise",
    Lucide.SUNSET to "sunset",
    Lucide.SYSTEM to "cpu",
    Lucide.TYPE to "type",
    Lucide.USER to "user",
    Lucide.VISUALIZER to "audio-lines",
    Lucide.WIFI to "wifi",
    Lucide.WIFI_OFF to "wifi-exclamation",
    Icons.CHECK to "check",
    Icons.CLOSE to "x",
    Icons.DOWN to "chevron-down",
    Icons.GEAR to "settings",
    Icons.LEFT to "chevron-left",
    Icons.LOCK to "lock",
    Icons.RIGHT to "chevron-right",
    Icons.SLIDERS to "sliders-horizontal",
    Icons.UP to "chevron-up",
    Icons.UPDATE to "download",
    Icons.UPLOAD to "upload",
)
