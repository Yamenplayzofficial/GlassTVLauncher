package com.glasstv.launcher

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.launcherDataStore by preferencesDataStore(name = "launcher_layout")

private const val MAX_RECENTS = 10

private fun String?.toKeyList(): List<String> =
    this?.split('\n')?.filter { it.isNotBlank() } ?: emptyList()

/** Persists the app arrangement, recent apps and appearance settings. */
class LayoutStore(private val context: Context) {

    private object Keys {
        val ORDER = stringPreferencesKey("app_order")
        val RECENTS = stringPreferencesKey("recent_apps")
        val GLASS = floatPreferencesKey("glass_intensity")
    }

    val order: Flow<List<String>> =
        context.launcherDataStore.data.map { it[Keys.ORDER].toKeyList() }

    val recents: Flow<List<String>> =
        context.launcherDataStore.data.map { it[Keys.RECENTS].toKeyList() }

    val glass: Flow<Float> =
        context.launcherDataStore.data.map { it[Keys.GLASS] ?: 1f }

    suspend fun saveOrder(keys: List<String>) {
        context.launcherDataStore.edit { it[Keys.ORDER] = keys.joinToString("\n") }
    }

    suspend fun pushRecent(key: String) {
        context.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.RECENTS].toKeyList().filter { it != key }
            prefs[Keys.RECENTS] = (listOf(key) + current).take(MAX_RECENTS).joinToString("\n")
        }
    }

    suspend fun saveGlass(value: Float) {
        context.launcherDataStore.edit { it[Keys.GLASS] = value }
    }
}
