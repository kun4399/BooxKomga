package io.github.booxkomga.core.ui.common

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.booxkomga.core.data.SessionStore
import io.github.booxkomga.core.ui.theme.InkTokens

fun rowsPerPageListConfig(rowsPerPage: Int): PageTurnConfig {
    return PageTurnConfig(
        rowHeightDp = InkTokens.rowHeight,
        rowSpacingDp = 0.dp,
        dragThresholdDp = InkTokens.dragThreshold,
        rowsPerPage = SessionStore.clampSeriesRowsPerPage(rowsPerPage),
        fillRemainingRows = true,
        listToProgressSpacingDp = 0.dp
    )
}

fun searchListConfig(rowHeightDp: Dp): PageTurnConfig {
    return PageTurnConfig(
        rowHeightDp = rowHeightDp,
        rowSpacingDp = InkTokens.rowSpacing,
        dragThresholdDp = InkTokens.dragThreshold
    )
}
