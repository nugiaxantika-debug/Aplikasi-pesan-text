package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lasakDataStore: DataStore<Preferences> by preferencesDataStore(name = "lasak_prefs")

class AppPreferences(private val context: Context) {
    private val darkThemeKey = booleanPreferencesKey("dark_theme")
    private val notifMessagesKey = booleanPreferencesKey("notif_messages")
    private val notifLiveKey = booleanPreferencesKey("notif_live")
    private val notifPremiumKey = booleanPreferencesKey("notif_premium")

    val darkTheme: Flow<Boolean> = context.lasakDataStore.data.map { prefs ->
        prefs[darkThemeKey] ?: true
    }

    val notifMessages: Flow<Boolean> = context.lasakDataStore.data.map { prefs ->
        prefs[notifMessagesKey] ?: true
    }

    val notifLive: Flow<Boolean> = context.lasakDataStore.data.map { prefs ->
        prefs[notifLiveKey] ?: true
    }

    val notifPremium: Flow<Boolean> = context.lasakDataStore.data.map { prefs ->
        prefs[notifPremiumKey] ?: true
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.lasakDataStore.edit { it[darkThemeKey] = enabled }
    }

    suspend fun setNotifMessages(enabled: Boolean) {
        context.lasakDataStore.edit { it[notifMessagesKey] = enabled }
    }

    suspend fun setNotifLive(enabled: Boolean) {
        context.lasakDataStore.edit { it[notifLiveKey] = enabled }
    }

    suspend fun setNotifPremium(enabled: Boolean) {
        context.lasakDataStore.edit { it[notifPremiumKey] = enabled }
    }
}
