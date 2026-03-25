package io.github.booxkomga.feature.library.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.booxkomga.R
import io.github.booxkomga.app.LibraryContentMode
import io.github.booxkomga.core.data.LibraryBookItem
import io.github.booxkomga.core.data.LibraryItem
import io.github.booxkomga.core.data.SeriesItem
import io.github.booxkomga.core.ui.common.InkActionButton
import io.github.booxkomga.core.ui.common.InkLinearListRow
import io.github.booxkomga.core.ui.common.InkStatusText
import io.github.booxkomga.core.ui.common.PagedVerticalList
import io.github.booxkomga.core.ui.common.inklessClickable
import io.github.booxkomga.core.ui.common.rowsPerPageListConfig
import io.github.booxkomga.core.ui.theme.InkTokens

@Composable
fun LibraryScreen(
    libraries: List<LibraryItem>,
    selectedLibraryId: String?,
    contentMode: LibraryContentMode,
    series: List<SeriesItem>,
    books: List<LibraryBookItem>,
    seriesRowsPerPage: Int,
    isLoadingLibraries: Boolean,
    isLoadingContent: Boolean,
    error: String?,
    onSelectLibrary: (String) -> Unit,
    onSelectMode: (LibraryContentMode) -> Unit,
    onOpenSeries: (SeriesItem) -> Unit,
    onOpenBook: (LibraryBookItem) -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                horizontal = InkTokens.screenHorizontalPadding,
                vertical = InkTokens.screenVerticalPadding
            ),
        verticalArrangement = Arrangement.spacedBy(InkTokens.sectionSpacing)
    ) {
        LibraryHeaderRow(
            libraries = libraries,
            selectedLibraryId = selectedLibraryId,
            isLoadingLibraries = isLoadingLibraries,
            onSelectLibrary = onSelectLibrary,
            onRefresh = onRefresh,
            onLogout = onLogout
        )

        if (error != null) {
            InkStatusText(
                text = error,
                modifier = Modifier.fillMaxWidth()
            )
        }

        LibraryContentModeRow(
            currentMode = contentMode,
            enabled = libraries.isNotEmpty() && !isLoadingLibraries,
            onSelectMode = onSelectMode
        )

        when {
            isLoadingLibraries -> {
                InkStatusText(
                    text = stringResource(R.string.library_loading),
                    modifier = Modifier.weight(1f)
                )
            }

            libraries.isEmpty() -> {
                InkStatusText(
                    text = stringResource(R.string.library_empty),
                    modifier = Modifier.weight(1f)
                )
            }

            selectedLibraryId == null -> {
                InkStatusText(
                    text = stringResource(R.string.series_select_library_hint),
                    modifier = Modifier.weight(1f)
                )
            }

            isLoadingContent -> {
                InkStatusText(
                    text = stringResource(R.string.library_content_loading),
                    modifier = Modifier.weight(1f)
                )
            }

            contentMode == LibraryContentMode.ALL_SERIES || contentMode == LibraryContentMode.RECENTLY_ADDED_SERIES -> {
                if (series.isEmpty()) {
                    InkStatusText(
                        text = if (contentMode == LibraryContentMode.ALL_SERIES) {
                            stringResource(R.string.series_empty_in_library)
                        } else {
                            stringResource(R.string.recently_added_series_empty)
                        },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    PagedVerticalList(
                        items = series,
                        resetKey = buildLibraryResetKey(
                            selectedLibraryId = selectedLibraryId,
                            mode = contentMode,
                            series = series,
                            books = books
                        ),
                        modifier = Modifier.weight(1f),
                        config = rowsPerPageListConfig(
                            rowsPerPage = seriesRowsPerPage,
                            rowHeightDp = InkTokens.rowHeight,
                            dragThresholdDp = InkTokens.dragThreshold
                        ),
                        testTag = "library_content_paged_list"
                    ) { seriesItem ->
                        SeriesItemRow(
                            item = seriesItem,
                            onClick = { onOpenSeries(seriesItem) }
                        )
                    }
                }
            }

            else -> {
                if (books.isEmpty()) {
                    InkStatusText(
                        text = if (contentMode == LibraryContentMode.KEEP_READING) {
                            stringResource(R.string.keep_reading_empty)
                        } else {
                            stringResource(R.string.recently_added_books_empty)
                        },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    PagedVerticalList(
                        items = books,
                        resetKey = buildLibraryResetKey(
                            selectedLibraryId = selectedLibraryId,
                            mode = contentMode,
                            series = series,
                            books = books
                        ),
                        modifier = Modifier.weight(1f),
                        config = rowsPerPageListConfig(
                            rowsPerPage = seriesRowsPerPage,
                            rowHeightDp = InkTokens.rowHeight,
                            dragThresholdDp = InkTokens.dragThreshold
                        ),
                        testTag = "library_content_paged_list"
                    ) { bookItem ->
                        LibraryBookRow(
                            item = bookItem,
                            mode = contentMode,
                            onClick = { onOpenBook(bookItem) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryHeaderRow(
    libraries: List<LibraryItem>,
    selectedLibraryId: String?,
    isLoadingLibraries: Boolean,
    onSelectLibrary: (String) -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(InkTokens.rowSpacing)
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(InkTokens.scaled(6.dp))
        ) {
            Box(
                modifier = Modifier.sizeIn(minHeight = InkTokens.minInteractiveSize),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = stringResource(R.string.library_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            }
            if (!isLoadingLibraries && libraries.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(InkTokens.scaled(6.dp))
                ) {
                    items(
                        items = libraries,
                        key = { it.id }
                    ) { library ->
                        val isSelected = library.id == selectedLibraryId
                        InkActionButton(
                            text = library.name,
                            selected = isSelected,
                            onClick = { onSelectLibrary(library.id) }
                        )
                    }
                }
            }
        }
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
}

@Composable
private fun LibraryContentModeRow(
    currentMode: LibraryContentMode,
    enabled: Boolean,
    onSelectMode: (LibraryContentMode) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(InkTokens.scaled(6.dp))
    ) {
        LibraryContentModeButton(
            text = stringResource(R.string.library_mode_all_series),
            selected = currentMode == LibraryContentMode.ALL_SERIES,
            enabled = enabled,
            onClick = { onSelectMode(LibraryContentMode.ALL_SERIES) },
            modifier = Modifier.weight(1f),
            testTag = "library_mode_all_series_button"
        )
        LibraryContentModeButton(
            text = stringResource(R.string.library_mode_keep_reading),
            selected = currentMode == LibraryContentMode.KEEP_READING,
            enabled = enabled,
            onClick = { onSelectMode(LibraryContentMode.KEEP_READING) },
            modifier = Modifier.weight(1f),
            testTag = "library_mode_keep_reading_button"
        )
        LibraryContentModeButton(
            text = stringResource(R.string.library_mode_recently_added_series),
            selected = currentMode == LibraryContentMode.RECENTLY_ADDED_SERIES,
            enabled = enabled,
            onClick = { onSelectMode(LibraryContentMode.RECENTLY_ADDED_SERIES) },
            modifier = Modifier.weight(1f),
            testTag = "library_mode_recently_added_series_button"
        )
        LibraryContentModeButton(
            text = stringResource(R.string.library_mode_recently_added_books),
            selected = currentMode == LibraryContentMode.RECENTLY_ADDED_BOOKS,
            enabled = enabled,
            onClick = { onSelectMode(LibraryContentMode.RECENTLY_ADDED_BOOKS) },
            modifier = Modifier.weight(1f),
            testTag = "library_mode_recently_added_books_button"
        )
    }
}

@Composable
private fun LibraryContentModeButton(
    text: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val borderWidth = if (selected) InkTokens.selectedBorderWidth else InkTokens.normalBorderWidth
    val borderColor = when {
        !enabled -> MaterialTheme.colorScheme.outline
        selected -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.outline
    }
    val taggedModifier = if (testTag.isNullOrBlank()) {
        modifier
    } else {
        modifier.testTag(testTag)
    }

    Surface(
        modifier = if (enabled) taggedModifier.inklessClickable(onClick) else taggedModifier,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(borderWidth, borderColor),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = InkTokens.minInteractiveSize)
                .padding(horizontal = InkTokens.scaled(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun buildLibraryResetKey(
    selectedLibraryId: String?,
    mode: LibraryContentMode,
    series: List<SeriesItem>,
    books: List<LibraryBookItem>
): String {
    val idList = when (mode) {
        LibraryContentMode.ALL_SERIES,
        LibraryContentMode.RECENTLY_ADDED_SERIES -> series.map { it.id }

        LibraryContentMode.KEEP_READING,
        LibraryContentMode.RECENTLY_ADDED_BOOKS -> books.map { it.id }
    }
    val firstId = idList.firstOrNull().orEmpty()
    val lastId = idList.lastOrNull().orEmpty()
    return "${selectedLibraryId.orEmpty()}::${mode.name}::${idList.size}::$firstId::$lastId"
}

@Composable
private fun SeriesItemRow(
    item: SeriesItem,
    onClick: () -> Unit
) {
    InkLinearListRow(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = stringResource(R.string.series_books_count, item.booksCount),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun LibraryBookRow(
    item: LibraryBookItem,
    mode: LibraryContentMode,
    onClick: () -> Unit
) {
    InkLinearListRow(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Text(
            text = if (mode == LibraryContentMode.KEEP_READING) {
                buildKeepReadingTitle(item)
            } else {
                item.title
            },
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (mode == LibraryContentMode.KEEP_READING) {
                buildKeepReadingPercentLabel(item)
            } else {
                item.seriesTitle
            },
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun buildKeepReadingPercentLabel(item: LibraryBookItem): String {
    val percent = item.progressPercent ?: 0
    return stringResource(R.string.library_keep_reading_progress_percent_only, percent)
}

private fun buildKeepReadingTitle(item: LibraryBookItem): String {
    val seriesTitle = item.seriesTitle.trim()
    val bookTitle = item.title.trim()
    return if (seriesTitle.isBlank()) {
        bookTitle
    } else {
        "$seriesTitle/$bookTitle"
    }
}
