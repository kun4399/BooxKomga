package com.gaoyukun.booxkomga.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gaoyukun.booxkomga.data.BookItem
import com.gaoyukun.booxkomga.data.KomgaRepository
import com.gaoyukun.booxkomga.data.KomgaSession
import com.gaoyukun.booxkomga.data.LibraryItem
import com.gaoyukun.booxkomga.data.SeriesItem
import com.gaoyukun.booxkomga.data.SessionStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppScreen {
    LIBRARIES,
    BOOKS,
    READER
}

data class AppUiState(
    val isInitializing: Boolean = true,
    val session: KomgaSession? = null,
    val currentScreen: AppScreen = AppScreen.LIBRARIES,
    val baseUrlInput: String = "",
    val usernameInput: String = "",
    val passwordInput: String = "",
    val isLoggingIn: Boolean = false,
    val loginError: String? = null,
    val libraries: List<LibraryItem> = emptyList(),
    val selectedLibraryId: String? = null,
    val isLoadingLibraries: Boolean = false,
    val isLoadingSeries: Boolean = false,
    val series: List<SeriesItem> = emptyList(),
    val selectedSeries: SeriesItem? = null,
    val isLoadingBooks: Boolean = false,
    val books: List<BookItem> = emptyList(),
    val selectedBook: BookItem? = null,
    val dataError: String? = null
)

class AppViewModel(
    private val sessionStore: SessionStore,
    private val repository: KomgaRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(AppUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            sessionStore.sessionFlow.collectLatest { session ->
                if (session == null) {
                    _uiState.update {
                        it.copy(
                            isInitializing = false,
                            session = null,
                            currentScreen = AppScreen.LIBRARIES,
                            isLoggingIn = false,
                            loginError = null,
                            libraries = emptyList(),
                            selectedLibraryId = null,
                            isLoadingLibraries = false,
                            isLoadingSeries = false,
                            series = emptyList(),
                            selectedSeries = null,
                            isLoadingBooks = false,
                            books = emptyList(),
                            selectedBook = null,
                            dataError = null
                        )
                    }
                    return@collectLatest
                }

                _uiState.update {
                    it.copy(
                        isInitializing = false,
                        session = session,
                        currentScreen = AppScreen.LIBRARIES,
                        baseUrlInput = session.baseUrl,
                        usernameInput = session.username,
                        passwordInput = session.password,
                        isLoggingIn = false,
                        loginError = null,
                        dataError = null
                    )
                }
                loadLibraries(session)
            }
        }
    }

    fun updateBaseUrl(value: String) {
        _uiState.update { it.copy(baseUrlInput = value, loginError = null) }
    }

    fun updateUsername(value: String) {
        _uiState.update { it.copy(usernameInput = value, loginError = null) }
    }

    fun updatePassword(value: String) {
        _uiState.update { it.copy(passwordInput = value, loginError = null) }
    }

    fun login() {
        val state = _uiState.value
        if (state.isLoggingIn) return

        val baseUrl = state.baseUrlInput.trim()
        val username = state.usernameInput.trim()
        val password = state.passwordInput

        if (baseUrl.isBlank() || username.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(loginError = "Please fill server, username, and password.") }
            return
        }

        val session = repository.buildSession(
            baseUrl = baseUrl,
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
                AppScreen.BOOKS -> {
                    val series = state.selectedSeries ?: return@launch
                    loadBooks(session, series)
                }

                AppScreen.READER -> {
                    val series = state.selectedSeries ?: return@launch
                    loadBooks(session, series)
                }
            }
        }
    }

    fun selectLibrary(libraryId: String) {
        val session = _uiState.value.session ?: return
        if (_uiState.value.selectedLibraryId == libraryId) return
        _uiState.update {
            it.copy(
                selectedLibraryId = libraryId,
                currentScreen = AppScreen.LIBRARIES,
                selectedSeries = null,
                selectedBook = null,
                books = emptyList(),
                dataError = null
            )
        }
        viewModelScope.launch {
            loadSeries(session, libraryId)
        }
    }

    fun openSeries(seriesItem: SeriesItem) {
        val session = _uiState.value.session ?: return
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.BOOKS,
                selectedSeries = seriesItem,
                selectedBook = null,
                books = emptyList(),
                dataError = null
            )
        }
        viewModelScope.launch {
            loadBooks(session, seriesItem)
        }
    }

    fun openBook(bookItem: BookItem) {
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.READER,
                selectedBook = bookItem
            )
        }
    }

    fun navigateBack() {
        val state = _uiState.value
        when (state.currentScreen) {
            AppScreen.LIBRARIES -> Unit
            AppScreen.BOOKS -> {
                _uiState.update {
                    it.copy(
                        currentScreen = AppScreen.LIBRARIES,
                        selectedSeries = null,
                        isLoadingBooks = false,
                        books = emptyList(),
                        selectedBook = null,
                        dataError = null
                    )
                }
            }

            AppScreen.READER -> {
                _uiState.update {
                    it.copy(
                        currentScreen = AppScreen.BOOKS,
                        selectedBook = null
                    )
                }
            }
        }
    }

    private suspend fun loadLibraries(session: KomgaSession) {
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.LIBRARIES,
                isLoadingLibraries = true,
                isLoadingSeries = false,
                isLoadingBooks = false,
                libraries = emptyList(),
                series = emptyList(),
                books = emptyList(),
                selectedLibraryId = null,
                selectedSeries = null,
                selectedBook = null,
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
        val selectedLibraryId = libraries.firstOrNull()?.id
        _uiState.update {
            it.copy(
                isLoadingLibraries = false,
                libraries = libraries,
                selectedLibraryId = selectedLibraryId
            )
        }

        if (selectedLibraryId != null) {
            loadSeries(session, selectedLibraryId)
        } else {
            _uiState.update {
                it.copy(
                    isLoadingSeries = false,
                    isLoadingBooks = false,
                    series = emptyList(),
                    books = emptyList()
                )
            }
        }
    }

    private suspend fun loadSeries(session: KomgaSession, libraryId: String) {
        _uiState.update {
            it.copy(
                isLoadingSeries = true,
                series = emptyList(),
                selectedSeries = null,
                isLoadingBooks = false,
                books = emptyList(),
                selectedBook = null,
                dataError = null
            )
        }

        val result = repository.fetchSeries(session, libraryId)
        result.onFailure { error ->
            _uiState.update {
                it.copy(
                    isLoadingSeries = false,
                    dataError = error.toUiMessage()
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isLoadingSeries = false,
                series = result.getOrDefault(emptyList())
            )
        }
    }

    private suspend fun loadBooks(session: KomgaSession, seriesItem: SeriesItem) {
        _uiState.update {
            it.copy(
                isLoadingBooks = true,
                selectedSeries = seriesItem,
                books = emptyList(),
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

    private fun Throwable?.toUiMessage(): String {
        val message = this?.message?.trim()
        if (message.isNullOrBlank()) {
            return "Request failed. Check your server and network."
        }
        return message
    }
}

