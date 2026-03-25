package io.github.booxkomga.core.ui.common

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.MaterialTheme
import io.github.booxkomga.core.ui.theme.InkTokens

data class PagedListState(
    val currentPage: Int,
    val totalPages: Int,
    val pageSize: Int
)

data class PageTurnConfig(
    val rowHeightDp: Dp = InkTokens.defaultRowHeight,
    val rowSpacingDp: Dp = InkTokens.defaultRowSpacing,
    val dragThresholdDp: Dp = InkTokens.defaultDragThreshold,
    val minRowHeightDp: Dp = InkTokens.defaultMinInteractiveSize,
    val rowsPerPage: Int? = null,
    val fillRemainingRows: Boolean = false,
    val listToProgressSpacingDp: Dp = 6.dp
)

internal data class VisibleSlice(
    val start: Int,
    val endExclusive: Int
)

internal fun calculatePageSize(
    availableHeightPx: Float,
    rowHeightPx: Float,
    rowSpacingPx: Float
): Int {
    val cellHeight = (rowHeightPx + rowSpacingPx).coerceAtLeast(1f)
    return kotlin.math.floor(availableHeightPx / cellHeight).toInt().coerceAtLeast(1)
}

internal fun calculateDynamicRowHeightPx(
    availableHeightPx: Float,
    rowSpacingPx: Float,
    rowsPerPage: Int
): Float {
    val safeRows = rowsPerPage.coerceAtLeast(1)
    val totalSpacing = rowSpacingPx * (safeRows - 1)
    return ((availableHeightPx - totalSpacing) / safeRows.toFloat()).coerceAtLeast(1f)
}

internal fun calculateMaxRowsForMinRowHeight(
    availableHeightPx: Float,
    rowSpacingPx: Float,
    minRowHeightPx: Float
): Int {
    val safeMinRowHeightPx = minRowHeightPx.coerceAtLeast(1f)
    val safeRowSpacingPx = rowSpacingPx.coerceAtLeast(0f)
    val cellHeight = safeMinRowHeightPx + safeRowSpacingPx
    return kotlin.math.floor((availableHeightPx + safeRowSpacingPx) / cellHeight)
        .toInt()
        .coerceAtLeast(1)
}

internal fun calculateEffectiveRowsPerPage(
    requestedRowsPerPage: Int,
    availableHeightPx: Float,
    rowSpacingPx: Float,
    minRowHeightPx: Float
): Int {
    val safeRequestedRows = requestedRowsPerPage.coerceAtLeast(1)
    val maxRows = calculateMaxRowsForMinRowHeight(
        availableHeightPx = availableHeightPx,
        rowSpacingPx = rowSpacingPx,
        minRowHeightPx = minRowHeightPx
    )
    return safeRequestedRows.coerceAtMost(maxRows)
}

internal fun calculateTotalPages(totalItems: Int, pageSize: Int): Int {
    if (totalItems <= 0) return 0
    val safePageSize = pageSize.coerceAtLeast(1)
    return (totalItems + safePageSize - 1) / safePageSize
}

internal fun clampPage(page: Int, totalPages: Int): Int {
    if (totalPages <= 0) return 0
    return page.coerceIn(0, totalPages - 1)
}

internal fun calculateVisibleSlice(
    currentPage: Int,
    pageSize: Int,
    totalItems: Int
): VisibleSlice? {
    if (totalItems <= 0) return null
    val safePageSize = pageSize.coerceAtLeast(1)
    val maxPage = calculateTotalPages(totalItems, safePageSize) - 1
    val page = currentPage.coerceIn(0, maxPage)
    val start = page * safePageSize
    val endExclusive = (start + safePageSize).coerceAtMost(totalItems)
    return VisibleSlice(start = start, endExclusive = endExclusive)
}

internal fun calculatePlaceholderCount(
    visibleItemsCount: Int,
    pageSize: Int,
    fillRemainingRows: Boolean
): Int {
    if (!fillRemainingRows) return 0
    if (visibleItemsCount <= 0) return 0
    return (pageSize.coerceAtLeast(1) - visibleItemsCount).coerceAtLeast(0)
}

