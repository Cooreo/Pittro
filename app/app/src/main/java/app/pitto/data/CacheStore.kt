package app.pitto.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

/** Pamięć podręczna: ostatnia poprawnie pobrana wersja JSON-a. */
data class CachedClass(
    val file: String,
    val raw: String,
    val savedAtMillis: Long
)

private val Context.cacheDataStore: DataStore<Preferences> by preferencesDataStore(name = "pitto_cache")

class CacheStore(private val context: Context) {

    private object Keys {
        val CLASSES_JSON = stringPreferencesKey("classes_json")
        val CLASS_JSON = stringPreferencesKey("class_json")
        val CLASS_FILE = stringPreferencesKey("class_file")
        val CLASS_SAVED_AT = longPreferencesKey("class_saved_at")
    }

    suspend fun saveClassesJson(raw: String) {
        context.cacheDataStore.edit { it[Keys.CLASSES_JSON] = raw }
    }

    suspend fun readClassesJson(): String? {
        val preferences = context.cacheDataStore.data.first()
        return preferences[Keys.CLASSES_JSON]
    }

    suspend fun saveClassJson(file: String, raw: String, savedAtMillis: Long) {
        context.cacheDataStore.edit { preferences ->
            preferences[Keys.CLASS_JSON] = raw
            preferences[Keys.CLASS_FILE] = file
            preferences[Keys.CLASS_SAVED_AT] = savedAtMillis
        }
    }

    suspend fun readClass(): CachedClass? {
        val preferences = context.cacheDataStore.data.first()
        val raw = preferences[Keys.CLASS_JSON] ?: return null
        val file = preferences[Keys.CLASS_FILE] ?: return null
        val savedAt = preferences[Keys.CLASS_SAVED_AT] ?: 0L
        return CachedClass(file = file, raw = raw, savedAtMillis = savedAt)
    }
}
