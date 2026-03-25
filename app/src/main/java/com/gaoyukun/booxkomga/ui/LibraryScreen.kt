package com.gaoyukun.booxkomga.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gaoyukun.booxkomga.R
import com.gaoyukun.booxkomga.data.LibraryItem
import com.gaoyukun.booxkomga.data.SeriesItem
import com.gaoyukun.booxkomga.ui.common.InkActionButton
import com.gaoyukun.booxkomga.ui.common.InkCardRow
import com.gaoyukun.booxkomga.ui.common.InkStatusText
import com.gaoyukun.booxkomga.ui.common.InkTopBar
import com.gaoyukun.booxkomga.ui.common.PageTurnConfig
import com.gaoyukun.booxkomga.ui.common.PagedVerticalList
import com.gaoyukun.booxkomga.ui.theme.InkTokens

@Composable
fun LibraryScreen(
    libraries: List<LibraryItem>,
    selectedLibraryId: String?,
    series: List<SeriesItem>,
    isLoadingLibraries: Boolean,
    isLoadingSeries: Boolean,
    error: String?,
    onSelectLibrary: (String) -> Unit,
    onOpenSeries: (SeriesItem) -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit
) {
    val locales = LocalContext.current.resources.configuration.locales
    val isChineseLocale = locales.size() > 0 && locales[0].language.startsWith("zh")
    val pagedRowHeight = if (isChineseLocale) 68.dp else InkTokens.rowHeight

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                horizontal = InkTokens.screenHorizontalPadding,
                vertical = InkTokens.screenVerticalPadding
            ),
        verticalArrangement = Arrangement.spacedBy(InkTokens.sectionSpacing)
    ) {
        InkTopBar(
            title = stringResource(R.string.library_title),
            actions = {
                InkActionButton(
                    text = stringResource(R.string.action_refresh),
                    onClick = onRefresh
                )
                InkActionButton(
                    text = stringResource(R.string.action_logout),
                    onClick = onLogout,
                    selected = true
                )
            }
        )

        if (error != null) {
            InkStatusText(
                text = error,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Text(
            text = stringResource(R.string.library_list_title),
            style = MaterialTheme.typography.titleMedium
        )

        when {
            isLoadingLibraries -> {
                InkStatusText(text = stringResource(R.string.library_loading))
            }

            libraries.isEmpty() -> {
                InkStatusText(text = stringResource(R.string.library_empty))
            }

            else -> {
                LibraryButtonGrid(
                    libraries = libraries,
                    selectedLibraryId = selectedLibraryId,
                    onSelectLibrary = onSelectLibrary
                )
            }
        }

        Text(
            text = stringResource(R.string.series_title),
            style = MaterialTheme.typography.titleMedium
        )
        InkStatusText(text = stringResource(R.string.series_hint_open_books))

        when {
            isLoadingSeries -> {
                InkStatusText(
                    text = stringResource(R.string.series_loading),
                    modifier = Modifier.weight(1f)
                )
            }

            selectedLibraryId == null -> {
                InkStatusText(
                    text = stringResource(R.string.series_select_library_hint),
                    modifier = Modifier.weight(1f)
                )
            }

            series.isEmpty() -> {
                InkStatusText(
                    text = stringResource(R.string.series_empty_in_library),
                    modifier = Modifier.weight(1f)
                )
            }

            else -> {
                PagedVerticalList(
                    items = series,
                    resetKey = buildSeriesResetKey(selectedLibraryId, series),
                    modifier = Modifier.weight(1f),
                    config = PageTurnConfig(
                        rowHeightDp = pagedRowHeight,
                        rowSpacingDp = InkTokens.rowSpacing,
                        dragThresholdDp = InkTokens.dragThreshold
                    ),
                    testTag = "library_series_paged_list"
                ) { seriesItem ->
                    SeriesItemRow(
                        item = seriesItem,
                        onClick = { onOpenSeries(seriesItem) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryButtonGrid(
    libraries: List<LibraryItem>,
    selectedLibraryId: String?,
    onSelectLibrary: (String) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = when {
            maxWidth < 340.dp -> 1
            maxWidth < 620.dp -> 2
            else -> 3
        }
        val rows = remember(libraries, columns) { libraries.chunked(columns) }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(InkTokens.rowSpacing)
        ) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(InkTokens.rowSpacing)
                ) {
                    rowItems.forEach { library ->
                        val isSelected = library.id == selectedLibraryId
                        InkActionButton(
                            text = library.name,
                            selected = isSelected,
                            onClick = { onSelectLibrary(library.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private fun buildSeriesResetKey(
    selectedLibraryId: String?,
    series: List<SeriesItem>
): String {
    val firstId = series.firstOrNull()?.id.orEmpty()
    val lastId = series.lastOrNull()?.id.orEmpty()
    return "${selectedLibraryId.orEmpty()}::${series.size}::$firstId::$lastId"
}

@Composable
private fun SeriesItemRow(
    item: SeriesItem,
    onClick: () -> Unit
) {
    InkCardRow(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = stringResource(R.string.series_books_count, item.booksCount),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
