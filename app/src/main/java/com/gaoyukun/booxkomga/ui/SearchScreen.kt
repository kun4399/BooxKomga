package com.gaoyukun.booxkomga.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gaoyukun.booxkomga.R
import com.gaoyukun.booxkomga.data.SeriesItem
import com.gaoyukun.booxkomga.ui.common.inklessClickable

@Composable
fun SearchScreen(
    query: String,
    isSearching: Boolean,
    hasSearched: Boolean,
    results: List<SeriesItem>,
    error: String?,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onOpenSeries: (SeriesItem) -> Unit,
    onRefresh: () -> Unit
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
                text = stringResource(R.string.search_tab_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = onRefresh) {
                Text(stringResource(R.string.action_refresh))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text(stringResource(R.string.search_field_label)) }
            )
            Button(
                onClick = onSearch,
                enabled = !isSearching
            ) {
                Text(
                    text = if (isSearching) {
                        stringResource(R.string.search_action_loading)
                    } else {
                        stringResource(R.string.search_action)
                    }
                )
            }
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
            when {
                isSearching -> item {
                    Text(stringResource(R.string.search_loading))
                }

                !hasSearched -> item {
                    Text(stringResource(R.string.search_hint))
                }

                results.isEmpty() -> item {
                    Text(stringResource(R.string.search_empty))
                }

                else -> {
                    items(results, key = { it.id }) { seriesItem ->
                        SearchSeriesItemRow(
                            item = seriesItem,
                            onClick = { onOpenSeries(seriesItem) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSeriesItemRow(
    item: SeriesItem,
    onClick: () -> Unit
) {
    Surface(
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
