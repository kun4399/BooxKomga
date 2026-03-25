package com.gaoyukun.booxkomga.reader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gaoyukun.booxkomga.data.KomgaRepository
import com.gaoyukun.booxkomga.data.KomgaSession
import com.gaoyukun.booxkomga.data.ReaderRemoteDataSource
import com.gaoyukun.booxkomga.data.ReaderSettingsDataSource
import com.gaoyukun.booxkomga.data.ReaderSettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ReaderUiState(
    val isLoadingPages: Boolean = true,
    val error: String? = null,
    val showControls: Boolean = false,
    val showSettings: Boolean = false,
    val readingDirection: ReaderReadingDirection = ReaderReadingDirection.RIGHT_TO_LEFT,
    val layout: ReaderDisplayLayout = ReaderDisplayLayout.DOUBLE_PAGES,
    val scaleMode: ReaderScaleMode = ReaderScaleMode.FIT_INSIDE,
    val autoDoublePageOnLandscape: Boolean = false,
    val seamlessDoublePage: Boolean = false,
    val longPressRotateSpreadEnabled: Boolean = false,
    val longPressRotateSpreadActive: Boolean = false,
    val longPressRotateRestorePage: Int? = null,
    val pageNumbers: List<Int> = emptyList(),
    val spreads: List<List<Int>> = emptyList(),
    val currentSpreadIndex: Int = 0,
    val loadedBitmaps: Map<Int, Bitmap> = emptyMap(),
    val loadingPages: Set<Int> = emptySet()
) {
    val currentSpread: List<Int>
        get() = spreads.getOrNull(currentSpreadIndex).orEmpty()
}

