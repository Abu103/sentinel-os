package dev.tachyon.sentinel.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.notes by preferencesDataStore("note")

/** The quick note: one line of anything, under the clock until it is cleared. */
class NoteStore(private val context: Context) {
    val note: Flow<String> = context.notes.data.map { it[KEY] ?: "" }

    suspend fun set(text: String) = context.notes.edit { it[KEY] = text.take(140) }

    companion object { private val KEY = stringPreferencesKey("note") }
}

/** The note cut for the home line: the first line only, so it never pushes the readouts away. */
fun homeNote(note: String): String = note.trim().lineSequence().firstOrNull().orEmpty().take(60)
