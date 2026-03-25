package io.github.booxkomga.feature.reader.ui

import android.app.Activity
import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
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
import io.github.booxkomga.core.ui.common.inklessCombinedClickable
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun ReaderScreen(
    session: KomgaSession?,
    selectedSeries: SeriesItem?,
    selectedBook: BookItem?,
    onBack: () -> Unit,
    onLogout: () -> Unit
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
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(stringResource(R.string.reader_direction_title), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.reader_auto_double_landscape))
                Switch(
                    checked = autoDoublePageOnLandscape,
                    onCheckedChange = onAutoDoublePageOnLandscapeChange
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.reader_long_press_rotate_spread))
                Switch(
                    checked = longPressRotateSpreadEnabled,
                    onCheckedChange = onLongPressRotateSpreadChange
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.reader_seamless_double_page))
                Switch(
                    checked = seamlessDoublePage,
                    onCheckedChange = onSeamlessDoublePageChange,
                    enabled = !longPressRotateSpreadEnabled
                )
            }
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

internal const val READER_SIDE_TAP_ZONE_WEIGHT: Float = 0.35f
internal const val READER_CENTER_TAP_ZONE_WEIGHT: Float = 0.30f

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
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
