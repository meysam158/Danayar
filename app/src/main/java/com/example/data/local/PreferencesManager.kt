package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.danayarDataStore: DataStore<Preferences> by preferencesDataStore(name = "danayar_prefs")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettingsState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val guestModeActive: Boolean = false,
    val soundEffectsEnabled: Boolean = true,
    val studyRemindersEnabled: Boolean = true,
    val parentPinCode: String = "1234",
    val parentNotificationsEnabled: Boolean = true,
    val diagnosticEntryStatus: String = "NOT_STARTED"
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val GUEST_MODE = booleanPreferencesKey("guest_mode_active")
        val SOUND_ENABLED = booleanPreferencesKey("sound_effects_enabled")
        val REMINDERS_ENABLED = booleanPreferencesKey("study_reminders_enabled")
        val PARENT_PIN = stringPreferencesKey("parent_pin_code")
        val PARENT_NOTIFICATIONS = booleanPreferencesKey("parent_notifications_enabled")
        val DIAGNOSTIC_STATUS = stringPreferencesKey("diagnostic_entry_status")
    }

    val settingsFlow: Flow<AppSettingsState> = context.danayarDataStore.data.map { prefs ->
        val mode = prefs[Keys.THEME_MODE]?.let { raw ->
            ThemeMode.entries.firstOrNull { it.name == raw }
        } ?: ThemeMode.SYSTEM
        AppSettingsState(
            themeMode = mode,
            guestModeActive = prefs[Keys.GUEST_MODE] ?: false,
            soundEffectsEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            studyRemindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: true,
            parentPinCode = prefs[Keys.PARENT_PIN] ?: "1234",
            parentNotificationsEnabled = prefs[Keys.PARENT_NOTIFICATIONS] ?: true,
            diagnosticEntryStatus = prefs[Keys.DIAGNOSTIC_STATUS] ?: "NOT_STARTED"
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.danayarDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setGuestModeActive(active: Boolean) {
        context.danayarDataStore.edit { it[Keys.GUEST_MODE] = active }
    }

    suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        context.danayarDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setStudyRemindersEnabled(enabled: Boolean) {
        context.danayarDataStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
    }

    suspend fun setParentPin(pin: String) {
        context.danayarDataStore.edit { it[Keys.PARENT_PIN] = pin }
    }

    suspend fun setParentNotificationsEnabled(enabled: Boolean) {
        context.danayarDataStore.edit { it[Keys.PARENT_NOTIFICATIONS] = enabled }
    }

    suspend fun setDiagnosticEntryStatus(status: String) {
        context.danayarDataStore.edit { it[Keys.DIAGNOSTIC_STATUS] = status }
    }
}
