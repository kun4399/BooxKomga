package com.gaoyukun.booxkomga.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore by preferencesDataStore(name = "boox_komga_preferences")

data class StoredAppConfig(
    val session: KomgaSession?,
    val language: AppLanguage
)

class SessionStore(private val context: Context) {
    val appConfigFlow: Flow<StoredAppConfig> = context.dataStore.data
        .catch {
            if (it is IOException) {
                emit(emptyPreferences())
            } else {
                throw it
            }
        }
        .map { preferences ->
            val baseUrl = preferences[KEY_PRIMARY_BASE_URL]
                ?: preferences[KEY_BASE_URL_LEGACY]
                ?: ""
            val backupBaseUrl = preferences[KEY_BACKUP_BASE_URL]
                ?.trim()
                ?.ifBlank { null }
            val username = preferences[KEY_USERNAME].orEmpty()
            val password = preferences[KEY_PASSWORD].orEmpty()
            val session = if (baseUrl.isBlank() || username.isBlank() || password.isBlank()) {
                null
            } else {
                KomgaSession(
                    primaryBaseUrl = baseUrl,
                    backupBaseUrl = backupBaseUrl,
                    username = username,
                    password = password
                )
            }
            StoredAppConfig(
                session = session,
                language = AppLanguage.fromTag(preferences[KEY_LANGUAGE])
            )
        }

    val sessionFlow: Flow<KomgaSession?> = appConfigFlow
        .map { it.session }
        .distinctUntilChanged()

    val languageFlow: Flow<AppLanguage> = appConfigFlow
        .map { it.language }
        .distinctUntilChanged()

    suspend fun saveSession(session: KomgaSession) {
        context.dataStore.edit { prefs ->
            prefs[KEY_PRIMARY_BASE_URL] = session.primaryBaseUrl
            prefs[KEY_BASE_URL_LEGACY] = session.primaryBaseUrl
            val backup = session.backupBaseUrl?.trim().orEmpty()
            if (backup.isBlank()) {
                prefs.remove(KEY_BACKUP_BASE_URL)
            } else {
                prefs[KEY_BACKUP_BASE_URL] = backup
            }
            prefs[KEY_USERNAME] = session.username
            prefs[KEY_PASSWORD] = session.password
        }
    }

    suspend fun saveLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LANGUAGE] = language.tag
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_PRIMARY_BASE_URL)
            prefs.remove(KEY_BASE_URL_LEGACY)
            prefs.remove(KEY_BACKUP_BASE_URL)
            prefs.remove(KEY_USERNAME)
            prefs.remove(KEY_PASSWORD)
        }
    }

    companion object {
        private val KEY_BASE_URL_LEGACY: Preferences.Key<String> = stringPreferencesKey("base_url")
        private val KEY_PRIMARY_BASE_URL: Preferences.Key<String> = stringPreferencesKey("primary_base_url")
        private val KEY_BACKUP_BASE_URL: Preferences.Key<String> = stringPreferencesKey("backup_base_url")
        private val KEY_USERNAME: Preferences.Key<String> = stringPreferencesKey("username")
        private val KEY_PASSWORD: Preferences.Key<String> = stringPreferencesKey("password")
        private val KEY_LANGUAGE: Preferences.Key<String> = stringPreferencesKey("language")
    }
}