@Composable
fun <T> PagedVerticalList(
    items: List<T>,
    resetKey: Any?,
    modifier: Modifier = Modifier,
    config: PageTurnConfig = PageTurnConfig(),
    testTag: String? = null,
    onStateChange: ((PagedListState) -> Unit)? = null,
    itemContent: @Composable (item: T) -> Unit
) {
    val density = LocalDensity.current
    var currentPage by rememberSaveable(resetKey) { mutableIntStateOf(0) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val availableHeightPx = with(density) { maxHeight.toPx() }
        val minRowHeightPx = with(density) { config.minRowHeightDp.toPx() }
        val defaultRowHeightPx = with(density) {
            config.rowHeightDp.toPx().coerceAtLeast(minRowHeightPx)
        }
        val rowSpacingPx = with(density) { config.rowSpacingDp.toPx() }
        val dragThresholdPx = with(density) { config.dragThresholdDp.toPx() }
        val configuredRowsPerPage = config.rowsPerPage?.coerceAtLeast(1)
        val effectiveRowsPerPage = remember(
            configuredRowsPerPage,
            availableHeightPx,
            rowSpacingPx,
            minRowHeightPx
        ) {
            configuredRowsPerPage?.let {
                calculateEffectiveRowsPerPage(
                    requestedRowsPerPage = it,
                    availableHeightPx = availableHeightPx,
                    rowSpacingPx = rowSpacingPx,
                    minRowHeightPx = minRowHeightPx
                )
            }
        }

        val pageSize = remember(
            availableHeightPx,
            defaultRowHeightPx,
            rowSpacingPx,
            effectiveRowsPerPage
        ) {
            effectiveRowsPerPage ?: calculatePageSize(
                availableHeightPx = availableHeightPx,
                rowHeightPx = defaultRowHeightPx,
                rowSpacingPx = rowSpacingPx
            )
        }
        val rowHeightPx = remember(
            availableHeightPx,
            defaultRowHeightPx,
            rowSpacingPx,
            effectiveRowsPerPage,
            pageSize,
            minRowHeightPx
        ) {
            if (effectiveRowsPerPage != null) {
                calculateDynamicRowHeightPx(
                    availableHeightPx = availableHeightPx,
                    rowSpacingPx = rowSpacingPx,
                    rowsPerPage = pageSize
                ).coerceAtLeast(minRowHeightPx)
            } else {
                defaultRowHeightPx
            }
        }
        val rowHeightDp = with(density) { rowHeightPx.toDp() }
        val totalPages = calculateTotalPages(items.size, pageSize)

        LaunchedEffect(totalPages) {
            currentPage = clampPage(currentPage, totalPages)
        }

        val visibleSlice = remember(items, currentPage, pageSize) {
            calculateVisibleSlice(
                currentPage = currentPage,
                pageSize = pageSize,
                totalItems = items.size
            )
        }

        val currentListState = remember(currentPage, totalPages, pageSize) {
            PagedListState(
                currentPage = (currentPage + 1).coerceAtLeast(1),
                totalPages = totalPages.coerceAtLeast(1),
                pageSize = pageSize
            )
        }

        LaunchedEffect(currentListState) {
            onStateChange?.invoke(currentListState)
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(config.listToProgressSpacingDp)
        ) {
            var listModifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .pointerInput(totalPages, currentPage, dragThresholdPx, resetKey) {
                    var totalDrag = 0f
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            totalDrag += dragAmount
                        },
                        onDragCancel = {
                            totalDrag = 0f
                        },
                        onDragEnd = {
                            val nextPage = when {
                                totalDrag <= -dragThresholdPx -> currentPage + 1
                                totalDrag >= dragThresholdPx -> currentPage - 1
                                else -> currentPage
                            }
                            currentPage = clampPage(nextPage, totalPages)
                            totalDrag = 0f
                        }
                    )
                }

            if (!testTag.isNullOrBlank()) {
                listModifier = listModifier.testTag(testTag)
            }

            Column(
                modifier = listModifier,
                verticalArrangement = Arrangement.spacedBy(config.rowSpacingDp)
            ) {
                val displayItems = if (visibleSlice == null) {
                    emptyList()
                } else {
                    items.subList(visibleSlice.start, visibleSlice.endExclusive)
                }

                displayItems.forEach { item ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(rowHeightDp)
                    ) {
                        itemContent(item)
                    }
                }

                repeat(
                    calculatePlaceholderCount(
                        visibleItemsCount = displayItems.size,
                        pageSize = pageSize,
                        fillRemainingRows = config.fillRemainingRows
                    )
                ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(rowHeightDp)
                        )
                }
            }

            SidePageProgressBar(
                currentPageZeroBased = currentPage,
                totalPages = totalPages,
                modifier = Modifier
                    .fillMaxHeight()
                    .width(InkTokens.scaled(4.dp))
                    .then(if (!testTag.isNullOrBlank()) Modifier.testTag("${testTag}_progress") else Modifier)
            )
        }
    }
}

@Composable
private fun SidePageProgressBar(
    currentPageZeroBased: Int,
    totalPages: Int,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.background(MaterialTheme.colorScheme.outline)
    ) {
        val safeTotalPages = totalPages.coerceAtLeast(1)
        val thumbHeightFraction = (1f / safeTotalPages.toFloat()).coerceIn(0.08f, 1f)
        val maxOffsetFraction = (1f - thumbHeightFraction).coerceAtLeast(0f)
        val progressFraction = if (safeTotalPages <= 1) {
            0f
        } else {
            currentPageZeroBased
                .coerceIn(0, safeTotalPages - 1)
                .toFloat() / (safeTotalPages - 1).toFloat()
        }
        val offsetY = maxHeight * (maxOffsetFraction * progressFraction)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(maxHeight * thumbHeightFraction)
                .offset(y = offsetY)
                .background(MaterialTheme.colorScheme.onSurface)
        )
    }
}
