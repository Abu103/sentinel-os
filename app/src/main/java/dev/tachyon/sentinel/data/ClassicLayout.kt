package dev.tachyon.sentinel.data

/** CLASSIC's widgets and the size each one comes in. Any can be resized from 2 × 1 up to 4 × 4. */
enum class Widget(val title: String, val cols: Int, val rows: Int) {
    CLOCK("CLOCK AND WEATHER", 4, 2), PLAYER("PLAYER", 4, 1), NEXT("NEXT EVENTS", 2, 2), POWER("POWER", 2, 1), WEATHER("WEATHER", 2, 1),
}

/** A spot on CLASSIC's pages: an app or a widget at a size. Saved as text: the app's key, or "w:CLOCK@4x2". */
data class Tile(val app: String? = null, val widget: Widget? = null, val cols: Int = 1, val rows: Int = 1, val hosted: Int? = null) {
    val code get() = hosted?.let { "aw:$it@${cols}x$rows" } ?: widget?.let { "w:${it.name}@${cols}x$rows" } ?: app.orEmpty()
    /** Sentinel's own widget or an Android one: both resize. */
    val sized get() = widget != null || hosted != null

    companion object {
        fun of(w: Widget) = Tile(widget = w, cols = w.cols, rows = w.rows)

        /** A saved spot back; null for a widget this version doesn't know. */
        fun parse(code: String): Tile? = if (code.startsWith("aw:")) runCatching {
            // an Android widget: "aw:<host id>@4x2"
            val (id, size) = code.removePrefix("aw:").split('@')
            val (c, r) = size.split('x').map(String::toInt)
            Tile(hosted = id.toInt(), cols = c.coerceIn(2, 4), rows = r.coerceIn(1, 4))
        }.getOrNull() else if (!code.startsWith("w:")) Tile(app = code) else runCatching {
            val (name, size) = code.removePrefix("w:").split('@')
            val (c, r) = size.split('x').map(String::toInt)
            Tile(widget = Widget.valueOf(name), cols = c.coerceIn(2, 4), rows = r.coerceIn(1, 4))
        }.getOrNull()
    }
}

typealias Pages = List<List<String>>

/** Where each tile sits on a page four columns wide, as (row, column): in order, each in the first gap it fits, like Android's grid. */
fun pack(tiles: List<Tile>, cols: Int = 4): List<Pair<Int, Int>> {
    val taken = HashSet<Pair<Int, Int>>()
    return tiles.map { t ->
        val w = t.cols.coerceAtMost(cols)
        generateSequence(0) { it + 1 }.firstNotNullOf { row ->
            (0..cols - w).firstOrNull { c -> (0 until t.rows).all { dr -> (0 until w).all { dc -> (row + dr to c + dc) !in taken } } }?.let { col ->
                for (dr in 0 until t.rows) for (dc in 0 until w) taken += row + dr to col + dc
                row to col
            }
        }
    }
}

/** How many rows a page's tiles take. */
fun rowsUsed(tiles: List<Tile>): Int = pack(tiles).zip(tiles).maxOfOrNull { (at, t) -> at.first + t.rows } ?: 0

fun Pages.tiles(page: Int): List<Tile> = getOrNull(page).orEmpty().mapNotNull(Tile::parse)

/** The pages before the first edit: the clock, four apps, the player, next events and four more; then power, weather and twelve. */
fun defaultPages(apps: List<String>): Pages = listOf(
    listOf(Tile.of(Widget.CLOCK).code) + apps.take(4) + listOf(Tile.of(Widget.PLAYER).code, Tile.of(Widget.NEXT).code) + apps.drop(4).take(4),
    listOf(Tile.of(Widget.POWER).code, Tile.of(Widget.WEATHER).code) + apps.drop(8).take(12),
)

private fun Pages.edit(page: Int, change: MutableList<String>.() -> Unit): Pages = mapIndexed { i, p -> if (i == page) p.toMutableList().apply(change) else p }

/** Empty pages go, but one always stays. */
private fun Pages.tidy(): Pages = filter { it.isNotEmpty() }.ifEmpty { listOf(emptyList()) }

fun Pages.takeOff(page: Int, i: Int): Pages = edit(page) { removeAt(i) }.tidy()

/** Swaps two spots, on the same page or across pages. */
fun Pages.swap(a: Pair<Int, Int>, b: Pair<Int, Int>): Pages {
    val x = this[a.first][a.second]; val y = this[b.first][b.second]
    return edit(a.first) { this[a.second] = y }.edit(b.first) { this[b.second] = x }
}

/** A widget at [cols] × [rows], kept within 2 × 1 and 4 × 4 and within the [room] rows a page has. */
fun Pages.resize(page: Int, i: Int, cols: Int, rows: Int, room: Int): Pages {
    val t = Tile.parse(this[page][i])?.takeIf { it.sized } ?: return this
    val next = t.copy(cols = cols.coerceIn(2, 4), rows = rows.coerceIn(1, 4))
    val tried = edit(page) { this[i] = next.code }
    return if (rowsUsed(tried.tiles(page)) <= room) tried else this
}

/** Puts [code] on [page] when it fits in [room] rows, else on the next page with room, else on a new page at the end. */
fun Pages.place(page: Int, code: String, room: Int, first: Boolean = false): Pages {
    val tile = Tile.parse(code) ?: return this
    for (p in page until size) if (rowsUsed(tiles(p) + tile) <= room) return edit(p) { if (first) add(0, code) else add(code) }
    return this + listOf(listOf(code))
}

/** In APPS: an app on [page] comes off; one that isn't goes on. */
fun Pages.toggleApp(page: Int, key: String, room: Int): Pages =
    getOrNull(page)?.indexOf(key)?.takeIf { it >= 0 }?.let { takeOff(page, it) } ?: place(page, key, room)

/** The pages as shown: apps that left the phone (or went hidden or private) drop out. */
fun Pages.shown(keys: Set<String>): Pages = map { p -> p.filter { it.startsWith("w:") || it in keys } }
