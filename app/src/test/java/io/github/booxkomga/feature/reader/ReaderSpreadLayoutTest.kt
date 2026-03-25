package io.github.booxkomga.feature.reader

import org.junit.Assert.assertEquals
import org.junit.Test

class ReaderSpreadLayoutTest {
    @Test
    fun buildSpreadsForDoublePages_keepsCoverAsSingleSpread() {
        val spreads = buildSpreadsForLayout(
            pages = listOf(1, 2, 3, 4, 5),
            layout = ReaderDisplayLayout.DOUBLE_PAGES
        )

        assertEquals(listOf(listOf(1), listOf(2, 3), listOf(4, 5)), spreads)
    }

    @Test
    fun buildSpreadsForDoublePagesNoCover_chunksByTwo() {
        val spreads = buildSpreadsForLayout(
            pages = listOf(1, 2, 3, 4, 5),
            layout = ReaderDisplayLayout.DOUBLE_PAGES_NO_COVER
        )

        assertEquals(listOf(listOf(1, 2), listOf(3, 4), listOf(5)), spreads)
    }

    @Test
    fun buildSpreadsForDoublePagesNoCover_withAnchor_keepsAnchorAsFirstOfCurrentSpread() {
        val spreads = buildSpreadsForLayout(
            pages = listOf(1, 2, 3, 4, 5, 6),
            layout = ReaderDisplayLayout.DOUBLE_PAGES_NO_COVER,
            anchorPageAsFirst = 2
        )

        assertEquals(listOf(listOf(1), listOf(2, 3), listOf(4, 5), listOf(6)), spreads)
    }
}
