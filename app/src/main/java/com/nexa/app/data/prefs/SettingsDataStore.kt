package com.nexa.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.nexaDataStore: DataStore<Preferences> by preferencesDataStore(name = "nexa_settings")

data class NexaSettings(
    val hasCompletedOnboarding: Boolean = false,
    val isDarkTheme: Boolean = true,
    val isCompactDensity: Boolean = false,
    val rolloverEnabled: Boolean = true,
    val rolloverColorHex: String = "#FF6B00",
    val rolloverTintIntensity: Float = 0.22f,
    val unscheduledOpacity: Float = 0.65f,
    val unscheduledAccentHex: String = "#7A92EB",
    val notificationEnabled: Boolean = true,
    val notificationHour: Int = 0,
    val notificationMinute: Int = 0,
    val lastProcessedLogicalDate: String = "",
    val personalNotesGridView: Boolean = false
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val IS_COMPACT_DENSITY = booleanPreferencesKey("is_compact_density")
        val ROLLOVER_ENABLED = booleanPreferencesKey("rollover_enabled")
        val ROLLOVER_COLOR_HEX = stringPreferencesKey("rollover_color_hex")
        val ROLLOVER_TINT_INTENSITY = floatPreferencesKey("rollover_tint_intensity")
        val UNSCHEDULED_OPACITY = floatPreferencesKey("unscheduled_opacity")
        val UNSCHEDULED_ACCENT_HEX = stringPreferencesKey("unscheduled_accent_hex")
        val NOTIFICATION_ENABLED = booleanPreferencesKey("notification_enabled")
        val NOTIFICATION_HOUR = intPreferencesKey("notification_hour")
        val NOTIFICATION_MINUTE = intPreferencesKey("notification_minute")
        val LAST_PROCESSED_LOGICAL_DATE = stringPreferencesKey("last_processed_logical_date")
        val PERSONAL_NOTES_GRID_VIEW = booleanPreferencesKey("personal_notes_grid_view")
    }

    val settingsFlow: Flow<NexaSettings> = context.nexaDataStore.data.map { p ->
        NexaSettings(
            hasCompletedOnboarding = p[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
            isDarkTheme = p[Keys.IS_DARK_THEME] ?: true,
            isCompactDensity = p[Keys.IS_COMPACT_DENSITY] ?: false,
            rolloverEnabled = p[Keys.ROLLOVER_ENABLED] ?: true,
            rolloverColorHex = p[Keys.ROLLOVER_COLOR_HEX] ?: "#FF6B00",
            rolloverTintIntensity = p[Keys.ROLLOVER_TINT_INTENSITY] ?: 0.22f,
            unscheduledOpacity = p[Keys.UNSCHEDULED_OPACITY] ?: 0.65f,
            unscheduledAccentHex = p[Keys.UNSCHEDULED_ACCENT_HEX] ?: "#7A92EB",
            notificationEnabled = p[Keys.NOTIFICATION_ENABLED] ?: true,
            notificationHour = p[Keys.NOTIFICATION_HOUR] ?: 0,
            notificationMinute = p[Keys.NOTIFICATION_MINUTE] ?: 0,
            lastProcessedLogicalDate = p[Keys.LAST_PROCESSED_LOGICAL_DATE] ?: "",
            personalNotesGridView = p[Keys.PERSONAL_NOTES_GRID_VIEW] ?: false
        )
    }

    suspend fun getCurrent(): NexaSettings = settingsFlow.first()

    suspend fun setOnboardingComplete(done: Boolean = true) {
        context.nexaDataStore.edit { it[Keys.HAS_COMPLETED_ONBOARDING] = done }
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.nexaDataStore.edit { it[Keys.IS_DARK_THEME] = dark }
    }

    suspend fun setCompactDensity(compact: Boolean) {
        context.nexaDataStore.edit { it[Keys.IS_COMPACT_DENSITY] = compact }
    }

    suspend fun setRolloverConfig(enabled: Boolean, colorHex: String, intensity: Float) {
        context.nexaDataStore.edit {
            it[Keys.ROLLOVER_ENABLED] = enabled
            it[Keys.ROLLOVER_COLOR_HEX] = colorHex
            it[Keys.ROLLOVER_TINT_INTENSITY] = intensity.coerceIn(0.08f, 0.55f)
        }
    }

    suspend fun setUnscheduledStyle(opacity: Float, accentHex: String) {
        context.nexaDataStore.edit {
            it[Keys.UNSCHEDULED_OPACITY] = opacity.coerceIn(0.25f, 1.0f)
            it[Keys.UNSCHEDULED_ACCENT_HEX] = accentHex
        }
    }

    suspend fun setNotificationConfig(enabled: Boolean, hour: Int, minute: Int) {
        context.nexaDataStore.edit {
            it[Keys.NOTIFICATION_ENABLED] = enabled
            it[Keys.NOTIFICATION_HOUR] = hour.coerceIn(0, 23)
            it[Keys.NOTIFICATION_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setLastProcessedLogicalDate(dateStr: String) {
        context.nexaDataStore.edit { it[Keys.LAST_PROCESSED_LOGICAL_DATE] = dateStr }
    }

    suspend fun setPersonalNotesGridView(isGrid: Boolean) {
        context.nexaDataStore.edit { it[Keys.PERSONAL_NOTES_GRID_VIEW] = isGrid }
    }
}
