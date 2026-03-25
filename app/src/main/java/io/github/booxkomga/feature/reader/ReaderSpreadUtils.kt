package io.github.booxkomga.feature.reader

enum class ReaderLongPressZone {
    LEFT,
    CENTER,
    RIGHT
}

internal fun isNextPageZone(
    readingDirection: ReaderReadingDirection,
    zone: ReaderLongPressZone
): Boolean {
    return when (readingDirection) {
        ReaderReadingDirection.RIGHT_TO_LEFT -> zone == ReaderLongPressZone.LEFT
        ReaderReadingDirection.LEFT_TO_RIGHT -> zone == ReaderLongPressZone.RIGHT
    }
}

internal fun isPreviousPageZone(
    readingDirection: ReaderReadingDirection,
    zone: ReaderLongPressZone
): Boolean {
    return when (readingDirection) {
        ReaderReadingDirection.RIGHT_TO_LEFT -> zone == ReaderLongPressZone.RIGHT
        ReaderReadingDirection.LEFT_TO_RIGHT -> zone == ReaderLongPressZone.LEFT
    }
}

internal fun resolveProgressAnchorPage(
    progressPage: Int?,
    pageNumbers: List<Int>
): Int? {
    if (pageNumbers.isEmpty()) return null
    if (progressPage == null) return null
    if (progressPage in pageNumbers) return progressPage

    val nearestPrevious = pageNumbers
        .asSequence()
        .filter { it <= progressPage }
        .maxOrNull()
    return nearestPrevious ?: pageNumbers.first()
}

internal fun buildSpreadsForLayout(
    pages: List<Int>,
    layout: ReaderDisplayLayout,
    anchorPageAsFirst: Int? = null
): List<List<Int>> {
    if (pages.isEmpty()) return emptyList()
    return when (layout) {
        ReaderDisplayLayout.SINGLE_PAGE -> pages.map { listOf(it) }
        ReaderDisplayLayout.DOUBLE_PAGES -> {
            val first = pages.first()
            val rest = pages.drop(1).chunked(2)
            listOf(listOf(first)) + rest
        }

        ReaderDisplayLayout.DOUBLE_PAGES_NO_COVER -> buildDoublePageSpreadsNoCover(
            pages = pages,
            anchorPageAsFirst = anchorPageAsFirst
        )
    }
}

internal fun buildDoublePageSpreadsNoCover(
    pages: List<Int>,
    anchorPageAsFirst: Int? = null
): List<List<Int>> {
    if (pages.isEmpty()) return emptyList()
    if (anchorPageAsFirst == null) return pages.chunked(2)

    val anchorIndex = pages.indexOf(anchorPageAsFirst)
    if (anchorIndex < 0) return pages.chunked(2)

    val before = pages.take(anchorIndex).chunked(2)
    val fromAnchor = pages.drop(anchorIndex).chunked(2)
    return before + fromAnchor
}
