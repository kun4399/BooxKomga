package com.gaoyukun.booxkomga.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore by preferencesDataStore(name = "boox_komga_preferences")

class SessionStore(private val context: Context) {
    val sessionFlow: Flow<KomgaSession?> = context.dataStore.data
        .catch {
            if (it is IOException) {
                emit(emptyPreferences())
            } else {
                throw it
            }
        }
        .map { preferences ->
            val baseUrl = preferences[KEY_BASE_URL].orEmpty()
            val username = preferences[KEY_USERNAME].orEmpty()
            val password = preferences[KEY_PASSWORD].orEmpty()
            if (baseUrl.isBlank() || username.isBlank() || password.isBlank()) {
                null
            } else {
                KomgaSession(
                    baseUrl = baseUrl,
                    username = username,
                    password = password
                )
            }
        }

    suspend fun saveSession(session: KomgaSession) {
        context.dataStore.edit { prefs ->
            prefs[KEY_BASE_URL] = session.baseUrl
            prefs[KEY_USERNAME] = session.username
            prefs[KEY_PASSWORD] = session.password
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_BASE_URL)
            prefs.remove(KEY_USERNAME)
            prefs.remove(KEY_PASSWORD)
        }
    }

    companion object {
        private val KEY_BASE_URL: Preferences.Key<String> = stringPreferencesKey("base_url")
        private val KEY_USERNAME: Preferences.Key<String> = stringPreferencesKey("username")
        private val KEY_PASSWORD: Preferences.Key<String> = stringPreferencesKey("password")
    }
}

