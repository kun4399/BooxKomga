package com.gaoyukun.booxkomga.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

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

@Composable
fun BooxKomgaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EinkColorScheme,
        typography = Typography,
        content = content
    )
}