class ReaderViewModel(
    private val session: KomgaSession,
    private val bookId: String,
    private val repository: ReaderRemoteDataSource,
    private val settingsStore: ReaderSettingsDataSource,
    private val loadOnInit: Boolean = true,
    private val prefetchImages: Boolean = true
) : ViewModel() {
    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState = _uiState.asStateFlow()

    private val bitmapCache = linkedMapOf<Int, Bitmap>()
    private val loadingJobs = mutableMapOf<Int, Job>()
    private val progressSyncInFlight = mutableSetOf<Int>()
    private var lastOrientationIsLandscape: Boolean? = null
    private var lastSyncedPage: Int? = null

    init {
        if (loadOnInit) {
            viewModelScope.launch {
                val settings = settingsStore.getSettings()
                val longPressEnabled = settings.longPressRotateSpread && !settings.autoDoublePageOnLandscape
                _uiState.update {
                    it.copy(
                        readingDirection = settings.readingDirection,
                        layout = settings.layout,
                        scaleMode = settings.scaleMode,
                        autoDoublePageOnLandscape = settings.autoDoublePageOnLandscape,
                        seamlessDoublePage = if (longPressEnabled) true else settings.seamlessDoublePage,
                        longPressRotateSpreadEnabled = longPressEnabled
                    )
                }
                loadPages()
            }
        }
    }

    fun toggleSettings() {
        _uiState.update { it.copy(showControls = true, showSettings = !it.showSettings) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(showSettings = false) }
    }

    fun onScaleModeChange(mode: ReaderScaleMode) {
        _uiState.update { it.copy(scaleMode = mode) }
        viewModelScope.launch {
            settingsStore.saveScaleMode(mode)
        }
    }

    fun onAutoDoublePageOnLandscapeChange(enabled: Boolean, isLandscape: Boolean) {
        lastOrientationIsLandscape = isLandscape
        val disableLongPressMode = enabled && _uiState.value.longPressRotateSpreadEnabled
        _uiState.update {
            it.copy(
                autoDoublePageOnLandscape = enabled,
                longPressRotateSpreadEnabled = if (disableLongPressMode) false else it.longPressRotateSpreadEnabled,
                longPressRotateSpreadActive = if (disableLongPressMode) false else it.longPressRotateSpreadActive,
                longPressRotateRestorePage = if (disableLongPressMode) null else it.longPressRotateRestorePage
            )
        }
        viewModelScope.launch {
            settingsStore.saveAutoDoublePageOnLandscape(enabled)
            if (disableLongPressMode) settingsStore.saveLongPressRotateSpread(false)
        }
        if (enabled) {
            if (isLandscape) autoSwitchToDoublePageForLandscape()
            else autoSwitchToSinglePageForPortrait()
        }
    }

    fun onLongPressRotateSpreadChange(enabled: Boolean, isLandscape: Boolean) {
        lastOrientationIsLandscape = isLandscape
        val wasActive = _uiState.value.longPressRotateSpreadActive
        val restorePageBeforeDisable = _uiState.value.longPressRotateRestorePage
        val disableAutoLandscape = enabled && _uiState.value.autoDoublePageOnLandscape
        _uiState.update {
            it.copy(
                longPressRotateSpreadEnabled = enabled,
                longPressRotateSpreadActive = false,
                longPressRotateRestorePage = null,
                seamlessDoublePage = if (enabled) true else it.seamlessDoublePage,
                autoDoublePageOnLandscape = if (disableAutoLandscape) false else it.autoDoublePageOnLandscape
            )
        }
        viewModelScope.launch {
            settingsStore.saveLongPressRotateSpread(enabled)
            if (disableAutoLandscape) settingsStore.saveAutoDoublePageOnLandscape(false)
            if (enabled) settingsStore.saveSeamlessDoublePage(true)
        }

        if (enabled) {
            val anchorPage = _uiState.value.currentSpread.firstOrNull()
            if (anchorPage != null && _uiState.value.layout != ReaderDisplayLayout.SINGLE_PAGE) {
                _uiState.update {
                    it.copy(
                        layout = ReaderDisplayLayout.SINGLE_PAGE,
                        showSettings = false,
                        showControls = false
                    )
                }
                rebuildSpreads(anchorPage = anchorPage, preferAnchorAsFirstPage = false)
            }
        } else if (wasActive) {
            val anchorPage = restorePageBeforeDisable ?: _uiState.value.currentSpread.firstOrNull() ?: return
            _uiState.update {
                it.copy(
                    layout = ReaderDisplayLayout.SINGLE_PAGE,
                    showSettings = false,
                    showControls = false
                )
            }
            rebuildSpreads(anchorPage = anchorPage, preferAnchorAsFirstPage = false)
        }
    }

    fun onReaderAreaLongPress(isLandscape: Boolean, zone: ReaderLongPressZone) {
        val state = _uiState.value
        if (!state.longPressRotateSpreadEnabled) return

        if (state.longPressRotateSpreadActive) {
            deactivateLongPressRotateSpread()
            return
        }

        if (isLandscape || state.layout != ReaderDisplayLayout.SINGLE_PAGE) return
        val currentPage = state.currentSpread.firstOrNull() ?: return

        when {
            isNextPageZone(state.readingDirection, zone) -> {
                if (!hasNextPage(currentPage, state.pageNumbers)) return
                activateLongPressRotateSpread(
                    spreadFirstPage = currentPage,
                    restorePage = currentPage
                )
            }

            isPreviousPageZone(state.readingDirection, zone) -> {
                val previousPage = previousPageOf(currentPage, state.pageNumbers) ?: return
                activateLongPressRotateSpread(
                    spreadFirstPage = previousPage,
                    restorePage = currentPage
                )
            }
        }
    }

    fun onSeamlessDoublePageChange(enabled: Boolean) {
        if (_uiState.value.longPressRotateSpreadEnabled) return
        _uiState.update { it.copy(seamlessDoublePage = enabled) }
        viewModelScope.launch {
            settingsStore.saveSeamlessDoublePage(enabled)
        }
    }

    fun onOrientationChanged(isLandscape: Boolean) {
        val previous = lastOrientationIsLandscape
        lastOrientationIsLandscape = isLandscape
        val state = _uiState.value
        if (state.longPressRotateSpreadEnabled) return
        if (!state.autoDoublePageOnLandscape) return

        if (previous == null || previous == isLandscape) {
            enforceAutoLayoutForCurrentOrientation(isLandscape)
            return
        }

        if (!previous && isLandscape) {
            autoSwitchToDoublePageForLandscape()
        } else if (previous && !isLandscape) {
            autoSwitchToSinglePageForPortrait()
        }
    }

    fun onReadingDirectionChange(direction: ReaderReadingDirection) {
        _uiState.update { it.copy(readingDirection = direction) }
        viewModelScope.launch {
            settingsStore.saveReadingDirection(direction)
        }
    }

    fun onLayoutChange(layout: ReaderDisplayLayout) {
        val state = _uiState.value
        if (state.autoDoublePageOnLandscape || state.longPressRotateSpreadEnabled) return
        val anchorPage = _uiState.value.currentSpread.firstOrNull()
        _uiState.update { it.copy(layout = layout) }
        rebuildSpreads(anchorPage = anchorPage, preferAnchorAsFirstPage = false)
        viewModelScope.launch {
            settingsStore.saveLayout(layout)
        }
    }

    fun onLeftTap() {
        if (_uiState.value.readingDirection == ReaderReadingDirection.RIGHT_TO_LEFT) {
            nextSpread()
        } else {
            previousSpread()
        }
    }

    fun onRightTap() {
        if (_uiState.value.readingDirection == ReaderReadingDirection.RIGHT_TO_LEFT) {
            previousSpread()
        } else {
            nextSpread()
        }
    }

    fun onCenterTap() {
        toggleControls()
    }

    private fun toggleControls() {
        _uiState.update { state ->
            val showControls = !state.showControls
            state.copy(
                showControls = showControls,
                showSettings = if (showControls) state.showSettings else false
            )
        }
    }

    private suspend fun loadPages() {
        lastSyncedPage = null
        progressSyncInFlight.clear()

        _uiState.update {
            it.copy(
                isLoadingPages = true,
                error = null,
                showControls = false,
                showSettings = false,
                longPressRotateSpreadActive = false,
                longPressRotateRestorePage = null,
                pageNumbers = emptyList(),
                spreads = emptyList(),
                currentSpreadIndex = 0,
                loadingPages = emptySet()
            )
        }

        val (pagesResult, progressResult) = coroutineScope {
            val pagesDeferred = async {
                repository.fetchBookPages(
                    session = session,
                    bookId = bookId
                )
            }
            val progressDeferred = async {
                repository.fetchBookReadProgressPage(
                    session = session,
                    bookId = bookId
                )
            }
            pagesDeferred.await() to progressDeferred.await()
        }

        pagesResult.onFailure { error ->
            _uiState.update {
                it.copy(
                    isLoadingPages = false,
                    error = error.message ?: "Failed to load pages."
                )
            }
            return
        }

        val pageNumbers = pagesResult.getOrDefault(emptyList())
        val anchorPage = resolveProgressAnchorPage(
            progressPage = progressResult.getOrNull(),
            pageNumbers = pageNumbers
        )

        _uiState.update {
            it.copy(
                isLoadingPages = false,
                pageNumbers = pageNumbers
            )
        }

        rebuildSpreads(anchorPage = anchorPage, preferAnchorAsFirstPage = false)
        lastSyncedPage = anchorPage
    }

    private fun rebuildSpreads(anchorPage: Int?, preferAnchorAsFirstPage: Boolean) {
        val state = _uiState.value
        val spreads = buildSpreadsForLayout(
            pages = state.pageNumbers,
            layout = state.layout,
            anchorPageAsFirst = if (preferAnchorAsFirstPage) anchorPage else null
        )
        val targetIndex = when {
            spreads.isEmpty() -> 0
            anchorPage == null -> 0
            preferAnchorAsFirstPage ->
                spreads.indexOfFirst { spread -> spread.firstOrNull() == anchorPage }
                    .takeIf { it >= 0 }
                    ?: spreads.indexOfFirst { spread -> anchorPage in spread }.coerceAtLeast(0)

            else -> spreads.indexOfFirst { spread -> anchorPage in spread }.coerceAtLeast(0)
        }
        _uiState.update {
            it.copy(
                spreads = spreads,
                currentSpreadIndex = targetIndex
            )
        }
        prefetchForSpread(targetIndex)
    }

    private fun autoSwitchToDoublePageForLandscape() {
        val state = _uiState.value
        if (!state.autoDoublePageOnLandscape) return

        val anchorPage = state.currentSpread.firstOrNull() ?: return
        _uiState.update {
            it.copy(
                layout = ReaderDisplayLayout.DOUBLE_PAGES_NO_COVER,
                showSettings = false,
                showControls = false
            )
        }
        rebuildSpreads(anchorPage = anchorPage, preferAnchorAsFirstPage = true)
    }

    private fun autoSwitchToSinglePageForPortrait() {
        val state = _uiState.value
        if (!state.autoDoublePageOnLandscape) return

        val anchorPage = state.currentSpread.firstOrNull() ?: return
        _uiState.update {
            it.copy(
                layout = ReaderDisplayLayout.SINGLE_PAGE,
                showSettings = false,
                showControls = false
            )
        }
        rebuildSpreads(anchorPage = anchorPage, preferAnchorAsFirstPage = false)
    }

    private fun enforceAutoLayoutForCurrentOrientation(isLandscape: Boolean) {
        val state = _uiState.value
        if (isLandscape && state.layout == ReaderDisplayLayout.SINGLE_PAGE) {
            autoSwitchToDoublePageForLandscape()
        } else if (!isLandscape && state.layout != ReaderDisplayLayout.SINGLE_PAGE) {
            autoSwitchToSinglePageForPortrait()
        }
    }

    private fun activateLongPressRotateSpread(spreadFirstPage: Int, restorePage: Int) {
        _uiState.update {
            it.copy(
                layout = ReaderDisplayLayout.DOUBLE_PAGES_NO_COVER,
                longPressRotateSpreadActive = true,
                longPressRotateRestorePage = restorePage,
                showSettings = false,
                showControls = false
            )
        }
        rebuildSpreads(anchorPage = spreadFirstPage, preferAnchorAsFirstPage = true)
    }

    private fun deactivateLongPressRotateSpread() {
        val restorePage = _uiState.value.longPressRotateRestorePage
            ?: _uiState.value.currentSpread.firstOrNull()
            ?: return
        _uiState.update {
            it.copy(
                layout = ReaderDisplayLayout.SINGLE_PAGE,
                longPressRotateSpreadActive = false,
                longPressRotateRestorePage = null,
                showSettings = false,
                showControls = false
            )
        }
        rebuildSpreads(anchorPage = restorePage, preferAnchorAsFirstPage = false)
    }

    private fun hasNextPage(anchorPage: Int, pages: List<Int>): Boolean {
        val index = pages.indexOf(anchorPage)
        if (index < 0) return false
        return index < pages.lastIndex
    }

    private fun previousPageOf(anchorPage: Int, pages: List<Int>): Int? {
        val index = pages.indexOf(anchorPage)
        if (index <= 0) return null
        return pages[index - 1]
    }

    private fun nextSpread() {
        val state = _uiState.value
        if (state.currentSpreadIndex >= state.spreads.lastIndex) return
        val newIndex = state.currentSpreadIndex + 1
        _uiState.update { current ->
            current.copy(
                currentSpreadIndex = newIndex,
                showSettings = false,
                showControls = false,
                longPressRotateRestorePage = if (current.longPressRotateSpreadActive) {
                    current.spreads.getOrNull(newIndex)?.firstOrNull() ?: current.longPressRotateRestorePage
                } else {
                    current.longPressRotateRestorePage
                }
            )
        }
        prefetchForSpread(newIndex)
        syncReadProgressForSpread(newIndex)
    }

    private fun previousSpread() {
        val state = _uiState.value
        if (state.currentSpreadIndex <= 0) return
        val newIndex = state.currentSpreadIndex - 1
        _uiState.update { current ->
            current.copy(
                currentSpreadIndex = newIndex,
                showSettings = false,
                showControls = false,
                longPressRotateRestorePage = if (current.longPressRotateSpreadActive) {
                    current.spreads.getOrNull(newIndex)?.firstOrNull() ?: current.longPressRotateRestorePage
                } else {
                    current.longPressRotateRestorePage
                }
            )
        }
        prefetchForSpread(newIndex)
        syncReadProgressForSpread(newIndex)
    }

    private fun prefetchForSpread(spreadIndex: Int) {
        if (!prefetchImages) return

        val spreads = _uiState.value.spreads
        if (spreads.isEmpty()) return

        val spreadRange = listOf(spreadIndex - 1, spreadIndex, spreadIndex + 1)
            .filter { it in spreads.indices }

        val retainPages = spreadRange.flatMap { spreads[it] }.toSet()
        pruneCache(retainPages)

        retainPages.forEach { pageNumber ->
            ensurePageLoaded(pageNumber)
        }
    }

    private fun syncReadProgressForSpread(spreadIndex: Int) {
        val targetPage = _uiState.value.spreads
            .getOrNull(spreadIndex)
            ?.maxOrNull()
            ?: return

        if (targetPage == lastSyncedPage) return
        if (!progressSyncInFlight.add(targetPage)) return
        lastSyncedPage = targetPage

        viewModelScope.launch {
            val result = repository.updateBookReadProgress(
                session = session,
                bookId = bookId,
                pageNumber = targetPage
            )
            if (result.isFailure && lastSyncedPage == targetPage) {
                // Allow retry on future page turns when this sync fails.
                lastSyncedPage = null
            }
            progressSyncInFlight.remove(targetPage)
        }
    }

    private fun ensurePageLoaded(pageNumber: Int) {
        if (bitmapCache.containsKey(pageNumber)) {
            syncBitmapState()
            return
        }
        if (loadingJobs[pageNumber]?.isActive == true) return

        _uiState.update { it.copy(loadingPages = it.loadingPages + pageNumber) }
        val job = viewModelScope.launch(Dispatchers.IO) {
            val bytesResult = repository.fetchBookPageImage(
                session = session,
                bookId = bookId,
                pageNumber = pageNumber
            )

            bytesResult.onFailure { error ->
                withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(
                            loadingPages = it.loadingPages - pageNumber,
                            error = error.message ?: "Failed to load page image."
                        )
                    }
                }
                return@launch
            }

            val bitmap = decodeBitmap(bytesResult.getOrNull())
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(loadingPages = it.loadingPages - pageNumber) }
                if (bitmap != null) {
                    bitmapCache[pageNumber] = bitmap
                    syncBitmapState()
                } else {
                    _uiState.update { it.copy(error = "Failed to decode page image.") }
                }
            }
        }
        loadingJobs[pageNumber] = job
    }

    private fun decodeBitmap(data: ByteArray?): Bitmap? {
        if (data == null || data.isEmpty()) return null
        val options = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeByteArray(data, 0, data.size, options)
    }

    private fun pruneCache(retainPages: Set<Int>) {
        val iterator = bitmapCache.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (entry.key !in retainPages) {
                entry.value.recycle()
                iterator.remove()
            }
        }
        syncBitmapState()
    }

    private fun syncBitmapState() {
        _uiState.update { it.copy(loadedBitmaps = bitmapCache.toMap()) }
    }

    override fun onCleared() {
        super.onCleared()
        loadingJobs.values.forEach { it.cancel() }
        bitmapCache.values.forEach { it.recycle() }
        bitmapCache.clear()
        progressSyncInFlight.clear()
    }
}

