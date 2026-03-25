package io.github.booxkomga.app

import android.content.Context
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.booxkomga.R
import io.github.booxkomga.core.data.AppLanguage
import io.github.booxkomga.feature.books.ui.BooksScreen
import io.github.booxkomga.feature.library.ui.LibraryScreen
import io.github.booxkomga.feature.auth.ui.LoginScreen
import io.github.booxkomga.feature.reader.ui.ReaderScreen
import io.github.booxkomga.feature.search.ui.SearchScreen
import io.github.booxkomga.feature.settings.ui.SettingsScreen
import io.github.booxkomga.core.ui.common.InkActionButton
import io.github.booxkomga.core.ui.theme.BooxKomgaTheme
import io.github.booxkomga.core.ui.theme.InkTokens
import java.util.Locale

@Composable
fun BooxKomgaApp() {
    val baseContext = LocalContext.current
    val viewModel: AppViewModel = viewModel(
        factory = AppViewModelFactory(baseContext)
    )
    val state by viewModel.uiState.collectAsState()
    val localizedContext = remember(baseContext, state.language) {
        createLocalizedContext(baseContext, state.language)
    }
    val canGoBack = state.session != null &&
        (state.currentScreen == AppScreen.BOOKS || state.currentScreen == AppScreen.READER)

    BackHandler(enabled = canGoBack) {
        viewModel.navigateBack()
    }

    BooxKomgaTheme(uiScaleLevel = state.uiScaleLevel) {
        CompositionLocalProvider(LocalContext provides localizedContext) {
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

                    state.currentScreen.isRootScreen() -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.weight(1f)) {
                                when (state.currentScreen) {
                                    AppScreen.LIBRARIES -> LibraryScreen(
                                        libraries = state.libraries,
                                        selectedLibraryId = state.selectedLibraryId,
                                        contentMode = state.libraryContentMode,
                                        series = state.librarySeries,
                                        books = state.libraryBooks,
                                        seriesRowsPerPage = state.seriesRowsPerPage,
                                        isLoadingLibraries = state.isLoadingLibraries,
                                        isLoadingContent = state.isLoadingLibraryContent,
                                        error = state.dataError,
                                        onSelectLibrary = viewModel::selectLibrary,
                                        onSelectMode = viewModel::selectLibraryContentMode,
                                        onOpenSeries = viewModel::openSeriesFromLibraries,
                                        onOpenBook = viewModel::openBookFromLibraries,
                                        onRefresh = viewModel::refresh,
                                        onLogout = viewModel::logout
                                    )

                                    AppScreen.SEARCH -> SearchScreen(
                                        query = state.searchQuery,
                                        isSearching = state.isSearchingSeries,
                                        hasSearched = state.hasSearchedSeries,
                                        results = state.searchedSeries,
                                        error = state.searchError,
                                        onQueryChange = viewModel::updateSearchQuery,
                                        onSearch = viewModel::searchSeries,
                                        onOpenSeries = viewModel::openSeriesFromSearch,
                                        onRefresh = viewModel::refresh
                                    )

                                    AppScreen.SETTINGS -> SettingsScreen(
                                        primaryBaseUrl = state.baseUrlInput,
                                        backupBaseUrl = state.backupBaseUrlInput,
                                        username = state.usernameInput,
                                        password = state.passwordInput,
                                        language = state.language,
                                        uiScaleLevel = state.uiScaleLevel,
                                        seriesRowsPerPage = state.seriesRowsPerPage,
                                        isSaving = state.isSavingSettings,
                                        error = state.settingsError,
                                        success = state.settingsSuccess,
                                        onPrimaryBaseUrlChange = viewModel::updateBaseUrl,
                                        onBackupBaseUrlChange = viewModel::updateBackupBaseUrl,
                                        onUsernameChange = viewModel::updateUsername,
                                        onPasswordChange = viewModel::updatePassword,
                                        onLanguageChange = viewModel::updateLanguage,
                                        onUiScaleLevelChange = viewModel::updateUiScaleLevel,
                                        onSeriesRowsPerPageChange = viewModel::updateSeriesRowsPerPage,
                                        onSaveAndReconnect = viewModel::saveSettingsAndReconnect,
                                        onLogout = viewModel::logout
                                    )

                                    else -> Unit
                                }
                            }
                            BottomTabBar(
                                currentScreen = state.currentScreen,
                                onSelectScreen = viewModel::selectRootScreen
                            )
                        }
                    }

                    state.currentScreen == AppScreen.BOOKS -> BooksScreen(
                        selectedSeries = state.selectedSeries,
                        books = state.books,
                        rowsPerPage = state.seriesRowsPerPage,
                        isLoadingBooks = state.isLoadingBooks,
                        error = state.dataError,
                        onBack = viewModel::navigateBack,
                        onRefresh = viewModel::refresh,
                        onLogout = viewModel::logout,
                        onOpenBook = viewModel::openBook
                    )

                    else -> ReaderScreen(
                        session = state.session,
                        selectedSeries = state.selectedSeries,
                        selectedBook = state.selectedBook,
                        readerSeriesBooks = state.readerSeriesBooks,
                        onBack = viewModel::navigateBack,
                        onLogout = viewModel::logout,
                        onOpenPreviousBook = viewModel::openPreviousBookFromReader,
                        onOpenNextBook = viewModel::openNextBookFromReader
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomTabBar(
    currentScreen: AppScreen,
    onSelectScreen: (AppScreen) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = InkTokens.screenHorizontalPadding,
                vertical = InkTokens.rowSpacing
            ),
        horizontalArrangement = Arrangement.spacedBy(InkTokens.rowSpacing)
    ) {
        BottomTabItem(
            modifier = Modifier.weight(1f),
            text = stringResource(R.string.tab_libraries),
            selected = currentScreen == AppScreen.LIBRARIES,
            onClick = { onSelectScreen(AppScreen.LIBRARIES) }
        )
        BottomTabItem(
            modifier = Modifier.weight(1f),
            text = stringResource(R.string.tab_search),
            selected = currentScreen == AppScreen.SEARCH,
            onClick = { onSelectScreen(AppScreen.SEARCH) }
        )
        BottomTabItem(
            modifier = Modifier.weight(1f),
            text = stringResource(R.string.tab_settings),
            selected = currentScreen == AppScreen.SETTINGS,
            onClick = { onSelectScreen(AppScreen.SETTINGS) }
        )
    }
}

@Composable
private fun BottomTabItem(
    modifier: Modifier,
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    InkActionButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        selected = selected
    )
}

@Composable
private fun LoadingScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(text = stringResource(R.string.loading))
    }
}

private fun createLocalizedContext(context: Context, language: AppLanguage): Context {
    val locale = Locale.forLanguageTag(language.tag)
    Locale.setDefault(locale)
    val config = Configuration(context.resources.configuration)
    config.setLocale(locale)
    return context.createConfigurationContext(config)
}
