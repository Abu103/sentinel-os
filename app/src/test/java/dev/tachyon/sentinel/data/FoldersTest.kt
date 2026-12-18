package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FoldersTest {
    @Test fun appsMoveBetweenFoldersAndEmptyOnesGoAway() {
        val one = Settings().putInFolder("a/b#0", " work ")
        assertEquals(mapOf("WORK" to listOf("a/b#0")), one.folders)
        val two = one.putInFolder("c/d#0", "WORK").putInFolder("a/b#0", "GAMES")
        assertEquals(mapOf("WORK" to listOf("c/d#0"), "GAMES" to listOf("a/b#0")), two.folders)
        assertEquals("GAMES", two.folderOf("a/b#0"))
        val three = two.putInFolder("c/d#0", null)
        assertEquals(mapOf("GAMES" to listOf("a/b#0")), three.folders)
        assertNull(three.folderOf("c/d#0"))
    }

    @Test fun foldersKeep() {
        val s = Settings(folders = mapOf("WORK" to listOf("a/b#0", "c/d#0")))
        assertEquals(s, decodeSettings(encodeSettings(s)))
    }
}
