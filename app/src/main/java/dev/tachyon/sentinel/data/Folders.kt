package dev.tachyon.sentinel.data

/** The folder [key] sits in, or null. */
fun Settings.folderOf(key: String): String? = folders.entries.firstOrNull { key in it.value }?.key

/** [key] moved into [folder] (made if new), or out of any folder with null; a folder left empty goes away. */
fun Settings.putInFolder(key: String, folder: String?): Settings {
    val name = folder?.trim()?.uppercase()?.take(14)?.ifEmpty { null }
    val out = folders.mapValues { (_, keys) -> keys - key }
    val moved = if (name == null) out else out + (name to ((out[name] ?: emptyList()) + key))
    return copy(folders = moved.filterValues { it.isNotEmpty() })
}
