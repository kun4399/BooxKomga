package io.github.booxkomga.feature.reader.ui

import android.app.Activity
import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import io.github.booxkomga.R
import io.github.booxkomga.core.data.BookItem
import io.github.booxkomga.core.data.KomgaSession
import io.github.booxkomga.core.data.SeriesItem
import io.github.booxkomga.feature.reader.ReaderDisplayLayout
import io.github.booxkomga.feature.reader.ReaderLongPressZone
import io.github.booxkomga.feature.reader.ReaderReadingDirection
import io.github.booxkomga.feature.reader.ReaderScaleMode
import io.github.booxkomga.feature.reader.ReaderViewModel
import io.github.booxkomga.feature.reader.ReaderViewModelFactory
import io.github.booxkomga.core.ui.common.InkActionButton
import io.github.booxkomga.core.ui.common.InkBooleanToggleRow
import io.github.booxkomga.core.ui.common.inklessCombinedClickable
import io.github.booxkomga.core.ui.theme.InkTokens
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun ReaderScreen(
    session: KomgaSession?,
    selectedSeries: SeriesItem?,
    selectedBook: BookItem?,
    readerSeriesBooks: List<BookItem>,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onOpenPreviousBook: () -> Unit,
    onOpenNextBook: () -> Unit
) {
    if (session == null || selectedBook == null) {
        ReaderEmptyScreen(
            onBack = onBack,
            onLogout = onLogout
        )
        return
    }

    val viewModel: ReaderViewModel = viewModel(
        key = "reader-${session.primaryBaseUrl}-${selectedBook.id}",
        factory = ReaderViewModelFactory(
            context = LocalContext.current,
            session = session,
            bookId = selectedBook.id
        )
    )
    val state by viewModel.uiState.collectAsState()
    val selectedBookIndex = indexOfReaderBook(
        books = readerSeriesBooks,
        selectedBookId = selectedBook.id
    )
    val canOpenPreviousBook = adjacentReaderBookOrNull(
        books = readerSeriesBooks,
        currentIndex = selectedBookIndex,
        step = -1
    ) != null
    val canOpenNextBook = adjacentReaderBookOrNull(
        books = readerSeriesBooks,
        currentIndex = selectedBookIndex,
        step = 1
    ) != null
    val currentPage = state.currentPageAnchor ?: state.pageNumbers.firstOrNull() ?: 1
    var sliderPreviewPage by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(state.currentSpreadIndex, state.showControls, state.showSettings) {
        if (!state.showControls || state.showSettings) {
            sliderPreviewPage = null
        }
    }
    val pagesForDisplay = if (state.readingDirection == ReaderReadingDirection.RIGHT_TO_LEFT) {
        state.currentSpread.reversed()
    } else {
        state.currentSpread
    }
    val orientation = LocalConfiguration.current.orientation
    val isLandscape = orientation == Configuration.ORIENTATION_LANDSCAPE
    LaunchedEffect(orientation, state.autoDoublePageOnLandscape) {
        viewModel.onOrientationChanged(
            isLandscape = isLandscape
        )
    }
    ReaderImmersiveEffect()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        when {
            state.isLoadingPages -> {
                Text(
                    text = stringResource(R.string.reader_loading_pages),
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            pagesForDisplay.isEmpty() -> {
                Text(
                    text = state.error ?: stringResource(R.string.reader_no_pages),
                    color = if (state.error != null) MaterialTheme.colorScheme.error else Color.Black,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            useSinglePageSpreadLayout(pagesForDisplay) -> {
                val pageNumber = pagesForDisplay.first()
                PagePane(
                    modifier = Modifier.fillMaxSize(),
                    pageNumber = pageNumber,
                    bitmap = state.loadedBitmaps[pageNumber]?.asImageBitmap(),
                    isLoading = pageNumber in state.loadingPages,
                    scaleMode = state.scaleMode
                )
            }

            (state.seamlessDoublePage || state.longPressRotateSpreadActive) && pagesForDisplay.size == 2 -> {
                val leftPageNumber = pagesForDisplay[0]
                val rightPageNumber = pagesForDisplay[1]
                JoinedDoublePagePane(
                    modifier = Modifier.fillMaxSize(),
                    leftPageNumber = leftPageNumber,
                    rightPageNumber = rightPageNumber,
                    leftBitmap = state.loadedBitmaps[leftPageNumber]?.asImageBitmap(),
                    rightBitmap = state.loadedBitmaps[rightPageNumber]?.asImageBitmap(),
                    leftLoading = leftPageNumber in state.loadingPages,
                    rightLoading = rightPageNumber in state.loadingPages,
                    fallbackScaleMode = state.scaleMode,
                    rotateClockwise = state.longPressRotateSpreadActive
                )
            }

            else -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    pagesForDisplay.take(2).forEach { pageNumber ->
                        PagePane(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            pageNumber = pageNumber,
                            bitmap = state.loadedBitmaps[pageNumber]?.asImageBitmap(),
                            isLoading = pageNumber in state.loadingPages,
                            scaleMode = state.scaleMode
                        )
                    }
                }
            }
        }

        if (state.longPressRotateSpreadActive) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .align(Alignment.Center)
            ) {
                Box(
                    modifier = Modifier
                        .weight(READER_SIDE_TAP_ZONE_WEIGHT)
                        .fillMaxWidth()
                        .inklessCombinedClickable(
                            onClick = viewModel::onLeftTap,
                            onLongClick = {
                                viewModel.onReaderAreaLongPress(
                                    isLandscape = isLandscape,
                                    zone = ReaderLongPressZone.LEFT
                                )
                            }
                        )
                )
                Box(
                    modifier = Modifier
                        .weight(READER_CENTER_TAP_ZONE_WEIGHT)
                        .fillMaxWidth()
                        .inklessCombinedClickable(
                            onClick = viewModel::onCenterTap,
                            onLongClick = {
                                viewModel.onReaderAreaLongPress(
                                    isLandscape = isLandscape,
                                    zone = ReaderLongPressZone.CENTER
                                )
                            }
                        )
                )
                Box(
                    modifier = Modifier
                        .weight(READER_SIDE_TAP_ZONE_WEIGHT)
                        .fillMaxWidth()
                        .inklessCombinedClickable(
                            onClick = viewModel::onRightTap,
                            onLongClick = {
                                viewModel.onReaderAreaLongPress(
                                    isLandscape = isLandscape,
                                    zone = ReaderLongPressZone.RIGHT
                                )
                            }
                        )
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .align(Alignment.Center)
            ) {
                Box(
                    modifier = Modifier
                        .weight(READER_SIDE_TAP_ZONE_WEIGHT)
                        .fillMaxHeight()
                        .inklessCombinedClickable(
                            onClick = viewModel::onLeftTap,
                            onLongClick = {
                                viewModel.onReaderAreaLongPress(
                                    isLandscape = isLandscape,
                                    zone = ReaderLongPressZone.LEFT
                                )
                            }
                        )
                )
                Box(
                    modifier = Modifier
                        .weight(READER_CENTER_TAP_ZONE_WEIGHT)
                        .fillMaxHeight()
                        .inklessCombinedClickable(
                            onClick = viewModel::onCenterTap,
                            onLongClick = {
                                viewModel.onReaderAreaLongPress(
                                    isLandscape = isLandscape,
                                    zone = ReaderLongPressZone.CENTER
                                )
                            }
                        )
                )
                Box(
                    modifier = Modifier
                        .weight(READER_SIDE_TAP_ZONE_WEIGHT)
                        .fillMaxHeight()
                        .inklessCombinedClickable(
                            onClick = viewModel::onRightTap,
                            onLongClick = {
                                viewModel.onReaderAreaLongPress(
                                    isLandscape = isLandscape,
                                    zone = ReaderLongPressZone.RIGHT
                                )
                            }
                        )
                )
            }
        }

        if (state.showControls) {
            val controlsContainerModifier = if (state.showSettings) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
            }
            Column(
                modifier = controlsContainerModifier.align(Alignment.TopCenter)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.White,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = InkTokens.scaled(12.dp),
                                vertical = InkTokens.scaled(8.dp)
                            ),
                        verticalArrangement = Arrangement.spacedBy(InkTokens.scaled(8.dp))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(InkTokens.scaled(8.dp)),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            InkActionButton(
                                text = stringResource(R.string.action_back),
                                onClick = onBack
                            )
                            Text(
                                text = selectedBook.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            InkActionButton(
                                text = stringResource(R.string.reader_settings),
                                onClick = viewModel::toggleSettings
                            )
                            InkActionButton(
                                text = stringResource(R.string.action_logout),
                                onClick = onLogout,
                                selected = true
                            )
                        }

                        Text(
                            text = buildInfoLabel(
                                selectedSeriesTitle = selectedSeries?.title,
                                spreadIndex = state.currentSpreadIndex + 1,
                                totalSpreads = state.spreads.size.coerceAtLeast(1)
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )

                        if (state.error != null) {
                            Text(
                                text = state.error.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                if (state.showSettings) {
                    ReaderSettingsPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = true),
                        direction = state.readingDirection,
                        layout = state.layout,
                        scaleMode = state.scaleMode,
                        autoDoublePageOnLandscape = state.autoDoublePageOnLandscape,
                        seamlessDoublePage = state.seamlessDoublePage,
                        longPressRotateSpreadEnabled = state.longPressRotateSpreadEnabled,
                        onDirectionChange = viewModel::onReadingDirectionChange,
                        onLayoutChange = viewModel::onLayoutChange,
                        onScaleModeChange = viewModel::onScaleModeChange,
                        onAutoDoublePageOnLandscapeChange = {
                            viewModel.onAutoDoublePageOnLandscapeChange(it, isLandscape)
                        },
                        onSeamlessDoublePageChange = viewModel::onSeamlessDoublePageChange,
                        onLongPressRotateSpreadChange = {
                            viewModel.onLongPressRotateSpreadChange(it, isLandscape)
                        },
                        onClose = viewModel::closeSettings
                    )
                }
            }
        }

        if (state.showControls && !state.showSettings) {
            ReaderBottomControls(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .testTag(READER_BOTTOM_BAR_TEST_TAG),
                readingDirection = state.readingDirection,
                canOpenPreviousBook = canOpenPreviousBook,
                canOpenNextBook = canOpenNextBook,
                pageNumbers = state.pageNumbers,
                currentPage = currentPage,
                previewPage = sliderPreviewPage,
                onPreviewPageChange = { sliderPreviewPage = it },
                onOpenPreviousBook = onOpenPreviousBook,
                onOpenNextBook = onOpenNextBook,
                onJumpToPage = { page ->
                    viewModel.jumpToPage(page)
                }
            )
        }
    }
}

