package com.gaoyukun.booxkomga.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.activity.compose.BackHandler
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gaoyukun.booxkomga.ui.BooksScreen
import com.gaoyukun.booxkomga.ui.LibraryScreen
import com.gaoyukun.booxkomga.ui.LoginScreen
import com.gaoyukun.booxkomga.ui.ReaderScreen
import com.gaoyukun.booxkomga.ui.theme.BooxKomgaTheme

@Composable
fun BooxKomgaApp() {
    val viewModel: AppViewModel = viewModel(
        factory = AppViewModelFactory(LocalContext.current)
    )
    val state by viewModel.uiState.collectAsState()
    val canGoBack = state.session != null && state.currentScreen != AppScreen.LIBRARIES

    BackHandler(enabled = canGoBack) {
        viewModel.navigateBack()
    }

    BooxKomgaTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            when {
                state.isInitializing -> LoadingScreen()
                state.session == null -> LoginScreen(
                    baseUrl = state.baseUrlInput,
                    username = state.usernameInput,
                    password = state.passwordInput,
                    isLoggingIn = state.isLoggingIn,
                    error = state.loginError,
                    onBaseUrlChange = viewModel::updateBaseUrl,
                    onUsernameChange = viewModel::updateUsername,
                    onPasswordChange = viewModel::updatePassword,
                    onLoginClick = viewModel::login
                )

                else -> when (state.currentScreen) {
                    AppScreen.LIBRARIES -> LibraryScreen(
                        libraries = state.libraries,
                        selectedLibraryId = state.selectedLibraryId,
                        series = state.series,
                        isLoadingLibraries = state.isLoadingLibraries,
                        isLoadingSeries = state.isLoadingSeries,
                        error = state.dataError,
                        onSelectLibrary = viewModel::selectLibrary,
                        onOpenSeries = viewModel::openSeries,
                        onRefresh = viewModel::refresh,
                        onLogout = viewModel::logout
                    )

                    AppScreen.BOOKS -> BooksScreen(
                        selectedSeries = state.selectedSeries,
                        books = state.books,
                        isLoadingBooks = state.isLoadingBooks,
                        error = state.dataError,
                        onBack = viewModel::navigateBack,
                        onRefresh = viewModel::refresh,
                        onLogout = viewModel::logout,
                        onOpenBook = viewModel::openBook
                    )

                    AppScreen.READER -> ReaderScreen(
                        session = state.session,
                        selectedSeries = state.selectedSeries,
                        selectedBook = state.selectedBook,
                        onBack = viewModel::navigateBack,
                        onLogout = viewModel::logout
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(text = "Loading...")
    }
}
