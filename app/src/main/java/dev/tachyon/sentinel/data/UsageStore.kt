package dev.tachyon.sentinel.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.usage by preferencesDataStore("usage")

/** Launch counts for the USAGE sort, and the last launch of each app for SMART and the recents row. */
class UsageStore(private val context: Context) {
    val uses: Flow<Map<String, Int>> = context.usage.data.map { p ->
        p.asMap().entries.mapNotNull { (k, v) -> (v as? Int)?.let { k.name to it } }.toMap()
    }

    /** When each app was last launched, on the wall clock, so SMART order and the recent row can read them. */
    val lasts: Flow<Map<String, Long>> = context.usage.data.map { p ->
        p.asMap().entries.mapNotNull { (k, v) -> (v as? Long)?.let { k.name.removeSuffix(AT) to it } }.toMap()
    }

    suspend fun bump(key: String) {
        val k = intPreferencesKey(key); val at = longPreferencesKey(key + AT)
        val now = System.currentTimeMillis()
        context.usage.edit { it[k] = (it[k] ?: 0) + 1; it[at] = now }
    }

    companion object { private const val AT = "·at" }
}
