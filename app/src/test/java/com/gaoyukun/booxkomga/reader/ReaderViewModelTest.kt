package com.gaoyukun.booxkomga.reader

import com.gaoyukun.booxkomga.data.KomgaRepository
import com.gaoyukun.booxkomga.data.KomgaSession
import com.gaoyukun.booxkomga.data.ReaderSettings
import com.gaoyukun.booxkomga.data.ReaderSettingsDataSource
import com.gaoyukun.booxkomga.test.MainDispatcherRule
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
    fun onAutoDoublePageOnLandscapeChange_updatesStateAndPersists() = runTest {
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

        vm.onAutoDoublePageOnLandscapeChange(true, isLandscape = false)
        advanceUntilIdle()

        assertEquals(true, vm.uiState.value.autoDoublePageOnLandscape)
        assertEquals(true, settingsStore.savedAutoDoublePageOnLandscape)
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

        vm.onAutoDoublePageOnLandscapeChange(true, isLandscape = false)
        vm.onLongPressRotateSpreadChange(true, isLandscape = false)
        advanceUntilIdle()

        assertEquals(true, vm.uiState.value.longPressRotateSpreadEnabled)
        assertEquals(false, vm.uiState.value.autoDoublePageOnLandscape)
        assertEquals(true, vm.uiState.value.seamlessDoublePage)
        assertEquals(true, settingsStore.savedLongPressRotateSpread)
        assertEquals(false, settingsStore.savedAutoDoublePageOnLandscape)
        assertEquals(true, settingsStore.savedSeamlessDoublePage)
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
}

private class FakeReaderSettingsDataSource : ReaderSettingsDataSource {
    var savedScaleMode: ReaderScaleMode? = null
    var savedAutoDoublePageOnLandscape: Boolean? = null
    var savedSeamlessDoublePage: Boolean? = null
    var savedLongPressRotateSpread: Boolean? = null

    override suspend fun getSettings(): ReaderSettings = ReaderSettings()

    override suspend fun saveReadingDirection(direction: ReaderReadingDirection) = Unit

    override suspend fun saveLayout(layout: ReaderDisplayLayout) = Unit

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
