package vn.edu.lumagallery.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import vn.edu.lumagallery.core.designsystem.ThemeMode

data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val reduceMotion: Boolean = false,
    /** Số cột mặc định của lưới: 1, 3, 5 hoặc 7. */
    val defaultColumns: Int = 3,
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore("luma_settings")

class SettingsStore(private val context: Context) {
    private object Keys {
        val theme = stringPreferencesKey("theme")
        val reduceMotion = booleanPreferencesKey("reduce_motion")
        val columns = intPreferencesKey("default_columns")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            theme = p[Keys.theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            reduceMotion = p[Keys.reduceMotion] ?: false,
            defaultColumns = (p[Keys.columns] ?: 3).takeIf { it in COLUMN_STEPS } ?: 3,
        )
    }

    suspend fun setTheme(mode: ThemeMode) { context.dataStore.edit { it[Keys.theme] = mode.name } }
    suspend fun setReduceMotion(on: Boolean) { context.dataStore.edit { it[Keys.reduceMotion] = on } }
    suspend fun setDefaultColumns(n: Int) { context.dataStore.edit { it[Keys.columns] = n } }

    companion object {
        val COLUMN_STEPS = listOf(1, 3, 5, 7)
    }
}
