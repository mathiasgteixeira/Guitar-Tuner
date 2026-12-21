package com.guitartuner.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val TunerColorScheme = darkColorScheme(
    primary = TunerGreen,
    onPrimary = DarkBackground,
    secondary = TunerBlue,
    background = DarkBackground,
    onBackground = TextPrimary,
    surface = DarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    error = TunerRed
)

@Composable
fun GuitarTunerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TunerColorScheme,
        typography = TunerTypography,
        content = content
    )
}
