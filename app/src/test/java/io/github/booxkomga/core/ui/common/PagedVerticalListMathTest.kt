package io.github.booxkomga.core.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PagedVerticalListMathTest {
    @Test
    fun calculatePageSize_returnsAtLeastOne() {
        assertEquals(1, calculatePageSize(availableHeightPx = 0f, rowHeightPx = 56f, rowSpacingPx = 8f))
    }

    @Test
    fun calculatePageSize_usesRowAndSpacingFloorDivision() {
        assertEquals(
            3,
            calculatePageSize(
                availableHeightPx = 200f,
                rowHeightPx = 56f,
                rowSpacingPx = 8f
            )
        )
    }

    @Test
    fun calculateTotalPages_handlesExactAndRemainder() {
        assertEquals(0, calculateTotalPages(totalItems = 0, pageSize = 4))
        assertEquals(2, calculateTotalPages(totalItems = 8, pageSize = 4))
        assertEquals(3, calculateTotalPages(totalItems = 9, pageSize = 4))
    }

    @Test
    fun clampPage_clampsToValidRange() {
        assertEquals(0, clampPage(page = -2, totalPages = 3))
        assertEquals(2, clampPage(page = 5, totalPages = 3))
        assertEquals(0, clampPage(page = 2, totalPages = 0))
    }

    @Test
    fun calculateVisibleSlice_returnsExpectedSliceAndBounds() {
        assertEquals(
            VisibleSlice(start = 0, endExclusive = 4),
            calculateVisibleSlice(currentPage = 0, pageSize = 4, totalItems = 9)
        )
        assertEquals(
            VisibleSlice(start = 8, endExclusive = 9),
            calculateVisibleSlice(currentPage = 2, pageSize = 4, totalItems = 9)
        )
        assertEquals(
            VisibleSlice(start = 8, endExclusive = 9),
            calculateVisibleSlice(currentPage = 8, pageSize = 4, totalItems = 9)
        )
        assertNull(calculateVisibleSlice(currentPage = 0, pageSize = 4, totalItems = 0))
    }

    @Test
    fun calculateDynamicRowHeightPx_fillsAvailableHeightForFixedRows() {
        assertEquals(
            48.5f,
            calculateDynamicRowHeightPx(
                availableHeightPx = 200f,
                rowSpacingPx = 2f,
                rowsPerPage = 4
            ),
            0.001f
        )
    }

    @Test
    fun calculateEffectiveRowsPerPage_clampsWhenRequestedRowsWouldBreakMinHeight() {
        assertEquals(
            6,
            calculateEffectiveRowsPerPage(
                requestedRowsPerPage = 10,
                availableHeightPx = 300f,
                rowSpacingPx = 0f,
                minRowHeightPx = 48f
            )
        )
    }

    @Test
    fun calculateMaxRowsForMinRowHeight_accountsForRowSpacing() {
        assertEquals(
            6,
            calculateMaxRowsForMinRowHeight(
                availableHeightPx = 320f,
                rowSpacingPx = 4f,
                minRowHeightPx = 48f
            )
        )
    }

    @Test
    fun calculatePlaceholderCount_fillsRemainingRowsOnlyWhenEnabled() {
        assertEquals(
            8,
            calculatePlaceholderCount(
                visibleItemsCount = 2,
                pageSize = 10,
                fillRemainingRows = true
            )
        )
        assertEquals(
            0,
            calculatePlaceholderCount(
                visibleItemsCount = 2,
                pageSize = 10,
                fillRemainingRows = false
            )
        )
        assertEquals(
            0,
            calculatePlaceholderCount(
                visibleItemsCount = 0,
                pageSize = 10,
                fillRemainingRows = true
            )
        )
    }
}
