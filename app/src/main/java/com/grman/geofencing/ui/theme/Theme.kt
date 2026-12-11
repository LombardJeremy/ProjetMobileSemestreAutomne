package com.grman.geofencing.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = TealAccent,
    onPrimary = AppBackground,
    secondary = TealContainer,
    background = AppBackground,
    onBackground = Color.White,
    surface = FieldBg,
    onSurface = Color.White,
    error = RedFail
)

@Composable
fun GeoFencingTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = AppTypography,
        content = content
    )
}