enum class ReaderLongPressZone {
    LEFT,
    CENTER,
    RIGHT
}

internal fun isNextPageZone(
    readingDirection: ReaderReadingDirection,
    zone: ReaderLongPressZone
): Boolean {
    return when (readingDirection) {
        ReaderReadingDirection.RIGHT_TO_LEFT -> zone == ReaderLongPressZone.LEFT
        ReaderReadingDirection.LEFT_TO_RIGHT -> zone == ReaderLongPressZone.RIGHT
    }
}

internal fun isPreviousPageZone(
    readingDirection: ReaderReadingDirection,
    zone: ReaderLongPressZone
): Boolean {
    return when (readingDirection) {
        ReaderReadingDirection.RIGHT_TO_LEFT -> zone == ReaderLongPressZone.RIGHT
        ReaderReadingDirection.LEFT_TO_RIGHT -> zone == ReaderLongPressZone.LEFT
    }
}

internal fun resolveProgressAnchorPage(
    progressPage: Int?,
    pageNumbers: List<Int>
): Int? {
    if (pageNumbers.isEmpty()) return null
    if (progressPage == null) return null
    if (progressPage in pageNumbers) return progressPage

    val nearestPrevious = pageNumbers
        .asSequence()
        .filter { it <= progressPage }
        .maxOrNull()
    return nearestPrevious ?: pageNumbers.first()
}

