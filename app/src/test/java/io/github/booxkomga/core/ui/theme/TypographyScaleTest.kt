package io.github.booxkomga.core.ui.theme

import io.github.booxkomga.core.data.UiScaleLevel
import org.junit.Assert.assertTrue
import org.junit.Test

class TypographyScaleTest {
    @Test
    fun smallScale_bodyStylesAreAtLeast14sp() {
        val typography = scaledTypography(UiScaleLevel.SMALL)

        assertTrue(typography.bodyLarge.fontSize.value >= 14f)
        assertTrue(typography.bodyMedium.fontSize.value >= 14f)
        assertTrue(typography.bodySmall.fontSize.value >= 14f)
    }

    @Test
    fun typographyScale_isMonotonicFromSmallToLarge() {
        val small = scaledTypography(UiScaleLevel.SMALL)
        val standard = scaledTypography(UiScaleLevel.STANDARD)
        val large = scaledTypography(UiScaleLevel.LARGE)

        assertTrue(small.bodyLarge.fontSize.value < standard.bodyLarge.fontSize.value)
        assertTrue(standard.bodyLarge.fontSize.value < large.bodyLarge.fontSize.value)

        assertTrue(small.bodyMedium.fontSize.value < standard.bodyMedium.fontSize.value)
        assertTrue(standard.bodyMedium.fontSize.value < large.bodyMedium.fontSize.value)

        assertTrue(small.bodySmall.fontSize.value < standard.bodySmall.fontSize.value)
        assertTrue(standard.bodySmall.fontSize.value < large.bodySmall.fontSize.value)
    }
}
