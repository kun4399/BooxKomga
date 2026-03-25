package io.github.booxkomga.app

import io.github.booxkomga.core.data.AppLanguage
import io.github.booxkomga.core.data.BookItem
import io.github.booxkomga.core.data.KomgaSession
import io.github.booxkomga.core.data.LibraryBookItem
import io.github.booxkomga.core.data.LibraryItem
import io.github.booxkomga.core.data.SeriesItem
import io.github.booxkomga.core.data.SessionStore
import io.github.booxkomga.core.data.UiScaleLevel
import java.util.Locale

enum class AppScreen {
    LIBRARIES,
    SEARCH,
    SETTINGS,
    BOOKS,
    READER
}

enum class LibraryContentMode {
    ALL_SERIES,
    KEEP_READING,
    RECENTLY_ADDED_SERIES,
    RECENTLY_ADDED_BOOKS
}

data class AppUiState(
    val isInitializing: Boolean = true,
    val session: KomgaSession? = null,
    val currentScreen: AppScreen = AppScreen.LIBRARIES,
    val booksParentScreen: AppScreen = AppScreen.LIBRARIES,
    val baseUrlInput: String = "",
    val backupBaseUrlInput: String = "",
    val usernameInput: String = "",
    val passwordInput: String = "",
    val language: AppLanguage = AppLanguage.defaultFromLocale(Locale.getDefault()),
    val uiScaleLevel: UiScaleLevel = UiScaleLevel.DEFAULT,
    val seriesRowsPerPage: Int = SessionStore.DEFAULT_SERIES_ROWS_PER_PAGE,
    val isLoggingIn: Boolean = false,
    val loginError: String? = null,
    val isSavingSettings: Boolean = false,
    val settingsError: String? = null,
    val settingsSuccess: String? = null,
    val libraries: List<LibraryItem> = emptyList(),
    val selectedLibraryId: String? = null,
    val isLoadingLibraries: Boolean = false,
    val libraryContentMode: LibraryContentMode = LibraryContentMode.KEEP_READING,
    val isLoadingLibraryContent: Boolean = false,
    val librarySeries: List<SeriesItem> = emptyList(),
    val libraryBooks: List<LibraryBookItem> = emptyList(),
    val searchQuery: String = "",
    val isSearchingSeries: Boolean = false,
    val hasSearchedSeries: Boolean = false,
    val searchedSeries: List<SeriesItem> = emptyList(),
    val searchError: String? = null,
    val selectedSeries: SeriesItem? = null,
    val isLoadingBooks: Boolean = false,
    val books: List<BookItem> = emptyList(),
    val readerSeriesBooks: List<BookItem> = emptyList(),
    val selectedBook: BookItem? = null,
    val readerParentScreen: AppScreen = AppScreen.BOOKS,
    val dataError: String? = null
)

internal fun AppScreen.isRootScreen(): Boolean {
    return this == AppScreen.LIBRARIES || this == AppScreen.SEARCH || this == AppScreen.SETTINGS
}
