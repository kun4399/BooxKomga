package io.github.booxkomga.app

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.booxkomga.R
import io.github.booxkomga.core.data.AppConfigStore
import io.github.booxkomga.core.data.AppLanguage
import io.github.booxkomga.core.data.BookItem
import io.github.booxkomga.core.data.KomgaRepository
import io.github.booxkomga.core.data.KomgaSession
import io.github.booxkomga.core.data.LibraryBookItem
import io.github.booxkomga.core.data.SeriesItem
import io.github.booxkomga.core.data.SessionStore
import io.github.booxkomga.core.data.UiScaleLevel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AppViewModel(
    private val sessionStore: AppConfigStore,
    private val repository: KomgaRepository,
    private val localizedStringProvider: (Int, AppLanguage) -> String
) : ViewModel() {
    private val _uiState = MutableStateFlow(AppUiState())
    val uiState = _uiState.asStateFlow()

    private var observedSessionKey: String? = null
    private var showSettingsSavedBannerOnNextSession = false

    init {
        viewModelScope.launch {
            sessionStore.appConfigFlow.collectLatest { config ->
                val session = config.session
                if (session == null) {
                    observedSessionKey = null
                    _uiState.update {
                        it.copy(
                            isInitializing = false,
                            session = null,
                            currentScreen = AppScreen.LIBRARIES,
                            booksParentScreen = AppScreen.LIBRARIES,
                            isLoggingIn = false,
                            loginError = null,
                            isSavingSettings = false,
                            settingsError = null,
                            settingsSuccess = null,
                            language = config.language,
                            uiScaleLevel = config.uiScaleLevel,
                            seriesRowsPerPage = config.seriesRowsPerPage,
                            libraryContentMode = LibraryContentMode.KEEP_READING,
                            libraries = emptyList(),
                            selectedLibraryId = null,
                            isLoadingLibraries = false,
                            isLoadingLibraryContent = false,
                            librarySeries = emptyList(),
                            libraryBooks = emptyList(),
                            selectedSeries = null,
                            isLoadingBooks = false,
                            books = emptyList(),
                            readerSeriesBooks = emptyList(),
                            selectedBook = null,
                            readerParentScreen = AppScreen.BOOKS,
                            hasSearchedSeries = false,
                            isSearchingSeries = false,
                            searchedSeries = emptyList(),
                            searchError = null,
                            dataError = null
                        )
                    }
                    return@collectLatest
                }

                val sessionKey = buildSessionKey(session)
                if (sessionKey == observedSessionKey) {
                    _uiState.update {
                        it.copy(
                            language = config.language,
                            uiScaleLevel = config.uiScaleLevel,
                            seriesRowsPerPage = config.seriesRowsPerPage
                        )
                    }
                    return@collectLatest
                }

                observedSessionKey = sessionKey
                val rootScreen = _uiState.value.currentScreen.takeIf { it.isRootScreen() } ?: AppScreen.LIBRARIES
                _uiState.update {
                    it.copy(
                        isInitializing = false,
                        session = session,
                        currentScreen = rootScreen,
                        libraryContentMode = if (rootScreen == AppScreen.LIBRARIES) {
                            LibraryContentMode.KEEP_READING
                        } else {
                            it.libraryContentMode
                        },
                        baseUrlInput = session.primaryBaseUrl,
                        backupBaseUrlInput = session.backupBaseUrl.orEmpty(),
                        usernameInput = session.username,
                        passwordInput = session.password,
                        language = config.language,
                        uiScaleLevel = config.uiScaleLevel,
                        seriesRowsPerPage = config.seriesRowsPerPage,
                        isLoggingIn = false,
                        loginError = null,
                        isSavingSettings = false,
                        settingsError = null,
                        settingsSuccess = if (showSettingsSavedBannerOnNextSession) {
                            localizedString(R.string.settings_saved_reconnected, config.language)
                        } else {
                            null
                        },
                        dataError = null
                    )
                }
                showSettingsSavedBannerOnNextSession = false
                loadLibraries(session)
                if (rootScreen == AppScreen.SEARCH) {
                    val query = _uiState.value.searchQuery.trim()
                    if (query.isNotBlank()) {
                        searchSeriesInternal(session, query)
                    }
                }
            }
        }
    }

    fun selectRootScreen(screen: AppScreen) {
        if (!screen.isRootScreen()) return
        val state = _uiState.value
        val session = state.session
        val targetMode = if (screen == AppScreen.LIBRARIES) {
            LibraryContentMode.KEEP_READING
        } else {
            state.libraryContentMode
        }
        _uiState.update {
            it.copy(
                currentScreen = screen,
                libraryContentMode = targetMode,
                selectedSeries = null,
                selectedBook = null,
                isLoadingBooks = false,
                books = emptyList(),
                readerSeriesBooks = emptyList(),
                dataError = null
            )
        }
        if (screen == AppScreen.LIBRARIES && session != null) {
            viewModelScope.launch {
                val selectedLibraryId = _uiState.value.selectedLibraryId
                if (selectedLibraryId == null) {
                    loadLibraries(session)
                } else {
                    loadLibraryContent(session, selectedLibraryId, targetMode)
                }
            }
        }
    }

    fun updateBaseUrl(value: String) {
        _uiState.update {
            it.copy(
                baseUrlInput = value,
                loginError = null,
                settingsError = null,
                settingsSuccess = null
            )
        }
    }

    fun updateBackupBaseUrl(value: String) {
        _uiState.update {
            it.copy(
                backupBaseUrlInput = value,
                settingsError = null,
                settingsSuccess = null
            )
        }
    }

    fun updateUsername(value: String) {
        _uiState.update {
            it.copy(
                usernameInput = value,
                loginError = null,
                settingsError = null,
                settingsSuccess = null
            )
        }
    }

    fun updatePassword(value: String) {
        _uiState.update {
            it.copy(
                passwordInput = value,
                loginError = null,
                settingsError = null,
                settingsSuccess = null
            )
        }
    }

    fun updateLanguage(language: AppLanguage) {
        if (_uiState.value.language == language) return
        _uiState.update { it.copy(language = language) }
        viewModelScope.launch {
            sessionStore.saveLanguage(language)
        }
    }

    fun updateUiScaleLevel(uiScaleLevel: UiScaleLevel) {
        if (_uiState.value.uiScaleLevel == uiScaleLevel) return
        _uiState.update { it.copy(uiScaleLevel = uiScaleLevel) }
        viewModelScope.launch {
            sessionStore.saveUiScaleLevel(uiScaleLevel)
        }
    }

    fun updateSeriesRowsPerPage(rowsPerPage: Int) {
        val clamped = SessionStore.clampSeriesRowsPerPage(rowsPerPage)
        if (_uiState.value.seriesRowsPerPage == clamped) return
        _uiState.update { it.copy(seriesRowsPerPage = clamped) }
        viewModelScope.launch {
            sessionStore.saveSeriesRowsPerPage(clamped)
        }
    }

    fun updateSearchQuery(value: String) {
        _uiState.update {
            it.copy(
                searchQuery = value,
                searchError = null
            )
        }
    }

    fun searchSeries() {
        val state = _uiState.value
        val session = state.session ?: return
        val query = state.searchQuery.trim()
        if (query.isBlank()) {
            _uiState.update {
                it.copy(
                    hasSearchedSeries = false,
                    isSearchingSeries = false,
                    searchedSeries = emptyList(),
                    searchError = null
                )
            }
            return
        }

        viewModelScope.launch {
            searchSeriesInternal(session, query)
        }
    }

    fun login() {
        val state = _uiState.value
        if (state.isLoggingIn) return

        val primaryBaseUrl = state.baseUrlInput.trim()
        val backupBaseUrl = state.backupBaseUrlInput.trim().ifBlank { null }
        val username = state.usernameInput.trim()
        val password = state.passwordInput

        if (primaryBaseUrl.isBlank() || username.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(loginError = localizedString(R.string.error_missing_login_fields)) }
            return
        }

        val session = repository.buildSession(
            primaryBaseUrl = primaryBaseUrl,
            backupBaseUrl = backupBaseUrl,
            username = username,
            password = password
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isLoggingIn = true, loginError = null) }
            val result = repository.validateSession(session)
            if (result.isSuccess) {
                sessionStore.saveSession(session)
                return@launch
            }

            _uiState.update {
                it.copy(
                    isLoggingIn = false,
                    loginError = result.exceptionOrNull().toUiMessage()
                )
            }
        }
    }

    fun saveSettingsAndReconnect() {
        val state = _uiState.value
        val session = state.session ?: return
        if (state.isSavingSettings) return

        val primaryBaseUrl = state.baseUrlInput.trim()
        val backupBaseUrl = state.backupBaseUrlInput.trim().ifBlank { null }
        val username = state.usernameInput.trim()
        val password = state.passwordInput

        if (primaryBaseUrl.isBlank() || username.isBlank() || password.isBlank()) {
            _uiState.update {
                it.copy(settingsError = localizedString(R.string.error_missing_login_fields))
            }
            return
        }

        val newSession = repository.buildSession(
            primaryBaseUrl = primaryBaseUrl,
            backupBaseUrl = backupBaseUrl,
            username = username,
            password = password
        )

        if (buildSessionKey(newSession) == buildSessionKey(session)) {
            _uiState.update {
                it.copy(
                    settingsError = null,
                    settingsSuccess = localizedString(R.string.settings_already_up_to_date)
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSavingSettings = true,
                    settingsError = null,
                    settingsSuccess = null
                )
            }
            val result = repository.validateSession(newSession)
            if (result.isSuccess) {
                showSettingsSavedBannerOnNextSession = true
                sessionStore.saveSession(newSession)
                return@launch
            }

            _uiState.update {
                it.copy(
                    isSavingSettings = false,
                    settingsError = result.exceptionOrNull().toUiMessage(),
                    settingsSuccess = null
                )
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            sessionStore.clearSession()
        }
    }

    fun refresh() {
        val state = _uiState.value
        val session = state.session ?: return
        viewModelScope.launch {
            when (state.currentScreen) {
                AppScreen.LIBRARIES -> loadLibraries(session)
                AppScreen.SEARCH -> {
                    val query = state.searchQuery.trim()
                    if (query.isNotBlank()) {
                        searchSeriesInternal(session, query)
                    }
                }

                AppScreen.SETTINGS -> Unit
                AppScreen.BOOKS -> {
                    val series = state.selectedSeries ?: return@launch
                    loadBooks(session, series)
                }

                AppScreen.READER -> {
                    val seriesId = state.selectedSeries?.id ?: return@launch
                    loadReaderSeriesBooks(
                        session = session,
                        seriesId = seriesId,
                        selectedBookId = state.selectedBook?.id
                    )
                }
            }
        }
    }

    fun selectLibrary(libraryId: String) {
        val state = _uiState.value
        val session = state.session ?: return
        if (state.selectedLibraryId == libraryId) return
        _uiState.update {
            it.copy(
                selectedLibraryId = libraryId,
                currentScreen = AppScreen.LIBRARIES,
                librarySeries = emptyList(),
                libraryBooks = emptyList(),
                selectedSeries = null,
                selectedBook = null,
                books = emptyList(),
                readerSeriesBooks = emptyList(),
                dataError = null
            )
        }
        viewModelScope.launch {
            loadLibraryContent(session, libraryId, state.libraryContentMode)
        }
    }

    fun selectLibraryContentMode(mode: LibraryContentMode) {
        val state = _uiState.value
        if (state.libraryContentMode == mode) return

        _uiState.update {
            it.copy(
                libraryContentMode = mode,
                librarySeries = emptyList(),
                libraryBooks = emptyList(),
                selectedSeries = null,
                selectedBook = null,
                books = emptyList(),
                readerSeriesBooks = emptyList(),
                dataError = null
            )
        }

        val session = state.session ?: return
        val libraryId = state.selectedLibraryId ?: return
        viewModelScope.launch {
            loadLibraryContent(session, libraryId, mode)
        }
    }

    fun openSeriesFromLibraries(seriesItem: SeriesItem) {
        openSeries(seriesItem, AppScreen.LIBRARIES)
    }

    fun openSeriesFromSearch(seriesItem: SeriesItem) {
        openSeries(seriesItem, AppScreen.SEARCH)
    }

    fun openBook(bookItem: BookItem) {
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.READER,
                selectedBook = bookItem,
                readerSeriesBooks = it.books,
                readerParentScreen = AppScreen.BOOKS
            )
        }
    }

    fun openBookFromLibraries(bookItem: LibraryBookItem) {
        val state = _uiState.value
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.READER,
                selectedSeries = if (bookItem.seriesId.isBlank()) {
                    null
                } else {
                    SeriesItem(
                        id = bookItem.seriesId,
                        title = bookItem.seriesTitle,
                        booksCount = 0
                    )
                },
                selectedBook = BookItem(
                    id = bookItem.id,
                    title = bookItem.title,
                    number = bookItem.number
                ),
                readerSeriesBooks = emptyList(),
                readerParentScreen = AppScreen.LIBRARIES
            )
        }

        val session = state.session
        if (session != null && bookItem.seriesId.isNotBlank()) {
            viewModelScope.launch {
                loadReaderSeriesBooks(
                    session = session,
                    seriesId = bookItem.seriesId,
                    selectedBookId = bookItem.id
                )
            }
        }
    }

    fun openPreviousBookFromReader() {
        openAdjacentBookFromReader(step = -1)
    }

    fun openNextBookFromReader() {
        openAdjacentBookFromReader(step = 1)
    }

    fun navigateBack() {
        val state = _uiState.value
        val session = state.session
        when (state.currentScreen) {
            AppScreen.LIBRARIES,
            AppScreen.SEARCH,
            AppScreen.SETTINGS -> Unit

            AppScreen.BOOKS -> {
                val targetScreen = state.booksParentScreen
                _uiState.update {
                    it.copy(
                        currentScreen = targetScreen,
                        libraryContentMode = if (targetScreen == AppScreen.LIBRARIES) {
                            LibraryContentMode.KEEP_READING
                        } else {
                            it.libraryContentMode
                        },
                        selectedSeries = null,
                        isLoadingBooks = false,
                        books = emptyList(),
                        readerSeriesBooks = emptyList(),
                        selectedBook = null,
                        dataError = null
                    )
                }
                if (targetScreen == AppScreen.LIBRARIES && session != null) {
                    val selectedLibraryId = state.selectedLibraryId
                    if (selectedLibraryId != null) {
                        viewModelScope.launch {
                            loadLibraryContent(
                                session = session,
                                libraryId = selectedLibraryId,
                                mode = LibraryContentMode.KEEP_READING
                            )
                        }
                    }
                }
            }

            AppScreen.READER -> {
                val targetScreen = state.readerParentScreen
                _uiState.update {
                    if (targetScreen == AppScreen.BOOKS) {
                        it.copy(
                            currentScreen = AppScreen.BOOKS,
                            selectedBook = null,
                            readerSeriesBooks = emptyList()
                        )
                    } else {
                        it.copy(
                            currentScreen = AppScreen.LIBRARIES,
                            libraryContentMode = LibraryContentMode.KEEP_READING,
                            selectedSeries = null,
                            selectedBook = null,
                            isLoadingBooks = false,
                            books = emptyList(),
                            readerSeriesBooks = emptyList()
                        )
                    }
                }
                if (targetScreen == AppScreen.LIBRARIES && session != null) {
                    val selectedLibraryId = state.selectedLibraryId
                    if (selectedLibraryId != null) {
                        viewModelScope.launch {
                            loadLibraryContent(
                                session = session,
                                libraryId = selectedLibraryId,
                                mode = LibraryContentMode.KEEP_READING
                            )
                        }
                    }
                }
            }
        }
    }

    private fun openSeries(seriesItem: SeriesItem, parentScreen: AppScreen) {
        val session = _uiState.value.session ?: return
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.BOOKS,
                booksParentScreen = if (parentScreen == AppScreen.SEARCH) {
                    AppScreen.SEARCH
                } else {
                    AppScreen.LIBRARIES
                },
                selectedSeries = seriesItem,
                selectedBook = null,
                books = emptyList(),
                readerSeriesBooks = emptyList(),
                readerParentScreen = AppScreen.BOOKS,
                dataError = null
            )
        }
        viewModelScope.launch {
            loadBooks(session, seriesItem)
        }
    }

    private suspend fun searchSeriesInternal(session: KomgaSession, query: String) {
        _uiState.update {
            it.copy(
                isSearchingSeries = true,
                hasSearchedSeries = true,
                searchedSeries = emptyList(),
                searchError = null
            )
        }

        val result = repository.searchSeries(session, query)
        result.onFailure { error ->
            _uiState.update {
                it.copy(
                    isSearchingSeries = false,
                    searchedSeries = emptyList(),
                    searchError = error.toUiMessage()
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isSearchingSeries = false,
                searchedSeries = result.getOrDefault(emptyList())
            )
        }
    }

    private suspend fun loadLibraries(session: KomgaSession) {
        val previousSelectedLibraryId = _uiState.value.selectedLibraryId
        val targetMode = _uiState.value.libraryContentMode
        _uiState.update {
            it.copy(
                isLoadingLibraries = true,
                isLoadingLibraryContent = false,
                isLoadingBooks = false,
                libraries = emptyList(),
                librarySeries = emptyList(),
                libraryBooks = emptyList(),
                books = emptyList(),
                selectedLibraryId = null,
                selectedSeries = null,
                selectedBook = null,
                readerSeriesBooks = emptyList(),
                dataError = null
            )
        }

        val result = repository.fetchLibraries(session)
        result.onFailure { error ->
            _uiState.update {
                it.copy(
                    isLoadingLibraries = false,
                    dataError = error.toUiMessage()
                )
            }
            return
        }

        val libraries = result.getOrDefault(emptyList())
        val selectedLibraryId = libraries
            .firstOrNull { it.id == previousSelectedLibraryId }
            ?.id
            ?: libraries.firstOrNull()?.id
        _uiState.update {
            it.copy(
                isLoadingLibraries = false,
                libraries = libraries,
                selectedLibraryId = selectedLibraryId
            )
        }

        if (selectedLibraryId != null) {
            loadLibraryContent(session, selectedLibraryId, targetMode)
        } else {
            _uiState.update {
                it.copy(
                    isLoadingLibraryContent = false,
                    isLoadingBooks = false,
                    librarySeries = emptyList(),
                    libraryBooks = emptyList(),
                    books = emptyList()
                )
            }
        }
    }

    private suspend fun loadLibraryContent(
        session: KomgaSession,
        libraryId: String,
        mode: LibraryContentMode
    ) {
        _uiState.update {
            it.copy(
                libraryContentMode = mode,
                isLoadingLibraryContent = true,
                librarySeries = emptyList(),
                libraryBooks = emptyList(),
                selectedSeries = null,
                isLoadingBooks = false,
                books = emptyList(),
                selectedBook = null,
                readerSeriesBooks = emptyList(),
                dataError = null
            )
        }

        when (mode) {
            LibraryContentMode.ALL_SERIES -> {
                val result = repository.fetchAllSeries(session, libraryId)
                result.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingLibraryContent = false,
                            dataError = error.toUiMessage()
                        )
                    }
                    return
                }
                _uiState.update {
                    it.copy(
                        isLoadingLibraryContent = false,
                        librarySeries = result.getOrDefault(emptyList())
                    )
                }
            }

            LibraryContentMode.RECENTLY_ADDED_SERIES -> {
                val result = repository.fetchRecentlyAddedSeries(session, libraryId)
                result.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingLibraryContent = false,
                            dataError = error.toUiMessage()
                        )
                    }
                    return
                }
                _uiState.update {
                    it.copy(
                        isLoadingLibraryContent = false,
                        librarySeries = result.getOrDefault(emptyList())
                    )
                }
            }

            LibraryContentMode.KEEP_READING -> {
                val result = repository.fetchKeepReadingBooks(session, libraryId)
                result.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingLibraryContent = false,
                            dataError = error.toUiMessage()
                        )
                    }
                    return
                }
                _uiState.update {
                    it.copy(
                        isLoadingLibraryContent = false,
                        libraryBooks = result.getOrDefault(emptyList())
                    )
                }
            }

            LibraryContentMode.RECENTLY_ADDED_BOOKS -> {
                val result = repository.fetchRecentlyAddedBooks(session, libraryId)
                result.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingLibraryContent = false,
                            dataError = error.toUiMessage()
                        )
                    }
                    return
                }
                _uiState.update {
                    it.copy(
                        isLoadingLibraryContent = false,
                        libraryBooks = result.getOrDefault(emptyList())
                    )
                }
            }
        }
    }

    private suspend fun loadBooks(session: KomgaSession, seriesItem: SeriesItem) {
        _uiState.update {
            it.copy(
                isLoadingBooks = true,
                selectedSeries = seriesItem,
                books = emptyList(),
                readerSeriesBooks = emptyList(),
                selectedBook = null,
                dataError = null
            )
        }

        val result = repository.fetchBooks(session, seriesItem.id)
        result.onFailure { error ->
            _uiState.update {
                it.copy(
                    isLoadingBooks = false,
                    dataError = error.toUiMessage()
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isLoadingBooks = false,
                books = result.getOrDefault(emptyList())
            )
        }
    }

    private suspend fun loadReaderSeriesBooks(
        session: KomgaSession,
        seriesId: String,
        selectedBookId: String?
    ) {
        val result = repository.fetchBooks(session, seriesId)
        if (result.isFailure) return

        val books = result.getOrDefault(emptyList())
        _uiState.update { state ->
            val currentSelectedId = selectedBookId ?: state.selectedBook?.id
            val matchedBook = books.firstOrNull { it.id == currentSelectedId }
            val replaceSelected = state.selectedBook?.id == currentSelectedId
            state.copy(
                readerSeriesBooks = books,
                selectedBook = if (replaceSelected) {
                    matchedBook ?: state.selectedBook
                } else {
                    state.selectedBook
                }
            )
        }
    }

    private fun openAdjacentBookFromReader(step: Int) {
        val state = _uiState.value
        val currentIndex = indexOfSelectedBook(
            books = state.readerSeriesBooks,
            selectedBookId = state.selectedBook?.id
        )
        val targetBook = adjacentBookOrNull(
            books = state.readerSeriesBooks,
            currentIndex = currentIndex,
            step = step
        ) ?: return

        _uiState.update {
            it.copy(
                currentScreen = AppScreen.READER,
                selectedBook = targetBook
            )
        }
    }

    private fun buildSessionKey(session: KomgaSession): String {
        return listOf(
            session.primaryBaseUrl,
            session.backupBaseUrl.orEmpty(),
            session.username,
            session.password
        ).joinToString("|")
    }

    private fun Throwable?.toUiMessage(): String {
        val message = this?.message?.trim()
        if (message.isNullOrBlank()) {
            return localizedString(R.string.error_request_failed)
        }
        return message
    }

    private fun localizedString(
        @StringRes resId: Int,
        language: AppLanguage = _uiState.value.language
    ): String {
        return localizedStringProvider(resId, language)
    }
}

internal fun indexOfSelectedBook(
    books: List<BookItem>,
    selectedBookId: String?
): Int {
    if (selectedBookId == null) return -1
    return books.indexOfFirst { it.id == selectedBookId }
}

internal fun adjacentBookOrNull(
    books: List<BookItem>,
    currentIndex: Int,
    step: Int
): BookItem? {
    if (currentIndex !in books.indices) return null
    val targetIndex = currentIndex + step
    if (targetIndex !in books.indices) return null
    return books[targetIndex]
}