@Composable
private fun ReaderBottomControls(
    modifier: Modifier = Modifier,
    readingDirection: ReaderReadingDirection,
    canOpenPreviousBook: Boolean,
    canOpenNextBook: Boolean,
    pageNumbers: List<Int>,
    currentPage: Int,
    previewPage: Int?,
    onPreviewPageChange: (Int?) -> Unit,
    onOpenPreviousBook: () -> Unit,
    onOpenNextBook: () -> Unit,
    onJumpToPage: (Int) -> Unit
) {
    val nextOnLeft = isNextBookActionOnLeft(readingDirection)
    val leftLabel = if (nextOnLeft) {
        stringResource(R.string.reader_next_book)
    } else {
        stringResource(R.string.reader_previous_book)
    }
    val rightLabel = if (nextOnLeft) {
        stringResource(R.string.reader_previous_book)
    } else {
        stringResource(R.string.reader_next_book)
    }
    val leftEnabled = if (nextOnLeft) canOpenNextBook else canOpenPreviousBook
    val rightEnabled = if (nextOnLeft) canOpenPreviousBook else canOpenNextBook
    val shownPage = previewPage ?: currentPage
    val hasPages = pageNumbers.isNotEmpty()
    val controlRowHeight = InkTokens.scaled(74.dp).coerceAtLeast(68.dp)

    Surface(
        modifier = modifier,
        color = Color.White,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(controlRowHeight)
                .padding(
                    horizontal = InkTokens.scaled(12.dp),
                    vertical = InkTokens.scaled(8.dp)
                ),
            horizontalArrangement = Arrangement.spacedBy(InkTokens.scaled(8.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InkActionButton(
                text = leftLabel,
                onClick = if (nextOnLeft) onOpenNextBook else onOpenPreviousBook,
                modifier = Modifier
                    .weight(0.26f)
                    .fillMaxHeight()
                    .testTag(READER_LEFT_BOOK_ACTION_TEST_TAG),
                enabled = leftEnabled
            )

            Column(
                modifier = Modifier
                    .weight(0.48f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(InkTokens.scaled(4.dp), Alignment.CenterVertically)
            ) {
                Text(
                    text = if (hasPages) {
                        stringResource(
                            R.string.reader_page_slider_label,
                            shownPage,
                            pageNumbers.size
                        )
                    } else {
                        stringResource(R.string.reader_page_slider_unavailable)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                ReaderPageSlider(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .testTag(READER_PAGE_SLIDER_TEST_TAG),
                    readingDirection = readingDirection,
                    pageNumbers = pageNumbers,
                    currentPage = currentPage,
                    previewPage = previewPage,
                    onPreviewPageChange = onPreviewPageChange,
                    onPageSelected = onJumpToPage
                )
            }

            InkActionButton(
                text = rightLabel,
                onClick = if (nextOnLeft) onOpenPreviousBook else onOpenNextBook,
                modifier = Modifier
                    .weight(0.26f)
                    .fillMaxHeight()
                    .testTag(READER_RIGHT_BOOK_ACTION_TEST_TAG),
                enabled = rightEnabled
            )
        }
    }
}

@Composable
private fun ReaderPageSlider(
    modifier: Modifier = Modifier,
    readingDirection: ReaderReadingDirection,
    pageNumbers: List<Int>,
    currentPage: Int,
    previewPage: Int?,
    onPreviewPageChange: (Int?) -> Unit,
    onPageSelected: (Int) -> Unit
) {
    var trackSize by remember { mutableStateOf(IntSize.Zero) }
    val previewState by rememberUpdatedState(previewPage)
    val currentPageState by rememberUpdatedState(currentPage)
    val pageNumbersState by rememberUpdatedState(pageNumbers)
    val borderWidthPx = with(LocalDensity.current) { InkTokens.normalBorderWidth.toPx() }
    val activePage = previewPage ?: currentPage
    val sliderFraction = sliderFractionForPage(
        readingDirection = readingDirection,
        pageNumbers = pageNumbers,
        pageNumber = activePage
    )

    Box(
        modifier = modifier
            .background(Color.White)
            .pointerInput(pageNumbers, trackSize) {
                if (pageNumbers.size <= 1) return@pointerInput
                detectDragGestures(
                    onDragStart = { offset ->
                        if (trackSize.width <= 0) return@detectDragGestures
                        onPreviewPageChange(
                            pageNumberForSliderPosition(
                                readingDirection = readingDirection,
                                pageNumbers = pageNumbersState,
                                positionX = offset.x,
                                trackWidthPx = trackSize.width.toFloat()
                            )
                        )
                    },
                    onDrag = { change, _ ->
                        if (trackSize.width <= 0) return@detectDragGestures
                        onPreviewPageChange(
                            pageNumberForSliderPosition(
                                readingDirection = readingDirection,
                                pageNumbers = pageNumbersState,
                                positionX = change.position.x,
                                trackWidthPx = trackSize.width.toFloat()
                            )
                        )
                    },
                    onDragCancel = {
                        onPreviewPageChange(null)
                    },
                    onDragEnd = {
                        onPageSelected(previewState ?: currentPageState)
                        onPreviewPageChange(null)
                    }
                )
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { trackSize = it }
        ) {
            drawRect(color = Color.White)
            drawRect(
                color = Color.Black,
                style = Stroke(width = borderWidthPx)
            )
            val centerY = size.height / 2f
            val thumbRadiusPx = (size.height / 2f - borderWidthPx).coerceAtLeast(1f)
            val trackStartX = thumbRadiusPx
            val trackEndX = (size.width - thumbRadiusPx).coerceAtLeast(trackStartX)
            val thumbCenterX = if (trackEndX <= trackStartX) {
                trackStartX
            } else {
                trackStartX + ((trackEndX - trackStartX) * sliderFraction)
            }
            drawLine(
                color = Color.Black,
                start = Offset(trackStartX, centerY),
                end = Offset(trackEndX, centerY),
                strokeWidth = borderWidthPx
            )
            drawCircle(
                color = Color.Black,
                radius = thumbRadiusPx.coerceAtLeast(1f),
                center = Offset(thumbCenterX, centerY)
            )
        }
    }
}

@Composable
private fun PagePane(
    modifier: Modifier,
    pageNumber: Int,
    bitmap: androidx.compose.ui.graphics.ImageBitmap?,
    isLoading: Boolean,
    scaleMode: ReaderScaleMode
) {
    Box(
        modifier = modifier.background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        when {
            bitmap != null -> Image(
                bitmap = bitmap,
                contentDescription = stringResource(R.string.reader_page_content_description, pageNumber),
                contentScale = contentScaleForMode(scaleMode),
                modifier = Modifier.fillMaxSize()
            )

            isLoading -> Text(stringResource(R.string.reader_loading_page, pageNumber))
            else -> Text(stringResource(R.string.reader_page_label, pageNumber))
        }
    }
}

@Composable
private fun ReaderSettingsPanel(
    modifier: Modifier = Modifier,
    direction: ReaderReadingDirection,
    layout: ReaderDisplayLayout,
    scaleMode: ReaderScaleMode,
    autoDoublePageOnLandscape: Boolean,
    seamlessDoublePage: Boolean,
    longPressRotateSpreadEnabled: Boolean,
    onDirectionChange: (ReaderReadingDirection) -> Unit,
    onLayoutChange: (ReaderDisplayLayout) -> Unit,
    onScaleModeChange: (ReaderScaleMode) -> Unit,
    onAutoDoublePageOnLandscapeChange: (Boolean) -> Unit,
    onSeamlessDoublePageChange: (Boolean) -> Unit,
    onLongPressRotateSpreadChange: (Boolean) -> Unit,
    onClose: () -> Unit
) {
    val scrollState = rememberScrollState()
    Surface(
        modifier = modifier,
        color = Color.White,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(InkTokens.scaled(10.dp)),
            verticalArrangement = Arrangement.spacedBy(InkTokens.scaled(8.dp))
        ) {
            Text(stringResource(R.string.reader_direction_title), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(InkTokens.scaled(8.dp))) {
                DirectionButton(
                    selected = direction == ReaderReadingDirection.RIGHT_TO_LEFT,
                    text = stringResource(R.string.reader_direction_rtl),
                    onClick = { onDirectionChange(ReaderReadingDirection.RIGHT_TO_LEFT) }
                )
                DirectionButton(
                    selected = direction == ReaderReadingDirection.LEFT_TO_RIGHT,
                    text = stringResource(R.string.reader_direction_ltr),
                    onClick = { onDirectionChange(ReaderReadingDirection.LEFT_TO_RIGHT) }
                )
            }

            Text(stringResource(R.string.reader_scale_mode_title), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(InkTokens.scaled(8.dp))) {
                DirectionButton(
                    selected = scaleMode == ReaderScaleMode.FIT_INSIDE,
                    text = stringResource(R.string.reader_scale_fit_inside),
                    onClick = { onScaleModeChange(ReaderScaleMode.FIT_INSIDE) }
                )
                DirectionButton(
                    selected = scaleMode == ReaderScaleMode.FILL_WIDTH,
                    text = stringResource(R.string.reader_scale_fill_width),
                    onClick = { onScaleModeChange(ReaderScaleMode.FILL_WIDTH) }
                )
                DirectionButton(
                    selected = scaleMode == ReaderScaleMode.FILL_HEIGHT,
                    text = stringResource(R.string.reader_scale_fill_height),
                    onClick = { onScaleModeChange(ReaderScaleMode.FILL_HEIGHT) }
                )
            }

            Text(stringResource(R.string.reader_layout_title), style = MaterialTheme.typography.titleMedium)
            val lockLayoutSelection = autoDoublePageOnLandscape || longPressRotateSpreadEnabled
            Row(horizontalArrangement = Arrangement.spacedBy(InkTokens.scaled(8.dp))) {
                DirectionButton(
                    selected = layout == ReaderDisplayLayout.SINGLE_PAGE,
                    text = stringResource(R.string.reader_layout_single),
                    onClick = { onLayoutChange(ReaderDisplayLayout.SINGLE_PAGE) },
                    enabled = !lockLayoutSelection
                )
                DirectionButton(
                    selected = layout == ReaderDisplayLayout.DOUBLE_PAGES,
                    text = stringResource(R.string.reader_layout_double_cover_single),
                    onClick = { onLayoutChange(ReaderDisplayLayout.DOUBLE_PAGES) },
                    enabled = !lockLayoutSelection
                )
                DirectionButton(
                    selected = layout == ReaderDisplayLayout.DOUBLE_PAGES_NO_COVER,
                    text = stringResource(R.string.reader_layout_double),
                    onClick = { onLayoutChange(ReaderDisplayLayout.DOUBLE_PAGES_NO_COVER) },
                    enabled = !lockLayoutSelection
                )
            }

            InkBooleanToggleRow(
                label = stringResource(R.string.reader_auto_double_landscape),
                checked = autoDoublePageOnLandscape,
                onCheckedChange = onAutoDoublePageOnLandscapeChange
            )

            InkBooleanToggleRow(
                label = stringResource(R.string.reader_long_press_rotate_spread),
                checked = longPressRotateSpreadEnabled,
                onCheckedChange = onLongPressRotateSpreadChange
            )

            InkBooleanToggleRow(
                label = stringResource(R.string.reader_seamless_double_page),
                checked = seamlessDoublePage,
                onCheckedChange = onSeamlessDoublePageChange,
                enabled = !longPressRotateSpreadEnabled
            )
            InkActionButton(
                text = stringResource(R.string.action_close),
                onClick = onClose
            )
        }
    }
}

@Composable
private fun JoinedDoublePagePane(
    modifier: Modifier,
    leftPageNumber: Int,
    rightPageNumber: Int,
    leftBitmap: ImageBitmap?,
    rightBitmap: ImageBitmap?,
    leftLoading: Boolean,
    rightLoading: Boolean,
    fallbackScaleMode: ReaderScaleMode,
    rotateClockwise: Boolean
) {
    if (leftBitmap != null && rightBitmap != null) {
        Canvas(modifier = modifier.background(Color.White)) {
            val placement = calculateJoinedSpreadPlacement(
                areaWidthPx = size.width,
                areaHeightPx = size.height,
                leftWidthPx = leftBitmap.width.toFloat(),
                leftHeightPx = leftBitmap.height.toFloat(),
                rightWidthPx = rightBitmap.width.toFloat(),
                rightHeightPx = rightBitmap.height.toFloat(),
                rotateClockwise = rotateClockwise
            )
            if (rotateClockwise) {
                rotate(degrees = 90f, pivot = center) {
                    drawJoinedSpreadImages(leftBitmap, rightBitmap, placement)
                }
            } else {
                drawJoinedSpreadImages(leftBitmap, rightBitmap, placement)
            }
        }
        return
    }

    Row(modifier = modifier) {
        PagePane(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            pageNumber = leftPageNumber,
            bitmap = leftBitmap,
            isLoading = leftLoading,
            scaleMode = fallbackScaleMode
        )
        PagePane(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            pageNumber = rightPageNumber,
            bitmap = rightBitmap,
            isLoading = rightLoading,
            scaleMode = fallbackScaleMode
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawJoinedSpreadImages(
    leftBitmap: ImageBitmap,
    rightBitmap: ImageBitmap,
    placement: JoinedSpreadPlacement
) {
    drawImage(
        image = leftBitmap,
        srcOffset = IntOffset.Zero,
        srcSize = IntSize(leftBitmap.width, leftBitmap.height),
        dstOffset = IntOffset(
            placement.leftX.roundToInt(),
            placement.leftY.roundToInt()
        ),
        dstSize = IntSize(
            placement.leftWidth.roundToInt().coerceAtLeast(1),
            placement.leftHeight.roundToInt().coerceAtLeast(1)
        )
    )
    drawImage(
        image = rightBitmap,
        srcOffset = IntOffset.Zero,
        srcSize = IntSize(rightBitmap.width, rightBitmap.height),
        dstOffset = IntOffset(
            placement.rightX.roundToInt(),
            placement.rightY.roundToInt()
        ),
        dstSize = IntSize(
            placement.rightWidth.roundToInt().coerceAtLeast(1),
            placement.rightHeight.roundToInt().coerceAtLeast(1)
        )
    )
}

@Composable
private fun ReaderImmersiveEffect() {
    val view = LocalView.current
    DisposableEffect(view) {
        if (view.isInEditMode) {
            onDispose { }
        } else {
            val window = (view.context as? Activity)?.window
            if (window == null) {
                onDispose { }
            } else {
                val controller = WindowInsetsControllerCompat(window, view)
                WindowCompat.setDecorFitsSystemWindows(window, false)
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())

                onDispose {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                    WindowCompat.setDecorFitsSystemWindows(window, true)
                }
            }
        }
    }
}

internal fun contentScaleForMode(mode: ReaderScaleMode): ContentScale {
    return when (mode) {
        ReaderScaleMode.FIT_INSIDE -> ContentScale.Fit
        ReaderScaleMode.FILL_WIDTH -> ContentScale.FillWidth
        ReaderScaleMode.FILL_HEIGHT -> ContentScale.FillHeight
    }
}

internal fun useSinglePageSpreadLayout(pagesForDisplay: List<Int>): Boolean {
    return pagesForDisplay.size <= 1
}

private fun indexOfReaderBook(
    books: List<BookItem>,
    selectedBookId: String?
): Int {
    if (selectedBookId == null) return -1
    return books.indexOfFirst { it.id == selectedBookId }
}

private fun adjacentReaderBookOrNull(
    books: List<BookItem>,
    currentIndex: Int,
    step: Int
): BookItem? {
    if (currentIndex !in books.indices) return null
    val targetIndex = currentIndex + step
    if (targetIndex !in books.indices) return null
    return books[targetIndex]
}

internal const val READER_SIDE_TAP_ZONE_WEIGHT: Float = 0.35f
internal const val READER_CENTER_TAP_ZONE_WEIGHT: Float = 0.30f
internal const val READER_BOTTOM_BAR_TEST_TAG: String = "reader_bottom_bar"
internal const val READER_PAGE_SLIDER_TEST_TAG: String = "reader_page_slider"
internal const val READER_LEFT_BOOK_ACTION_TEST_TAG: String = "reader_left_book_action"
internal const val READER_RIGHT_BOOK_ACTION_TEST_TAG: String = "reader_right_book_action"

internal fun isNextBookActionOnLeft(readingDirection: ReaderReadingDirection): Boolean {
    return readingDirection == ReaderReadingDirection.RIGHT_TO_LEFT
}

internal fun sliderFractionForPage(
    readingDirection: ReaderReadingDirection,
    pageNumbers: List<Int>,
    pageNumber: Int
): Float {
    if (pageNumbers.size <= 1) return 0f
    val index = indexForPageNumber(
        pageNumbers = pageNumbers,
        pageNumber = pageNumber
    )
    val naturalFraction = (index.toFloat() / pageNumbers.lastIndex.toFloat()).coerceIn(0f, 1f)
    return if (readingDirection == ReaderReadingDirection.RIGHT_TO_LEFT) {
        1f - naturalFraction
    } else {
        naturalFraction
    }
}

internal fun pageNumberForSliderPosition(
    readingDirection: ReaderReadingDirection,
    pageNumbers: List<Int>,
    positionX: Float,
    trackWidthPx: Float
): Int {
    if (pageNumbers.isEmpty()) return 1
    if (pageNumbers.size == 1 || trackWidthPx <= 0f) return pageNumbers.first()
    val positionFraction = (positionX / trackWidthPx).coerceIn(0f, 1f)
    val naturalFraction = if (readingDirection == ReaderReadingDirection.RIGHT_TO_LEFT) {
        1f - positionFraction
    } else {
        positionFraction
    }
    val index = (naturalFraction * pageNumbers.lastIndex.toFloat()).roundToInt().coerceIn(0, pageNumbers.lastIndex)
    return pageNumbers[index]
}

private fun indexForPageNumber(
    pageNumbers: List<Int>,
    pageNumber: Int
): Int {
    if (pageNumbers.isEmpty()) return 0
    val exactIndex = pageNumbers.indexOf(pageNumber)
    if (exactIndex >= 0) return exactIndex

    val nearestPrevious = pageNumbers.indexOfLast { it <= pageNumber }
    if (nearestPrevious >= 0) return nearestPrevious
    return 0
}

internal data class JoinedSpreadPlacement(
    val leftX: Float,
    val leftY: Float,
    val leftWidth: Float,
    val leftHeight: Float,
    val rightX: Float,
    val rightY: Float,
    val rightWidth: Float,
    val rightHeight: Float
)

internal fun calculateJoinedSpreadPlacement(
    areaWidthPx: Float,
    areaHeightPx: Float,
    leftWidthPx: Float,
    leftHeightPx: Float,
    rightWidthPx: Float,
    rightHeightPx: Float,
    rotateClockwise: Boolean = false
): JoinedSpreadPlacement {
    val totalSourceWidth = (leftWidthPx + rightWidthPx).coerceAtLeast(1f)
    val sourceMaxHeight = max(leftHeightPx, rightHeightPx).coerceAtLeast(1f)
    val scale = if (rotateClockwise) {
        min(areaWidthPx / sourceMaxHeight, areaHeightPx / totalSourceWidth).coerceAtLeast(0f)
    } else {
        min(areaWidthPx / totalSourceWidth, areaHeightPx / sourceMaxHeight).coerceAtLeast(0f)
    }

    val leftDrawWidth = leftWidthPx * scale
    val leftDrawHeight = leftHeightPx * scale
    val rightDrawWidth = rightWidthPx * scale
    val rightDrawHeight = rightHeightPx * scale

    val totalDrawWidth = leftDrawWidth + rightDrawWidth
    val startX = (areaWidthPx - totalDrawWidth) / 2f

    val leftY = (areaHeightPx - leftDrawHeight) / 2f
    val rightY = (areaHeightPx - rightDrawHeight) / 2f

    return JoinedSpreadPlacement(
        leftX = startX,
        leftY = leftY,
        leftWidth = leftDrawWidth,
        leftHeight = leftDrawHeight,
        rightX = startX + leftDrawWidth,
        rightY = rightY,
        rightWidth = rightDrawWidth,
        rightHeight = rightDrawHeight
    )
}

@Composable
private fun buildInfoLabel(
    selectedSeriesTitle: String?,
    spreadIndex: Int,
    totalSpreads: Int
): String {
    val series = selectedSeriesTitle ?: "-"
    return stringResource(R.string.reader_info_label, series, spreadIndex, totalSpreads)
}

@Composable
private fun DirectionButton(
    selected: Boolean,
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    InkActionButton(
        text = text,
        onClick = onClick,
        selected = selected,
        enabled = enabled
    )
}

@Composable
private fun ReaderEmptyScreen(
    onBack: () -> Unit,
    onLogout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(InkTokens.scaled(16.dp)),
        verticalArrangement = Arrangement.spacedBy(InkTokens.scaled(10.dp))
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(InkTokens.scaled(8.dp))) {
            InkActionButton(
                text = stringResource(R.string.action_back),
                onClick = onBack
            )
            InkActionButton(
                text = stringResource(R.string.action_logout),
                onClick = onLogout,
                selected = true
            )
        }
        Text(stringResource(R.string.reader_no_book_selected))
    }
}
