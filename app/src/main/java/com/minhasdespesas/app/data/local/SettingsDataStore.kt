package com.minhasdespesas.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "app_settings")

class SettingsDataStore(private val context: Context) {

    private val keyBiometricEnabled = booleanPreferencesKey("biometric_enabled")
    private val keyRemindersEnabled = booleanPreferencesKey("reminders_enabled")
    private val keyDarkThemeOverride = booleanPreferencesKey("dark_theme_override")

    val biometricEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keyBiometricEnabled] ?: false
    }

    val remindersEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keyRemindersEnabled] ?: true
    }

    val darkTheme: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keyDarkThemeOverride] ?: false
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[keyBiometricEnabled] = enabled }
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[keyRemindersEnabled] = enabled }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[keyDarkThemeOverride] = enabled }
    }
}
