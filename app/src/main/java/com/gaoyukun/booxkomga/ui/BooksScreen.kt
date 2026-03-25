package com.gaoyukun.booxkomga.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gaoyukun.booxkomga.R
import com.gaoyukun.booxkomga.data.BookItem
import com.gaoyukun.booxkomga.data.SeriesItem
import com.gaoyukun.booxkomga.ui.common.InkActionButton
import com.gaoyukun.booxkomga.ui.common.InkCardRow
import com.gaoyukun.booxkomga.ui.common.InkStatusText
import com.gaoyukun.booxkomga.ui.common.InkTopBar
import com.gaoyukun.booxkomga.ui.common.PageTurnConfig
import com.gaoyukun.booxkomga.ui.common.PagedVerticalList
import com.gaoyukun.booxkomga.ui.theme.InkTokens

@Composable
fun BooksScreen(
    selectedSeries: SeriesItem?,
    books: List<BookItem>,
    isLoadingBooks: Boolean,
    error: String?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    onOpenBook: (BookItem) -> Unit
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
            title = selectedSeries?.title ?: stringResource(R.string.books_title),
            leading = {
                InkActionButton(
                    text = stringResource(R.string.action_back),
                    onClick = onBack
                )
            },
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
            InkStatusText(text = error)
        }

        when {
            isLoadingBooks -> {
                InkStatusText(
                    text = stringResource(R.string.books_loading),
                    modifier = Modifier.weight(1f)
                )
            }

            selectedSeries == null -> {
                InkStatusText(
                    text = stringResource(R.string.books_no_series_selected),
                    modifier = Modifier.weight(1f)
                )
            }

            books.isEmpty() -> {
                InkStatusText(
                    text = stringResource(R.string.books_empty_in_series),
                    modifier = Modifier.weight(1f)
                )
            }

            else -> {
                PagedVerticalList(
                    items = books,
                    resetKey = buildBooksResetKey(selectedSeries, books),
                    modifier = Modifier.weight(1f),
                    config = PageTurnConfig(
                        rowHeightDp = pagedRowHeight,
                        rowSpacingDp = InkTokens.rowSpacing,
                        dragThresholdDp = InkTokens.dragThreshold
                    ),
                    testTag = "books_paged_list"
                ) { book ->
                    BookRow(
                        item = book,
                        onClick = { onOpenBook(book) }
                    )
                }
            }
        }
    }
}

private fun buildBooksResetKey(
    selectedSeries: SeriesItem?,
    books: List<BookItem>
): String {
    val firstId = books.firstOrNull()?.id.orEmpty()
    val lastId = books.lastOrNull()?.id.orEmpty()
    return "${selectedSeries?.id.orEmpty()}::${books.size}::$firstId::$lastId"
}

@Composable
private fun BookRow(
    item: BookItem,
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
        if (!item.number.isNullOrBlank()) {
            Text(
                text = stringResource(R.string.books_number_label, item.number.orEmpty()),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
