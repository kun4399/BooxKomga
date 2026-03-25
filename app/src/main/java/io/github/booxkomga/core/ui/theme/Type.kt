package io.github.booxkomga.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import io.github.booxkomga.core.data.UiScaleLevel

private val BaseTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    )
)

fun scaledTypography(uiScaleLevel: UiScaleLevel): Typography {
    val factor = uiScaleLevel.textScale
    return BaseTypography.copy(
        headlineSmall = BaseTypography.headlineSmall.scaleText(factor),
        titleMedium = BaseTypography.titleMedium.scaleText(factor),
        bodyLarge = BaseTypography.bodyLarge.scaleText(factor),
        bodyMedium = BaseTypography.bodyMedium.scaleText(factor),
        bodySmall = BaseTypography.bodySmall.scaleText(factor)
    )
}

private fun TextStyle.scaleText(factor: Float): TextStyle {
    return copy(
        fontSize = fontSize.scale(factor),
        lineHeight = lineHeight.scale(factor)
    )
}

private fun TextUnit.scale(factor: Float): TextUnit {
    return this * factor
}
