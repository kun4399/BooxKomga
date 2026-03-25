package io.github.booxkomga.core.ui.common

import androidx.compose.ui.unit.dp
import io.github.booxkomga.core.data.SessionStore
import io.github.booxkomga.core.ui.theme.InkTokens
import org.junit.Assert.assertEquals
import org.junit.Test

class PagedListDefaultsTest {
    @Test
    fun rowsPerPageListConfig_clampsRowsAndUsesInkDefaults() {
        val config = rowsPerPageListConfig(99)

        assertEquals(SessionStore.MAX_SERIES_ROWS_PER_PAGE, config.rowsPerPage)
        assertEquals(InkTokens.rowHeight, config.rowHeightDp)
        assertEquals(0.dp, config.rowSpacingDp)
        assertEquals(0.dp, config.listToProgressSpacingDp)
    }

    @Test
    fun searchListConfig_usesProvidedRowHeight() {
        val config = searchListConfig(68.dp)

        assertEquals(68.dp, config.rowHeightDp)
        assertEquals(InkTokens.rowSpacing, config.rowSpacingDp)
        assertEquals(InkTokens.dragThreshold, config.dragThresholdDp)
    }
}
