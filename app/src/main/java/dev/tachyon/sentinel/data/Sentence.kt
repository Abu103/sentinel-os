package dev.tachyon.sentinel.data

// Descriptions read in sentence case; Sentinel's own names, acronyms and the steps of a path (SETTINGS › HOME) stay in capitals
private val keepCaps = setOf("INDEX", "SIGNALS", "ATMOS", "ARSENAL", "SINAIS", "CAELUM", "HUD", "WX", "UV", "OLED", "ID", "MIT", "GPS", "RAM", "CPU", "AQI", "PWR", "NOTIF", "NET", "HDG",
    "QR", "URL", "APK", "USB", "OK", "OS", "GO", "TV")
private val brands = mapOf("SENTINEL" to "Sentinel", "KEYLINE" to "Keyline", "STREAMLINE" to "Streamline", "GITHUB" to "GitHub", "OPEN-METEO" to "Open-Meteo",
    "ANDROID" to "Android", "NOVA" to "Nova", "LAWNCHAIR" to "Lawnchair", "GOOGLE" to "Google", "SPOTIFY" to "Spotify", "KO-FI" to "Ko-fi", "WHATSAPP" to "WhatsApp")
private val phrases = mapOf("cc by 4.0" to "CC BY 4.0", "Streamline core" to "Streamline Core", "do not disturb" to "Do Not Disturb", "a–z" to "A–Z")
private val time = Regex("\\d+[HMSD]")
private val word = Regex("[A-ZÀ-Þ0-9][A-ZÀ-Þ0-9'’–-]*")

/** [text] written in capitals, as a sentence; text that already has small letters is left as it is. */
fun sentence(text: String): String {
    if (text.any(Char::isLowerCase)) return text
    fun near(i: Int, step: Int): Char? { var j = i; while (j in text.indices && text[j] == ' ') j += step; return text.getOrNull(j) }
    var out = word.replace(text) { m ->
        val w = m.value
        when {
            w.matches(time) -> w.lowercase()
            w.any(Char::isDigit) || w in keepCaps || text.getOrNull(m.range.first - 1) == '#' || near(m.range.first - 1, -1) == '›' || near(m.range.last + 1, 1) == '›' -> w
            else -> brands[w] ?: w.lowercase()
        }
    }
    phrases.forEach { (a, b) -> out = out.replace(a, b) }
    // a new sentence after a full stop starts with a capital too
    return out.replaceFirstChar(Char::uppercaseChar).replace(Regex("([.!?] )(\\p{Ll})")) { it.groupValues[1] + it.groupValues[2].uppercase() }
}
