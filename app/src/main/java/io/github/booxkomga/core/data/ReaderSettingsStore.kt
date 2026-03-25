package io.github.booxkomga.core.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.booxkomga.feature.reader.ReaderDisplayLayout
import io.github.booxkomga.feature.reader.ReaderReadingDirection
import io.github.booxkomga.feature.reader.ReaderScaleMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.readerSettingsDataStore by preferencesDataStore(name = "boox_reader_settings")

data class ReaderSettings(
    val readingDirection: ReaderReadingDirection = ReaderReadingDirection.RIGHT_TO_LEFT,
    val layout: ReaderDisplayLayout = ReaderDisplayLayout.DOUBLE_PAGES,
    val scaleMode: ReaderScaleMode = ReaderScaleMode.FIT_INSIDE,
    val autoDoublePageOnLandscape: Boolean = false,
    val seamlessDoublePage: Boolean = false,
    val longPressRotateSpread: Boolean = false
)

interface ReaderSettingsDataSource {
    suspend fun getSettings(): ReaderSettings
    suspend fun saveReadingDirection(direction: ReaderReadingDirection)
    suspend fun saveLayout(layout: ReaderDisplayLayout)
    suspend fun saveScaleMode(mode: ReaderScaleMode)
    suspend fun saveAutoDoublePageOnLandscape(enabled: Boolean)
    suspend fun saveSeamlessDoublePage(enabled: Boolean)
    suspend fun saveLongPressRotateSpread(enabled: Boolean)
}

class ReaderSettingsStore(private val context: Context) : ReaderSettingsDataSource {
    val settingsFlow: Flow<ReaderSettings> = context.readerSettingsDataStore.data
        .catch {
            if (it is IOException) {
                emit(emptyPreferences())
            } else {
                throw it
            }
        }
        .map { prefs ->
            ReaderSettings(
                readingDirection = prefs[KEY_READING_DIRECTION]
                    ?.let { runCatching { ReaderReadingDirection.valueOf(it) }.getOrNull() }
                    ?: ReaderReadingDirection.RIGHT_TO_LEFT,
                layout = prefs[KEY_DISPLAY_LAYOUT]
                    ?.let { runCatching { ReaderDisplayLayout.valueOf(it) }.getOrNull() }
                    ?: ReaderDisplayLayout.DOUBLE_PAGES,
                scaleMode = parseScaleMode(prefs[KEY_SCALE_MODE]),
                autoDoublePageOnLandscape = prefs[KEY_AUTO_DOUBLE_PAGE_ON_LANDSCAPE] ?: false,
                seamlessDoublePage = prefs[KEY_SEAMLESS_DOUBLE_PAGE] ?: false,
                longPressRotateSpread = prefs[KEY_LONG_PRESS_ROTATE_SPREAD] ?: false
            )
        }

    override suspend fun getSettings(): ReaderSettings = settingsFlow.first()

    override suspend fun saveReadingDirection(direction: ReaderReadingDirection) {
        context.readerSettingsDataStore.edit { prefs ->
            prefs[KEY_READING_DIRECTION] = direction.name
        }
    }

    override suspend fun saveLayout(layout: ReaderDisplayLayout) {
        context.readerSettingsDataStore.edit { prefs ->
            prefs[KEY_DISPLAY_LAYOUT] = layout.name
        }
    }

    override suspend fun saveScaleMode(mode: ReaderScaleMode) {
        context.readerSettingsDataStore.edit { prefs ->
            prefs[KEY_SCALE_MODE] = mode.name
        }
    }

    override suspend fun saveAutoDoublePageOnLandscape(enabled: Boolean) {
        context.readerSettingsDataStore.edit { prefs ->
            prefs[KEY_AUTO_DOUBLE_PAGE_ON_LANDSCAPE] = enabled
        }
    }

    override suspend fun saveSeamlessDoublePage(enabled: Boolean) {
        context.readerSettingsDataStore.edit { prefs ->
            prefs[KEY_SEAMLESS_DOUBLE_PAGE] = enabled
        }
    }

    override suspend fun saveLongPressRotateSpread(enabled: Boolean) {
        context.readerSettingsDataStore.edit { prefs ->
            prefs[KEY_LONG_PRESS_ROTATE_SPREAD] = enabled
        }
    }

    companion object {
        internal fun parseScaleMode(raw: String?): ReaderScaleMode {
            return raw
                ?.let { runCatching { ReaderScaleMode.valueOf(it) }.getOrNull() }
                ?: ReaderScaleMode.FIT_INSIDE
        }

        private val KEY_READING_DIRECTION: Preferences.Key<String> =
            stringPreferencesKey("reader_reading_direction")
        private val KEY_DISPLAY_LAYOUT: Preferences.Key<String> =
            stringPreferencesKey("reader_display_layout")
        private val KEY_SCALE_MODE: Preferences.Key<String> =
            stringPreferencesKey("reader_scale_mode")
        private val KEY_AUTO_DOUBLE_PAGE_ON_LANDSCAPE: Preferences.Key<Boolean> =
            booleanPreferencesKey("reader_auto_double_page_on_landscape")
        private val KEY_SEAMLESS_DOUBLE_PAGE: Preferences.Key<Boolean> =
            booleanPreferencesKey("reader_seamless_double_page")
        private val KEY_LONG_PRESS_ROTATE_SPREAD: Preferences.Key<Boolean> =
            booleanPreferencesKey("reader_long_press_rotate_spread")
    }
}
