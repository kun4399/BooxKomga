package com.gaoyukun.booxkomga.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gaoyukun.booxkomga.R
import com.gaoyukun.booxkomga.data.LibraryItem
import com.gaoyukun.booxkomga.data.SeriesItem
import com.gaoyukun.booxkomga.ui.common.inklessClickable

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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.library_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = onRefresh) { Text(stringResource(R.string.action_refresh)) }
            Button(onClick = onLogout) { Text(stringResource(R.string.action_logout)) }
        }

        if (error != null) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.library_list_title),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (isLoadingLibraries) {
                item { Text(stringResource(R.string.library_loading)) }
            } else if (libraries.isEmpty()) {
                item { Text(stringResource(R.string.library_empty)) }
            } else {
                items(libraries, key = { it.id }) { library ->
                    val isSelected = library.id == selectedLibraryId
                    LibraryItemRow(
                        item = library,
                        selected = isSelected,
                        onClick = { onSelectLibrary(library.id) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.series_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = stringResource(R.string.series_hint_open_books),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (isLoadingSeries) {
                item { Text(stringResource(R.string.series_loading)) }
            } else if (selectedLibraryId == null) {
                item { Text(stringResource(R.string.series_select_library_hint)) }
            } else if (series.isEmpty()) {
                item { Text(stringResource(R.string.series_empty_in_library)) }
            } else {
                items(series, key = { it.id }) { seriesItem ->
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
private fun LibraryItemRow(
    item: LibraryItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    val border = if (selected) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .inklessClickable(onClick)
            .padding(2.dp)
    ) {
        androidx.compose.material3.Surface(
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            shape = MaterialTheme.shapes.medium,
            border = border
        ) {
            Text(
                text = item.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun SeriesItemRow(
    item: SeriesItem,
    onClick: () -> Unit
) {
    androidx.compose.material3.Surface(
        modifier = Modifier
            .fillMaxWidth()
            .inklessClickable(onClick),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = stringResource(R.string.series_books_count, item.booksCount),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
