package io.github.booxkomga.app

import io.github.booxkomga.core.data.AppConfigStore
import io.github.booxkomga.core.data.AppLanguage
import io.github.booxkomga.core.data.BookItem
import io.github.booxkomga.core.data.KomgaRepository
import io.github.booxkomga.core.data.KomgaSession
import io.github.booxkomga.core.data.LibraryBookItem
import io.github.booxkomga.core.data.SessionStore
import io.github.booxkomga.core.data.StoredAppConfig
import io.github.booxkomga.core.data.UiScaleLevel
import io.github.booxkomga.test.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelLibraryModeTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun selectingLibrariesRootResetsModeToKeepReading() = runTest {
        val vm = newViewModel()
        advanceUntilIdle()

        vm.selectLibraryContentMode(LibraryContentMode.ALL_SERIES)
        vm.selectRootScreen(AppScreen.SEARCH)
        vm.selectRootScreen(AppScreen.LIBRARIES)
        advanceUntilIdle()

        assertEquals(LibraryContentMode.KEEP_READING, vm.uiState.value.libraryContentMode)
    }

    @Test
    fun openBookFromKeepReadingNavigatesToReaderAndBackToLibraries() = runTest {
        val vm = newViewModel()
        advanceUntilIdle()

        vm.openBookFromLibraries(
            LibraryBookItem(
                id = "book-1",
                title = "Book 1",
                number = "1",
                seriesId = "series-1",
                seriesTitle = "Series 1",
                progressPage = 10,
                progressPagesCount = 100,
                progressPercent = 10
            )
        )
        assertEquals(AppScreen.READER, vm.uiState.value.currentScreen)
        assertEquals(AppScreen.LIBRARIES, vm.uiState.value.readerParentScreen)

        vm.navigateBack()
        advanceUntilIdle()

        assertEquals(AppScreen.LIBRARIES, vm.uiState.value.currentScreen)
        assertEquals(LibraryContentMode.KEEP_READING, vm.uiState.value.libraryContentMode)
        assertNull(vm.uiState.value.selectedBook)
    }

    @Test
    fun defaultModeIsKeepReadingOnStartup() = runTest {
        val vm = newViewModel()
        advanceUntilIdle()

        assertEquals(LibraryContentMode.KEEP_READING, vm.uiState.value.libraryContentMode)
    }

    @Test
    fun updateUiScaleLevel_updatesStateAndStore() = runTest {
        val store = FakeAppConfigStore()
        val vm = newViewModel(store)
        advanceUntilIdle()

        vm.updateUiScaleLevel(UiScaleLevel.LARGE)
        advanceUntilIdle()

        assertEquals(UiScaleLevel.LARGE, vm.uiState.value.uiScaleLevel)
        assertEquals(UiScaleLevel.LARGE, store.currentConfig.uiScaleLevel)
    }

    @Test
    fun indexOfSelectedBook_returnsExpectedIndex() {
        val books = listOf(
            BookItem(id = "book-1", title = "Book 1", number = "1"),
            BookItem(id = "book-2", title = "Book 2", number = "2")
        )

        assertEquals(1, indexOfSelectedBook(books, "book-2"))
        assertEquals(-1, indexOfSelectedBook(books, "book-3"))
    }

    @Test
    fun adjacentBookOrNull_respectsBoundary() {
        val books = listOf(
            BookItem(id = "book-1", title = "Book 1", number = "1"),
            BookItem(id = "book-2", title = "Book 2", number = "2"),
            BookItem(id = "book-3", title = "Book 3", number = "3")
        )

        assertEquals("book-2", adjacentBookOrNull(books, currentIndex = 0, step = 1)?.id)
        assertEquals("book-2", adjacentBookOrNull(books, currentIndex = 2, step = -1)?.id)
        assertNull(adjacentBookOrNull(books, currentIndex = 0, step = -1))
        assertNull(adjacentBookOrNull(books, currentIndex = 2, step = 1))
    }

    private fun newViewModel(store: FakeAppConfigStore = FakeAppConfigStore()): AppViewModel {
        return AppViewModel(
            sessionStore = store,
            repository = KomgaRepository(),
            localizedStringProvider = { _, _ -> "" }
        )
    }
}

private class FakeAppConfigStore : AppConfigStore {
    private val flow = MutableStateFlow(
        StoredAppConfig(
            session = null,
            language = AppLanguage.EN,
            uiScaleLevel = UiScaleLevel.DEFAULT,
            seriesRowsPerPage = SessionStore.DEFAULT_SERIES_ROWS_PER_PAGE
        )
    )

    override val appConfigFlow: Flow<StoredAppConfig> = flow.asStateFlow()
    val currentConfig: StoredAppConfig
        get() = flow.value

    override suspend fun saveSession(session: KomgaSession) {
        flow.value = flow.value.copy(session = session)
    }

    override suspend fun saveLanguage(language: AppLanguage) {
        flow.value = flow.value.copy(language = language)
    }

    override suspend fun saveUiScaleLevel(uiScaleLevel: UiScaleLevel) {
        flow.value = flow.value.copy(uiScaleLevel = uiScaleLevel)
    }

    override suspend fun saveSeriesRowsPerPage(rowsPerPage: Int) {
        flow.value = flow.value.copy(
            seriesRowsPerPage = SessionStore.clampSeriesRowsPerPage(rowsPerPage)
        )
    }

    override suspend fun clearSession() {
        flow.value = flow.value.copy(session = null)
    }
}
