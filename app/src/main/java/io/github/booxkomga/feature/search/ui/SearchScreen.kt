package io.github.booxkomga.feature.search.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.booxkomga.R
import io.github.booxkomga.core.data.SeriesItem
import io.github.booxkomga.core.ui.common.InkActionButton
import io.github.booxkomga.core.ui.common.InkCardRow
import io.github.booxkomga.core.ui.common.InkStatusText
import io.github.booxkomga.core.ui.common.InkTextField
import io.github.booxkomga.core.ui.common.InkTopBar
import io.github.booxkomga.core.ui.common.PagedVerticalList
import io.github.booxkomga.core.ui.common.searchListConfig
import io.github.booxkomga.core.ui.theme.InkTokens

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
    val locales = LocalConfiguration.current.locales
    val isChineseLocale = locales.size() > 0 && locales[0].language.startsWith("zh")
    val pagedRowHeight = if (isChineseLocale) InkTokens.scaled(68.dp) else InkTokens.rowHeight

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
            title = stringResource(R.string.search_tab_title),
            actions = {
                InkActionButton(
                    text = stringResource(R.string.action_refresh),
                    onClick = onRefresh
                )
            }
        )

        Text(
            text = stringResource(R.string.search_field_label),
            style = MaterialTheme.typography.titleMedium
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(InkTokens.rowSpacing)
        ) {
            InkTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = stringResource(R.string.search_hint),
                modifier = Modifier.weight(1f)
            )
            InkActionButton(
                text = if (isSearching) {
                    stringResource(R.string.search_action_loading)
                } else {
                    stringResource(R.string.search_action)
                },
                onClick = onSearch,
                enabled = !isSearching,
                selected = true
            )
        }

        if (error != null) {
            InkStatusText(text = error)
        }

        when {
            isSearching -> {
                InkStatusText(
                    text = stringResource(R.string.search_loading),
                    modifier = Modifier.weight(1f)
                )
            }

            !hasSearched -> {
                InkStatusText(
                    text = stringResource(R.string.search_hint),
                    modifier = Modifier.weight(1f)
                )
            }

            results.isEmpty() -> {
                InkStatusText(
                    text = stringResource(R.string.search_empty),
                    modifier = Modifier.weight(1f)
                )
            }

            else -> {
                PagedVerticalList(
                    items = results,
                    resetKey = buildSearchResetKey(query, results),
                    modifier = Modifier.weight(1f),
                    config = searchListConfig(
                        rowHeightDp = pagedRowHeight,
                        rowSpacingDp = InkTokens.rowSpacing,
                        dragThresholdDp = InkTokens.dragThreshold
                    ),
                    testTag = "search_series_paged_list"
                ) { seriesItem ->
                    SearchSeriesItemRow(
                        item = seriesItem,
                        onClick = { onOpenSeries(seriesItem) }
                    )
                }
            }
        }
    }
}

private fun buildSearchResetKey(
    query: String,
    results: List<SeriesItem>
): String {
    val firstId = results.firstOrNull()?.id.orEmpty()
    val lastId = results.lastOrNull()?.id.orEmpty()
    return "${query.trim()}::${results.size}::$firstId::$lastId"
}

@Composable
private fun SearchSeriesItemRow(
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
