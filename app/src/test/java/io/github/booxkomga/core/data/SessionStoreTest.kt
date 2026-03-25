package io.github.booxkomga.core.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionStoreTest {
    @Test
    fun clampSeriesRowsPerPage_clampsBelowMinimum() {
        assertEquals(
            SessionStore.MIN_SERIES_ROWS_PER_PAGE,
            SessionStore.clampSeriesRowsPerPage(1)
        )
    }

    @Test
    fun clampSeriesRowsPerPage_clampsAboveMaximum() {
        assertEquals(
            SessionStore.MAX_SERIES_ROWS_PER_PAGE,
            SessionStore.clampSeriesRowsPerPage(99)
        )
    }

    @Test
    fun defaultSeriesRowsPerPage_isTen() {
        assertEquals(10, SessionStore.DEFAULT_SERIES_ROWS_PER_PAGE)
    }
}
