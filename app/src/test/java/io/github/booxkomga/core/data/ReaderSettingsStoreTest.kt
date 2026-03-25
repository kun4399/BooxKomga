package io.github.booxkomga.core.data

import io.github.booxkomga.feature.reader.ReaderScaleMode
import org.junit.Assert.assertEquals
import org.junit.Test

class ReaderSettingsStoreTest {
    @Test
    fun parseScaleMode_returnsDefaultForUnknownValue() {
        assertEquals(ReaderScaleMode.FIT_INSIDE, ReaderSettingsStore.parseScaleMode("UNKNOWN"))
    }

    @Test
    fun parseScaleMode_returnsDefaultForNullValue() {
        assertEquals(ReaderScaleMode.FIT_INSIDE, ReaderSettingsStore.parseScaleMode(null))
    }

    @Test
    fun defaultSettings_autoDoublePageOnLandscapeIsDisabled() {
        assertEquals(false, ReaderSettings().autoDoublePageOnLandscape)
    }

    @Test
    fun defaultSettings_seamlessDoublePageIsDisabled() {
        assertEquals(false, ReaderSettings().seamlessDoublePage)
    }

    @Test
    fun defaultSettings_longPressRotateSpreadIsDisabled() {
        assertEquals(false, ReaderSettings().longPressRotateSpread)
    }
}
