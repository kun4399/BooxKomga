package io.github.booxkomga.core.ui.common

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.booxkomga.core.data.SessionStore
import io.github.booxkomga.core.ui.theme.InkTokens

fun rowsPerPageListConfig(
    rowsPerPage: Int,
    rowHeightDp: Dp = InkTokens.defaultRowHeight,
    dragThresholdDp: Dp = InkTokens.defaultDragThreshold
): PageTurnConfig {
    return PageTurnConfig(
        rowHeightDp = rowHeightDp,
        rowSpacingDp = 0.dp,
        dragThresholdDp = dragThresholdDp,
        rowsPerPage = SessionStore.clampSeriesRowsPerPage(rowsPerPage),
        fillRemainingRows = true,
        listToProgressSpacingDp = 0.dp
    )
}

fun searchListConfig(
    rowHeightDp: Dp,
    rowSpacingDp: Dp = InkTokens.defaultRowSpacing,
    dragThresholdDp: Dp = InkTokens.defaultDragThreshold
): PageTurnConfig {
    return PageTurnConfig(
        rowHeightDp = rowHeightDp,
        rowSpacingDp = rowSpacingDp,
        dragThresholdDp = dragThresholdDp
    )
}
