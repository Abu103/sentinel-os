package dev.tachyon.sentinel.data

import java.io.File
import java.io.InputStream

/** The user's wallpaper image and custom font, copied into app storage so they survive restarts. */
class MediaFiles(root: File, private val validFont: (File) -> Boolean) {
    private val dir = File(root, "media").apply { mkdirs() }

    val wallpaper: File? get() = find("wallpaper")
    val wallpaperName: String? get() = name("wallpaper")
    val font: File? get() = find("font")
    val fontName: String? get() = name("font")

    fun saveWallpaper(input: InputStream, name: String): File = store("wallpaper", input, name)

    fun deleteWallpaper() { dir.listFiles { f -> f.name.startsWith("wallpaper.") || f.name == "name.wallpaper.txt" }?.forEach { it.delete() } }

    /** Returns null (and keeps the previous font) when the file isn't a usable font. */
    fun saveFont(input: InputStream, name: String): File? {
        val tmp = File(dir, "incoming.tmp").also { f -> input.use { f.outputStream().use(it::copyTo) } }
        if (!validFont(tmp)) { tmp.delete(); return null }
        return store("font", tmp.inputStream(), name).also { tmp.delete() }
    }

    private fun store(kind: String, input: InputStream, name: String): File {
        dir.listFiles { f -> f.name.startsWith("$kind.") }?.forEach { it.delete() }
        val file = File(dir, "$kind.${name.substringAfterLast('.', "bin").lowercase()}")
        input.use { file.outputStream().use(it::copyTo) }
        File(dir, "name.$kind.txt").writeText(name)
        return file
    }

    private fun find(kind: String) = dir.listFiles { f -> f.name.startsWith("$kind.") }?.firstOrNull()
    private fun name(kind: String) = File(dir, "name.$kind.txt").takeIf { it.exists() && find(kind) != null }?.readText()
}
