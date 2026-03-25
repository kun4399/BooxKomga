package io.github.booxkomga.feature.reader

import io.github.booxkomga.core.data.KomgaRepository
import io.github.booxkomga.core.data.KomgaSession
import io.github.booxkomga.core.data.ReaderRemoteDataSource
import io.github.booxkomga.core.data.ReaderSettings
import io.github.booxkomga.core.data.ReaderSettingsDataSource
import io.github.booxkomga.test.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReaderViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun onScaleModeChange_updatesStateAndPersists() = runTest {
        val settingsStore = FakeReaderSettingsDataSource()
        val vm = ReaderViewModel(
            session = KomgaSession(
                primaryBaseUrl = "http://127.0.0.1/",
                backupBaseUrl = null,
                username = "u",
                password = "p"
            ),
            bookId = "book-1",
            repository = KomgaRepository(),
            settingsStore = settingsStore,
            loadOnInit = false
        )

        vm.onScaleModeChange(ReaderScaleMode.FILL_WIDTH)
        advanceUntilIdle()

        assertEquals(ReaderScaleMode.FILL_WIDTH, vm.uiState.value.scaleMode)
        assertEquals(ReaderScaleMode.FILL_WIDTH, settingsStore.savedScaleMode)
    }

    @Test
    fun onLayoutChange_updatesStateAndPersists() = runTest {
        val settingsStore = FakeReaderSettingsDataSource()
        val vm = ReaderViewModel(
            session = KomgaSession(
                primaryBaseUrl = "http://127.0.0.1/",
                backupBaseUrl = null,
                username = "u",
                password = "p"
            ),
            bookId = "book-1",
            repository = KomgaRepository(),
            settingsStore = settingsStore,
            loadOnInit = false
        )

        vm.onLayoutChange(ReaderDisplayLayout.SINGLE_PAGE)
        advanceUntilIdle()

        assertEquals(ReaderDisplayLayout.SINGLE_PAGE, vm.uiState.value.layout)
        assertEquals(ReaderDisplayLayout.SINGLE_PAGE, settingsStore.savedLayout)
    }

    @Test
    fun onAutoDoublePageOnLandscapeChange_updatesStateAndPersists() = runTest {
        val settingsStore = FakeReaderSettingsDataSource()
        val repository = FakeReaderRepository(
            pages = listOf(1, 2, 3),
            progressPage = 1
        )
        val vm = ReaderViewModel(
            session = testSession(),
            bookId = "book-1",
            repository = repository,
            settingsStore = settingsStore,
            loadOnInit = true,
            prefetchImages = false
        )

        advanceUntilIdle()
        vm.onAutoDoublePageOnLandscapeChange(true, isLandscape = false)
        advanceUntilIdle()

        assertEquals(true, vm.uiState.value.autoDoublePageOnLandscape)
        assertEquals(ReaderDisplayLayout.SINGLE_PAGE, vm.uiState.value.layout)
        assertEquals(true, settingsStore.savedAutoDoublePageOnLandscape)
        assertEquals(ReaderDisplayLayout.SINGLE_PAGE, settingsStore.savedLayout)
    }

    @Test
    fun onSeamlessDoublePageChange_updatesStateAndPersists() = runTest {
        val settingsStore = FakeReaderSettingsDataSource()
        val vm = ReaderViewModel(
            session = KomgaSession(
                primaryBaseUrl = "http://127.0.0.1/",
                backupBaseUrl = null,
                username = "u",
                password = "p"
            ),
            bookId = "book-1",
            repository = KomgaRepository(),
            settingsStore = settingsStore,
            loadOnInit = false
        )

        vm.onSeamlessDoublePageChange(true)
        advanceUntilIdle()

        assertEquals(true, vm.uiState.value.seamlessDoublePage)
        assertEquals(true, settingsStore.savedSeamlessDoublePage)
    }

    @Test
    fun onLongPressRotateSpreadChange_updatesStateAndDisablesAutoLandscapeMode() = runTest {
        val settingsStore = FakeReaderSettingsDataSource()
        val repository = FakeReaderRepository(
            pages = listOf(1, 2, 3),
            progressPage = 1
        )
        val vm = ReaderViewModel(
            session = testSession(),
            bookId = "book-1",
            repository = repository,
            settingsStore = settingsStore,
            loadOnInit = true,
            prefetchImages = false
        )

        advanceUntilIdle()
        vm.onAutoDoublePageOnLandscapeChange(true, isLandscape = false)
        vm.onLongPressRotateSpreadChange(true, isLandscape = false)
        advanceUntilIdle()

        assertEquals(true, vm.uiState.value.longPressRotateSpreadEnabled)
        assertEquals(ReaderDisplayLayout.SINGLE_PAGE, vm.uiState.value.layout)
        assertEquals(false, vm.uiState.value.autoDoublePageOnLandscape)
        assertEquals(true, vm.uiState.value.seamlessDoublePage)
        assertEquals(true, settingsStore.savedLongPressRotateSpread)
        assertEquals(false, settingsStore.savedAutoDoublePageOnLandscape)
        assertEquals(true, settingsStore.savedSeamlessDoublePage)
        assertEquals(ReaderDisplayLayout.SINGLE_PAGE, settingsStore.savedLayout)
    }

    @Test
    fun onSeamlessDoublePageChange_ignoredWhenLongPressRotateEnabled() = runTest {
        val settingsStore = FakeReaderSettingsDataSource()
        val vm = ReaderViewModel(
            session = KomgaSession(
                primaryBaseUrl = "http://127.0.0.1/",
                backupBaseUrl = null,
                username = "u",
                password = "p"
            ),
            bookId = "book-1",
            repository = KomgaRepository(),
            settingsStore = settingsStore,
            loadOnInit = false
        )

        vm.onLongPressRotateSpreadChange(true, isLandscape = false)
        vm.onSeamlessDoublePageChange(false)
        advanceUntilIdle()

        assertEquals(true, vm.uiState.value.seamlessDoublePage)
    }

    @Test
    fun isNextPageZone_matchesReadingDirection() {
        assertTrue(isNextPageZone(ReaderReadingDirection.RIGHT_TO_LEFT, ReaderLongPressZone.LEFT))
        assertFalse(isNextPageZone(ReaderReadingDirection.RIGHT_TO_LEFT, ReaderLongPressZone.RIGHT))
        assertTrue(isNextPageZone(ReaderReadingDirection.LEFT_TO_RIGHT, ReaderLongPressZone.RIGHT))
        assertFalse(isNextPageZone(ReaderReadingDirection.LEFT_TO_RIGHT, ReaderLongPressZone.LEFT))
    }

    @Test
    fun isPreviousPageZone_matchesReadingDirection() {
        assertTrue(isPreviousPageZone(ReaderReadingDirection.RIGHT_TO_LEFT, ReaderLongPressZone.RIGHT))
        assertFalse(isPreviousPageZone(ReaderReadingDirection.RIGHT_TO_LEFT, ReaderLongPressZone.LEFT))
        assertTrue(isPreviousPageZone(ReaderReadingDirection.LEFT_TO_RIGHT, ReaderLongPressZone.LEFT))
        assertFalse(isPreviousPageZone(ReaderReadingDirection.LEFT_TO_RIGHT, ReaderLongPressZone.RIGHT))
    }

    @Test
    fun loadOnInit_anchorsToNearestLowerProgressPage() = runTest {
        val settingsStore = FakeReaderSettingsDataSource().apply {
            settings = ReaderSettings(layout = ReaderDisplayLayout.SINGLE_PAGE)
        }
        val repository = FakeReaderRepository(
            pages = listOf(1, 3, 5, 7),
            progressPage = 6
        )
        val vm = ReaderViewModel(
            session = testSession(),
            bookId = "book-1",
            repository = repository,
            settingsStore = settingsStore,
            loadOnInit = true,
            prefetchImages = false
        )

        advanceUntilIdle()

        assertEquals(2, vm.uiState.value.currentSpreadIndex)
        assertEquals(listOf(5), vm.uiState.value.currentSpread)
    }

    @Test
    fun loadOnInit_longPressRotateEnabled_usesSinglePageLayout() = runTest {
        val settingsStore = FakeReaderSettingsDataSource().apply {
            settings = ReaderSettings(
                layout = ReaderDisplayLayout.DOUBLE_PAGES,
                autoDoublePageOnLandscape = false,
                longPressRotateSpread = true
            )
        }
        val repository = FakeReaderRepository(
            pages = listOf(1, 2, 3),
            progressPage = 1
        )
        val vm = ReaderViewModel(
            session = testSession(),
            bookId = "book-1",
            repository = repository,
            settingsStore = settingsStore,
            loadOnInit = true,
            prefetchImages = false
        )

        advanceUntilIdle()

        assertTrue(vm.uiState.value.longPressRotateSpreadEnabled)
        assertEquals(ReaderDisplayLayout.SINGLE_PAGE, vm.uiState.value.layout)
    }

    @Test
    fun loadOnInit_progressBeforeFirstPage_fallsBackToFirstSpread() = runTest {
        val settingsStore = FakeReaderSettingsDataSource().apply {
            settings = ReaderSettings(layout = ReaderDisplayLayout.SINGLE_PAGE)
        }
        val repository = FakeReaderRepository(
            pages = listOf(2, 4, 6),
            progressPage = 1
        )
        val vm = ReaderViewModel(
            session = testSession(),
            bookId = "book-1",
            repository = repository,
            settingsStore = settingsStore,
            loadOnInit = true,
            prefetchImages = false
        )

        advanceUntilIdle()

        assertEquals(0, vm.uiState.value.currentSpreadIndex)
        assertEquals(listOf(2), vm.uiState.value.currentSpread)
    }

    @Test
    fun pageTurns_syncReadProgressAndSkipOutOfRangeTurns() = runTest {
        val settingsStore = FakeReaderSettingsDataSource().apply {
            settings = ReaderSettings(layout = ReaderDisplayLayout.SINGLE_PAGE)
        }
        val repository = FakeReaderRepository(
            pages = listOf(1, 2, 3),
            progressPage = 2
        )
        val vm = ReaderViewModel(
            session = testSession(),
            bookId = "book-1",
            repository = repository,
            settingsStore = settingsStore,
            loadOnInit = true,
            prefetchImages = false
        )

        advanceUntilIdle()
        vm.onLeftTap() // page 3
        vm.onLeftTap() // out of range, ignored
        vm.onRightTap() // page 2
        vm.onRightTap() // page 1
        vm.onRightTap() // out of range, ignored
        advanceUntilIdle()

        assertEquals(listOf(3, 2, 1), repository.syncedPages)
    }

    @Test
    fun jumpToPage_movesToTargetSpreadSyncsProgressAndClosesControls() = runTest {
        val settingsStore = FakeReaderSettingsDataSource().apply {
            settings = ReaderSettings(layout = ReaderDisplayLayout.SINGLE_PAGE)
        }
        val repository = FakeReaderRepository(
            pages = listOf(1, 2, 3, 4, 5),
            progressPage = 1
        )
        val vm = ReaderViewModel(
            session = testSession(),
            bookId = "book-1",
            repository = repository,
            settingsStore = settingsStore,
            loadOnInit = true,
            prefetchImages = false
        )

        advanceUntilIdle()
        vm.onCenterTap()
        vm.toggleSettings()
        vm.jumpToPage(4)
        advanceUntilIdle()

        assertEquals(listOf(4), vm.uiState.value.currentSpread)
        assertFalse(vm.uiState.value.showControls)
        assertFalse(vm.uiState.value.showSettings)
        assertEquals(listOf(4), repository.syncedPages)
    }

    @Test
    fun jumpToPage_outOfRangeClampsToBoundaryPages() = runTest {
        val settingsStore = FakeReaderSettingsDataSource().apply {
            settings = ReaderSettings(layout = ReaderDisplayLayout.SINGLE_PAGE)
        }
        val repository = FakeReaderRepository(
            pages = listOf(1, 2, 3),
            progressPage = 1
        )
        val vm = ReaderViewModel(
            session = testSession(),
            bookId = "book-1",
            repository = repository,
            settingsStore = settingsStore,
            loadOnInit = true,
            prefetchImages = false
        )

        advanceUntilIdle()
        vm.jumpToPage(99)
        vm.jumpToPage(-10)
        advanceUntilIdle()

        assertEquals(listOf(1), vm.uiState.value.currentSpread)
        assertEquals(listOf(3, 1), repository.syncedPages)
    }

    private fun testSession(): KomgaSession {
        return KomgaSession(
            primaryBaseUrl = "http://127.0.0.1/",
            backupBaseUrl = null,
            username = "u",
            password = "p"
        )
    }
}

