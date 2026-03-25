package io.github.booxkomga.core.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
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
    val language: AppLanguage,
    val uiScaleLevel: UiScaleLevel,
    val seriesRowsPerPage: Int
)

class SessionStore(private val context: Context) : AppConfigStore {
    private val credentialsCipher = SecureCredentialsCipher()

    override val appConfigFlow: Flow<StoredAppConfig> = context.dataStore.data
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
            val encryptedPassword = preferences[KEY_PASSWORD_ENCRYPTED]
            val legacyPassword = preferences[KEY_PASSWORD_LEGACY]
            val passwordResolution = resolveStoredPassword(
                encryptedPassword = encryptedPassword,
                legacyPassword = legacyPassword,
                decrypt = credentialsCipher::decrypt
            )
            if (passwordResolution.migrateLegacyPassword) {
                migrateLegacyPassword(legacyPassword.orEmpty())
            }
            val password = passwordResolution.password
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
                language = AppLanguage.fromTag(preferences[KEY_LANGUAGE]),
                uiScaleLevel = parseUiScaleLevel(preferences[KEY_UI_SCALE_LEVEL]),
                seriesRowsPerPage = clampSeriesRowsPerPage(
                    preferences[KEY_SERIES_ROWS_PER_PAGE] ?: DEFAULT_SERIES_ROWS_PER_PAGE
                )
            )
        }

    val sessionFlow: Flow<KomgaSession?> = appConfigFlow
        .map { it.session }
        .distinctUntilChanged()

    val languageFlow: Flow<AppLanguage> = appConfigFlow
        .map { it.language }
        .distinctUntilChanged()

    override suspend fun saveSession(session: KomgaSession) {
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
            val encryptedPassword = credentialsCipher.encrypt(session.password)
            if (encryptedPassword.isNullOrBlank()) {
                // Fallback for rare keystore failures: keep compatibility instead of losing credentials.
                prefs[KEY_PASSWORD_LEGACY] = session.password
                prefs.remove(KEY_PASSWORD_ENCRYPTED)
            } else {
                prefs[KEY_PASSWORD_ENCRYPTED] = encryptedPassword
                prefs.remove(KEY_PASSWORD_LEGACY)
            }
        }
    }

    override suspend fun saveLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LANGUAGE] = language.tag
        }
    }

    override suspend fun saveUiScaleLevel(uiScaleLevel: UiScaleLevel) {
        context.dataStore.edit { prefs ->
            prefs[KEY_UI_SCALE_LEVEL] = uiScaleLevel.name
        }
    }

    override suspend fun saveSeriesRowsPerPage(rowsPerPage: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SERIES_ROWS_PER_PAGE] = clampSeriesRowsPerPage(rowsPerPage)
        }
    }

    override suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_PRIMARY_BASE_URL)
            prefs.remove(KEY_BASE_URL_LEGACY)
            prefs.remove(KEY_BACKUP_BASE_URL)
            prefs.remove(KEY_USERNAME)
            prefs.remove(KEY_PASSWORD_ENCRYPTED)
            prefs.remove(KEY_PASSWORD_LEGACY)
        }
    }

    private suspend fun migrateLegacyPassword(legacyPassword: String) {
        val encryptedPassword = credentialsCipher.encrypt(legacyPassword).orEmpty()
        if (encryptedPassword.isBlank()) return

        context.dataStore.edit { prefs ->
            if (prefs[KEY_PASSWORD_ENCRYPTED].isNullOrBlank()) {
                prefs[KEY_PASSWORD_ENCRYPTED] = encryptedPassword
            }
            prefs.remove(KEY_PASSWORD_LEGACY)
        }
    }

    companion object {
        const val MIN_SERIES_ROWS_PER_PAGE = 4
        const val MAX_SERIES_ROWS_PER_PAGE = 20
        const val DEFAULT_SERIES_ROWS_PER_PAGE = 10

        internal fun parseUiScaleLevel(raw: String?): UiScaleLevel {
            return UiScaleLevel.fromTag(raw)
        }

        fun clampSeriesRowsPerPage(value: Int): Int {
            return value.coerceIn(MIN_SERIES_ROWS_PER_PAGE, MAX_SERIES_ROWS_PER_PAGE)
        }

        private val KEY_BASE_URL_LEGACY: Preferences.Key<String> = stringPreferencesKey("base_url")
        private val KEY_PRIMARY_BASE_URL: Preferences.Key<String> = stringPreferencesKey("primary_base_url")
        private val KEY_BACKUP_BASE_URL: Preferences.Key<String> = stringPreferencesKey("backup_base_url")
        private val KEY_USERNAME: Preferences.Key<String> = stringPreferencesKey("username")
        private val KEY_PASSWORD_LEGACY: Preferences.Key<String> = stringPreferencesKey("password")
        private val KEY_PASSWORD_ENCRYPTED: Preferences.Key<String> =
            stringPreferencesKey("password_encrypted_v1")
        private val KEY_LANGUAGE: Preferences.Key<String> = stringPreferencesKey("language")
        private val KEY_UI_SCALE_LEVEL: Preferences.Key<String> = stringPreferencesKey("ui_scale_level")
        private val KEY_SERIES_ROWS_PER_PAGE: Preferences.Key<Int> =
            intPreferencesKey("series_rows_per_page")
    }
}

internal data class StoredPasswordResolution(
    val password: String,
    val migrateLegacyPassword: Boolean
)

internal fun resolveStoredPassword(
    encryptedPassword: String?,
    legacyPassword: String?,
    decrypt: (String) -> String?
): StoredPasswordResolution {
    if (!encryptedPassword.isNullOrBlank()) {
        val decrypted = decrypt(encryptedPassword).orEmpty()
        if (decrypted.isNotBlank()) {
            return StoredPasswordResolution(
                password = decrypted,
                migrateLegacyPassword = false
            )
        }
    }
    if (!legacyPassword.isNullOrBlank()) {
        return StoredPasswordResolution(
            password = legacyPassword,
            migrateLegacyPassword = true
        )
    }
    return StoredPasswordResolution(
        password = "",
        migrateLegacyPassword = false
    )
}
