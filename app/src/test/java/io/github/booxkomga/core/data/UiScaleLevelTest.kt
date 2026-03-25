package io.github.booxkomga.core.data

import org.junit.Assert.assertEquals
import org.junit.Test

class UiScaleLevelTest {
    @Test
    fun fromTag_returnsDefaultForUnknownValue() {
        assertEquals(UiScaleLevel.DEFAULT, UiScaleLevel.fromTag("unexpected"))
    }

    @Test
    fun fromTag_isCaseInsensitive() {
        assertEquals(UiScaleLevel.SMALL, UiScaleLevel.fromTag("small"))
        assertEquals(UiScaleLevel.LARGE, UiScaleLevel.fromTag("LaRgE"))
    }

    @Test
    fun smallScale_keepsBaseDimensionsAndText() {
        assertEquals(1.00f, UiScaleLevel.SMALL.textScale)
        assertEquals(1.00f, UiScaleLevel.SMALL.dimensionScale)
    }
}