class ReaderViewModelFactory(
    private val context: Context,
    private val session: KomgaSession,
    private val bookId: String
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val repository = KomgaRepository()
        val settingsStore = ReaderSettingsStore(context.applicationContext)
        return ReaderViewModel(
            session = session,
            bookId = bookId,
            repository = repository,
            settingsStore = settingsStore
        ) as T
    }
}

internal fun buildSpreadsForLayout(
    pages: List<Int>,
    layout: ReaderDisplayLayout,
    anchorPageAsFirst: Int? = null
): List<List<Int>> {
    if (pages.isEmpty()) return emptyList()
    return when (layout) {
        ReaderDisplayLayout.SINGLE_PAGE -> pages.map { listOf(it) }
        ReaderDisplayLayout.DOUBLE_PAGES -> {
            val first = pages.first()
            val rest = pages.drop(1).chunked(2)
            listOf(listOf(first)) + rest
        }

        ReaderDisplayLayout.DOUBLE_PAGES_NO_COVER -> buildDoublePageSpreadsNoCover(
            pages = pages,
            anchorPageAsFirst = anchorPageAsFirst
        )
    }
}

internal fun buildDoublePageSpreadsNoCover(
    pages: List<Int>,
    anchorPageAsFirst: Int? = null
): List<List<Int>> {
    if (pages.isEmpty()) return emptyList()
    if (anchorPageAsFirst == null) return pages.chunked(2)

    val anchorIndex = pages.indexOf(anchorPageAsFirst)
    if (anchorIndex < 0) return pages.chunked(2)

    val before = pages.take(anchorIndex).chunked(2)
    val fromAnchor = pages.drop(anchorIndex).chunked(2)
    return before + fromAnchor
}
