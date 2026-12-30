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

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "nexa_settings")

data class NexaSettings(
    val hasCompletedOnboarding: Boolean = false,
    val isDarkTheme: Boolean = true,
    val isCompactDensity: Boolean = false,
    val flagSecureEnabled: Boolean = true,
    val appLockEnabled: Boolean = false,
    val rolloverEnabled: Boolean = true,
    val rolloverColorHex: String = "#FF6B00",
    val rolloverIntensity: Float = 0.24f,
    val unscheduledColorHex: String = "#F59E0B",
    val unscheduledOpacity: Float = 0.14f,
    val uncheckedAlertEnabled: Boolean = true,
    val uncheckedAlertHour: Int = 0,
    val uncheckedAlertMinute: Int = 0,
    val lastProcessedLogicalDate: String = "",
    val lastDailyCheckInLogicalDate: String = "",
    val personalNotesGridMode: Boolean = false,
    val themePreset: String = "OBSIDIAN_EMERALD",
    val customAccentHex: String = "#34D399",
    val glassOpacity: Float = 0.56f,
    val auroraIntensity: Float = 1.0f,
    val specularRimEnabled: Boolean = true
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val IS_COMPACT_DENSITY = booleanPreferencesKey("is_compact_density")
        val FLAG_SECURE_ENABLED = booleanPreferencesKey("flag_secure_enabled")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val ROLLOVER_ENABLED = booleanPreferencesKey("rollover_enabled")
        val ROLLOVER_COLOR_HEX = stringPreferencesKey("rollover_color_hex")
        val ROLLOVER_INTENSITY = floatPreferencesKey("rollover_intensity")
        val UNSCHEDULED_COLOR_HEX = stringPreferencesKey("unscheduled_color_hex")
        val UNSCHEDULED_OPACITY = floatPreferencesKey("unscheduled_opacity")
        val UNCHECKED_ALERT_ENABLED = booleanPreferencesKey("unchecked_alert_enabled")
        val UNCHECKED_ALERT_HOUR = intPreferencesKey("unchecked_alert_hour")
        val UNCHECKED_ALERT_MINUTE = intPreferencesKey("unchecked_alert_minute")
        val LAST_PROCESSED_LOGICAL_DATE = stringPreferencesKey("last_processed_logical_date")
        val LAST_DAILY_CHECKIN_LOGICAL_DATE = stringPreferencesKey("last_daily_checkin_logical_date")
        val PERSONAL_NOTES_GRID_MODE = booleanPreferencesKey("personal_notes_grid_mode")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val CUSTOM_ACCENT_HEX = stringPreferencesKey("custom_accent_hex")
        val GLASS_OPACITY = floatPreferencesKey("glass_opacity")
        val AURORA_INTENSITY = floatPreferencesKey("aurora_intensity")
        val SPECULAR_RIM_ENABLED = booleanPreferencesKey("specular_rim_enabled")
    }

    val settingsFlow: Flow<NexaSettings> = context.dataStore.data.map { prefs ->
        NexaSettings(
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
            isDarkTheme = prefs[Keys.IS_DARK_THEME] ?: true,
            isCompactDensity = prefs[Keys.IS_COMPACT_DENSITY] ?: false,
            flagSecureEnabled = prefs[Keys.FLAG_SECURE_ENABLED] ?: true,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            rolloverEnabled = prefs[Keys.ROLLOVER_ENABLED] ?: true,
            rolloverColorHex = prefs[Keys.ROLLOVER_COLOR_HEX] ?: "#FF6B00",
            rolloverIntensity = prefs[Keys.ROLLOVER_INTENSITY] ?: 0.24f,
            unscheduledColorHex = prefs[Keys.UNSCHEDULED_COLOR_HEX] ?: "#F59E0B",
            unscheduledOpacity = prefs[Keys.UNSCHEDULED_OPACITY] ?: 0.14f,
            uncheckedAlertEnabled = prefs[Keys.UNCHECKED_ALERT_ENABLED] ?: true,
            uncheckedAlertHour = prefs[Keys.UNCHECKED_ALERT_HOUR] ?: 0,
            uncheckedAlertMinute = prefs[Keys.UNCHECKED_ALERT_MINUTE] ?: 0,
            lastProcessedLogicalDate = prefs[Keys.LAST_PROCESSED_LOGICAL_DATE] ?: "",
            lastDailyCheckInLogicalDate = prefs[Keys.LAST_DAILY_CHECKIN_LOGICAL_DATE] ?: "",
            personalNotesGridMode = prefs[Keys.PERSONAL_NOTES_GRID_MODE] ?: false,
            themePreset = prefs[Keys.THEME_PRESET] ?: "OBSIDIAN_EMERALD",
            customAccentHex = prefs[Keys.CUSTOM_ACCENT_HEX] ?: "#34D399",
            glassOpacity = prefs[Keys.GLASS_OPACITY] ?: 0.56f,
            auroraIntensity = prefs[Keys.AURORA_INTENSITY] ?: 1.0f,
            specularRimEnabled = prefs[Keys.SPECULAR_RIM_ENABLED] ?: true
        )
    }

    suspend fun getSnapshot(): NexaSettings = settingsFlow.first()

    suspend fun setOnboardingCompleted(completed: Boolean = true) {
        context.dataStore.edit { it[Keys.HAS_COMPLETED_ONBOARDING] = completed }
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.dataStore.edit { it[Keys.IS_DARK_THEME] = dark }
    }

    suspend fun setCompactDensity(compact: Boolean) {
        context.dataStore.edit { it[Keys.IS_COMPACT_DENSITY] = compact }
    }

    suspend fun setFlagSecureEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FLAG_SECURE_ENABLED] = enabled }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.APP_LOCK_ENABLED] = enabled }
    }

    suspend fun setRolloverEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ROLLOVER_ENABLED] = enabled }
    }

    suspend fun setRolloverColorHex(hex: String) {
        context.dataStore.edit { it[Keys.ROLLOVER_COLOR_HEX] = hex }
    }

    suspend fun setRolloverIntensity(intensity: Float) {
        context.dataStore.edit { it[Keys.ROLLOVER_INTENSITY] = intensity.coerceIn(0.05f, 0.6f) }
    }

    suspend fun setUnscheduledColorHex(hex: String) {
        context.dataStore.edit { it[Keys.UNSCHEDULED_COLOR_HEX] = hex }
    }

    suspend fun setUnscheduledOpacity(opacity: Float) {
        context.dataStore.edit { it[Keys.UNSCHEDULED_OPACITY] = opacity.coerceIn(0.05f, 0.5f) }
    }

    suspend fun setUncheckedAlertEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.UNCHECKED_ALERT_ENABLED] = enabled }
    }

    suspend fun setUncheckedAlertTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.UNCHECKED_ALERT_HOUR] = hour.coerceIn(0, 23)
            it[Keys.UNCHECKED_ALERT_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setLastProcessedLogicalDate(dateStr: String) {
        context.dataStore.edit { it[Keys.LAST_PROCESSED_LOGICAL_DATE] = dateStr }
    }

    suspend fun setLastDailyCheckInLogicalDate(dateStr: String) {
        context.dataStore.edit { it[Keys.LAST_DAILY_CHECKIN_LOGICAL_DATE] = dateStr }
    }

    suspend fun setPersonalNotesGridMode(grid: Boolean) {
        context.dataStore.edit { it[Keys.PERSONAL_NOTES_GRID_MODE] = grid }
    }

    suspend fun setThemePreset(presetName: String) {
        context.dataStore.edit { it[Keys.THEME_PRESET] = presetName }
    }

    suspend fun setCustomAccentHex(hex: String) {
        context.dataStore.edit { it[Keys.CUSTOM_ACCENT_HEX] = hex }
    }

    suspend fun setGlassOpacity(opacity: Float) {
        context.dataStore.edit { it[Keys.GLASS_OPACITY] = opacity.coerceIn(0.30f, 0.85f) }
    }

    suspend fun setAuroraIntensity(intensity: Float) {
        context.dataStore.edit { it[Keys.AURORA_INTENSITY] = intensity.coerceIn(0f, 1.5f) }
    }

    suspend fun setSpecularRimEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SPECULAR_RIM_ENABLED] = enabled }
    }
}
