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
        assertEquals(InkTokens.defaultRowHeight, config.rowHeightDp)
        assertEquals(InkTokens.defaultMinInteractiveSize, config.minRowHeightDp)
        assertEquals(0.dp, config.rowSpacingDp)
        assertEquals(0.dp, config.listToProgressSpacingDp)
    }

    @Test
    fun searchListConfig_usesProvidedRowHeight() {
        val config = searchListConfig(68.dp)

        assertEquals(68.dp, config.rowHeightDp)
        assertEquals(InkTokens.defaultMinInteractiveSize, config.minRowHeightDp)
        assertEquals(InkTokens.defaultRowSpacing, config.rowSpacingDp)
        assertEquals(InkTokens.defaultDragThreshold, config.dragThresholdDp)
    }
}
