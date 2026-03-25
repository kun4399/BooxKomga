package io.github.booxkomga.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import io.github.booxkomga.core.data.UiScaleLevel

private val EinkColorScheme = lightColorScheme(
    primary = InkBlack,
    onPrimary = InkWhite,
    background = InkWhite,
    onBackground = InkBlack,
    surface = InkWhite,
    onSurface = InkBlack,
    surfaceVariant = InkLightGray,
    onSurfaceVariant = InkDarkGray,
    outline = InkMidGray,
    error = InkBlack,
    onError = InkWhite
)

private val InkShapes = Shapes(
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(0.dp),
    large = RoundedCornerShape(0.dp)
)

@Composable
fun BooxKomgaTheme(
    uiScaleLevel: UiScaleLevel = UiScaleLevel.DEFAULT,
    content: @Composable () -> Unit
) {
    val typography = remember(uiScaleLevel) {
        scaledTypography(uiScaleLevel)
    }
    ProvideInkTokens(uiScaleLevel = uiScaleLevel) {
        MaterialTheme(
            colorScheme = EinkColorScheme,
            typography = typography,
            shapes = InkShapes,
            content = content
        )
    }
}
