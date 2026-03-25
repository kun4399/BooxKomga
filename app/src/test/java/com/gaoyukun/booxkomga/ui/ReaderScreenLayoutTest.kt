package com.gaoyukun.booxkomga.ui

import androidx.compose.ui.layout.ContentScale
import com.gaoyukun.booxkomga.reader.ReaderScaleMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderScreenLayoutTest {
    @Test
    fun useSinglePageSpreadLayout_trueWhenSpreadHasOnePage() {
        assertTrue(useSinglePageSpreadLayout(listOf(7)))
    }

    @Test
    fun useSinglePageSpreadLayout_falseWhenSpreadHasTwoPages() {
        assertFalse(useSinglePageSpreadLayout(listOf(7, 8)))
    }

    @Test
    fun contentScaleForMode_mapsExpectedScaleType() {
        assertEquals(ContentScale.Fit, contentScaleForMode(ReaderScaleMode.FIT_INSIDE))
        assertEquals(ContentScale.FillWidth, contentScaleForMode(ReaderScaleMode.FILL_WIDTH))
        assertEquals(ContentScale.FillHeight, contentScaleForMode(ReaderScaleMode.FILL_HEIGHT))
    }

    @Test
    fun calculateJoinedSpreadPlacement_placesPagesWithoutGap() {
        val placement = calculateJoinedSpreadPlacement(
            areaWidthPx = 2000f,
            areaHeightPx = 1200f,
            leftWidthPx = 1000f,
            leftHeightPx = 1500f,
            rightWidthPx = 1000f,
            rightHeightPx = 1500f
        )

        assertEquals(placement.leftX + placement.leftWidth, placement.rightX, 0.001f)
        assertTrue(placement.leftX >= 0f)
        assertTrue(placement.rightX + placement.rightWidth <= 2000f)
    }

    @Test
    fun calculateJoinedSpreadPlacement_rotatedStillKeepsPagesSeamless() {
        val placement = calculateJoinedSpreadPlacement(
            areaWidthPx = 1200f,
            areaHeightPx = 2000f,
            leftWidthPx = 1000f,
            leftHeightPx = 1500f,
            rightWidthPx = 1000f,
            rightHeightPx = 1500f,
            rotateClockwise = true
        )

        assertEquals(placement.leftX + placement.leftWidth, placement.rightX, 0.001f)
        assertTrue(placement.leftWidth > 0f)
        assertTrue(placement.rightWidth > 0f)
    }
}
