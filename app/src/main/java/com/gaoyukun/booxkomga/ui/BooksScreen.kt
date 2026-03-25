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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gaoyukun.booxkomga.data.BookItem
import com.gaoyukun.booxkomga.data.SeriesItem
import com.gaoyukun.booxkomga.ui.common.inklessClickable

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
            OutlinedButton(onClick = onBack) { Text("Back") }
            Text(
                text = selectedSeries?.title ?: "Books",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = onRefresh) { Text("Refresh") }
            Button(onClick = onLogout) { Text("Logout") }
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
            if (isLoadingBooks) {
                item { Text("Loading books...") }
            } else if (selectedSeries == null) {
                item { Text("No series selected.") }
            } else if (books.isEmpty()) {
                item { Text("No books found in this series.") }
            } else {
                items(books, key = { it.id }) { book ->
                    BookRow(
                        item = book,
                        onClick = { onOpenBook(book) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BookRow(
    item: BookItem,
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
            if (!item.number.isNullOrBlank()) {
                Text(
                    text = "Number: ${item.number}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

