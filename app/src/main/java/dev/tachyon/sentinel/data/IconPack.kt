package dev.tachyon.sentinel.data

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

/** Icons: Sentinel's monochrome look, or each app's own colors. */
enum class IconStyle { MONO, COLOR, THEMED }

/** Where the line icons come from: Sentinel's own, or one of Keyline's four styles (Keyline Icons, MIT). */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
enum class UiIcons(val folder: String) {
    @JsonNames("TODAY") SENTINEL(""), STROKE("stroke"), TWO_TONE("two-tone"), DUOTONE("duotone"), FILL("fill");
    val label get() = name.replace('_', '-')
}

/** A hand-picked icon, stored per app as "pack/drawable". */
fun iconRef(pack: String, drawable: String) = "$pack/$drawable"

fun parseIconRef(ref: String): Pair<String, String>? = ref.split('/', limit = 2).takeIf { it.size == 2 && it.all(String::isNotBlank) }?.let { it[0] to it[1] }

/** "ComponentInfo{pkg/activity}" from an icon pack's appfilter to "pkg/activity"; null for anything else. */
fun componentOf(raw: String): String? =
    raw.trim().takeIf { it.startsWith("ComponentInfo{") && it.endsWith("}") }?.removePrefix("ComponentInfo{")?.removeSuffix("}")?.takeIf { '/' in it }