private class FakeReaderSettingsDataSource : ReaderSettingsDataSource {
    var settings: ReaderSettings = ReaderSettings()
    var savedLayout: ReaderDisplayLayout? = null
    var savedScaleMode: ReaderScaleMode? = null
    var savedAutoDoublePageOnLandscape: Boolean? = null
    var savedSeamlessDoublePage: Boolean? = null
    var savedLongPressRotateSpread: Boolean? = null

    override suspend fun getSettings(): ReaderSettings = settings

    override suspend fun saveReadingDirection(direction: ReaderReadingDirection) = Unit

    override suspend fun saveLayout(layout: ReaderDisplayLayout) {
        savedLayout = layout
    }

    override suspend fun saveScaleMode(mode: ReaderScaleMode) {
        savedScaleMode = mode
    }

    override suspend fun saveAutoDoublePageOnLandscape(enabled: Boolean) {
        savedAutoDoublePageOnLandscape = enabled
    }

    override suspend fun saveSeamlessDoublePage(enabled: Boolean) {
        savedSeamlessDoublePage = enabled
    }

    override suspend fun saveLongPressRotateSpread(enabled: Boolean) {
        savedLongPressRotateSpread = enabled
    }
}

private class FakeReaderRepository(
    private val pages: List<Int>,
    private val progressPage: Int?
) : ReaderRemoteDataSource {
    val syncedPages: MutableList<Int> = mutableListOf()

    override suspend fun fetchBookPages(
        session: KomgaSession,
        bookId: String
    ): Result<List<Int>> = Result.success(pages)

    override suspend fun fetchBookPageImage(
        session: KomgaSession,
        bookId: String,
        pageNumber: Int
    ): Result<ByteArray> = Result.failure(IllegalStateException("Not used in this test."))

    override suspend fun fetchBookReadProgressPage(
        session: KomgaSession,
        bookId: String
    ): Result<Int?> = Result.success(progressPage)

    override suspend fun updateBookReadProgress(
        session: KomgaSession,
        bookId: String,
        pageNumber: Int
    ): Result<Unit> {
        syncedPages += pageNumber
        return Result.success(Unit)
    }
}
