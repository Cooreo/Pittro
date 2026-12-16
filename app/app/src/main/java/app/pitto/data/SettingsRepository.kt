package app.pitto.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Ustawienia użytkownika zapisane w DataStore. */
data class PittoSettings(
    val classId: String = DEFAULT_CLASS_ID,
    val accent: String = DEFAULT_ACCENT,
    val notificationsEnabled: Boolean = false,
    val reminderMinuteOfDay: Int = DEFAULT_REMINDER_MINUTE
) {
    companion object {
        const val DEFAULT_CLASS_ID = "1te"
        const val DEFAULT_ACCENT = "DYNAMIC"
        const val DEFAULT_REMINDER_MINUTE = 19 * 60
    }
}

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "pitto_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val CLASS_ID = stringPreferencesKey("class_id")
        val ACCENT = stringPreferencesKey("accent")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
    }

    val settings: Flow<PittoSettings> = context.settingsDataStore.data.map { preferences ->
        PittoSettings(
            classId = preferences[Keys.CLASS_ID]?.takeIf { it.isNotBlank() } ?: PittoSettings.DEFAULT_CLASS_ID,
            accent = preferences[Keys.ACCENT] ?: PittoSettings.DEFAULT_ACCENT,
            notificationsEnabled = preferences[Keys.NOTIFICATIONS] ?: false,
            reminderMinuteOfDay = (preferences[Keys.REMINDER_MINUTE] ?: PittoSettings.DEFAULT_REMINDER_MINUTE)
                .coerceIn(0, 24 * 60 - 1)
        )
    }

    suspend fun current(): PittoSettings = settings.first()

    suspend fun setClassId(classId: String) {
        context.settingsDataStore.edit { it[Keys.CLASS_ID] = classId }
    }

    suspend fun setAccent(accent: String) {
        context.settingsDataStore.edit { it[Keys.ACCENT] = accent }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun setReminderMinuteOfDay(minuteOfDay: Int) {
        context.settingsDataStore.edit { it[Keys.REMINDER_MINUTE] = minuteOfDay.coerceIn(0, 24 * 60 - 1) }
    }
}
