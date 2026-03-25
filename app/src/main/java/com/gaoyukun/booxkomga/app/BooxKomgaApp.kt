package com.gaoyukun.booxkomga.app

import android.content.Context
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gaoyukun.booxkomga.R
import com.gaoyukun.booxkomga.data.AppLanguage
import com.gaoyukun.booxkomga.ui.BooksScreen
import com.gaoyukun.booxkomga.ui.LibraryScreen
import com.gaoyukun.booxkomga.ui.LoginScreen
import com.gaoyukun.booxkomga.ui.ReaderScreen
import com.gaoyukun.booxkomga.ui.SearchScreen
import com.gaoyukun.booxkomga.ui.SettingsScreen
import com.gaoyukun.booxkomga.ui.common.inklessClickable
import com.gaoyukun.booxkomga.ui.theme.BooxKomgaTheme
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

    BooxKomgaTheme {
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

                    isRootScreen(state.currentScreen) -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.weight(1f)) {
                                when (state.currentScreen) {
                                    AppScreen.LIBRARIES -> LibraryScreen(
                                        libraries = state.libraries,
                                        selectedLibraryId = state.selectedLibraryId,
                                        series = state.series,
                                        isLoadingLibraries = state.isLoadingLibraries,
                                        isLoadingSeries = state.isLoadingSeries,
                                        error = state.dataError,
                                        onSelectLibrary = viewModel::selectLibrary,
                                        onOpenSeries = viewModel::openSeriesFromLibraries,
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
                                        isSaving = state.isSavingSettings,
                                        error = state.settingsError,
                                        success = state.settingsSuccess,
                                        onPrimaryBaseUrlChange = viewModel::updateBaseUrl,
                                        onBackupBaseUrlChange = viewModel::updateBackupBaseUrl,
                                        onUsernameChange = viewModel::updateUsername,
                                        onPasswordChange = viewModel::updatePassword,
                                        onLanguageChange = viewModel::updateLanguage,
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
                        onBack = viewModel::navigateBack,
                        onLogout = viewModel::logout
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
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
    val border = if (selected) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    }

    Surface(
        modifier = modifier.inklessClickable(onClick),
        border = border,
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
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

private fun isRootScreen(screen: AppScreen): Boolean {
    return screen == AppScreen.LIBRARIES || screen == AppScreen.SEARCH || screen == AppScreen.SETTINGS
}

private fun createLocalizedContext(context: Context, language: AppLanguage): Context {
    val locale = Locale.forLanguageTag(language.tag)
    Locale.setDefault(locale)
    val config = Configuration(context.resources.configuration)
    config.setLocale(locale)
    return context.createConfigurationContext(config)
}
