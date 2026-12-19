package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BoothDarkColorScheme = darkColorScheme(
    primary = BoothAccentPurple,
    onPrimary = BoothCream,
    primaryContainer = BoothAccentPurpleContainer,
    onPrimaryContainer = BoothCream,
    secondary = BoothCream,
    onSecondary = BoothBackground,
    secondaryContainer = BoothCreamContainer,
    onSecondaryContainer = BoothCream,
    tertiary = BoothAccentPurpleSoft,
    onTertiary = BoothBackground,
    background = BoothBackground,
    onBackground = BoothTextPrimary,
    surface = BoothSurface,
    onSurface = BoothTextPrimary,
    surfaceVariant = BoothSurfaceElevated,
    onSurfaceVariant = BoothTextSecondary,
    outline = BoothSurfaceStroke,
    outlineVariant = BoothSurfaceStroke,
    error = BoothError,
    onError = BoothCream,
    errorContainer = BoothErrorContainer,
    onErrorContainer = BoothError
)

val BoothShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun BoothTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BoothDarkColorScheme,
        typography = BoothTypography,
        shapes = BoothShapes,
        content = content
    )
}
