package io.github.booxkomga.core.data

import kotlinx.coroutines.flow.Flow

interface AppConfigStore {
    val appConfigFlow: Flow<StoredAppConfig>

    suspend fun saveSession(session: KomgaSession)

    suspend fun saveLanguage(language: AppLanguage)

    suspend fun saveUiScaleLevel(uiScaleLevel: UiScaleLevel)

    suspend fun saveSeriesRowsPerPage(rowsPerPage: Int)

    suspend fun clearSession()
}
