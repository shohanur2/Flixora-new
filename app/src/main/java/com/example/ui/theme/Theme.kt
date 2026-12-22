package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val FlixoraDarkColorScheme = darkColorScheme(
    primary = FlixoraGold,
    onPrimary = FlixoraBackground,
    primaryContainer = FlixoraGoldDark,
    onPrimaryContainer = FlixoraGoldCream,
    secondary = FlixoraGoldLight,
    onSecondary = FlixoraBackground,
    secondaryContainer = FlixoraPanelElevated,
    onSecondaryContainer = FlixoraMainText,
    tertiary = FlixoraAccent,
    onTertiary = FlixoraBackground,
    background = FlixoraBackground,
    onBackground = FlixoraMainText,
    surface = FlixoraSurface,
    onSurface = FlixoraMainText,
    surfaceVariant = FlixoraPanel,
    onSurfaceVariant = FlixoraMutedText,
    outline = Color(0xFF333333),
    outlineVariant = Color(0xFF222222),
    error = FlixoraError,
    onError = FlixoraBackground
)

val FlixoraShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FlixoraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FlixoraDarkColorScheme,
        typography = FlixoraTypography,
        shapes = FlixoraShapes,
        content = content
    )
}
