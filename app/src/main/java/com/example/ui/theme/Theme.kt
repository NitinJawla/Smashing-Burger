package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SmashingLightColorScheme = lightColorScheme(
    primary = SmashingCharcoal,
    onPrimary = PureWhite,
    primaryContainer = SmashingAmberSoft,
    onPrimaryContainer = SmashingAmberInk,
    secondary = SmashingAmber,
    onSecondary = SmashingAmberInk,
    secondaryContainer = SmashingSurfaceVariantLight,
    onSecondaryContainer = SmashingTextPrimaryLight,
    tertiary = SmashingGreen,
    onTertiary = PureWhite,
    tertiaryContainer = SmashingGreenSoft,
    onTertiaryContainer = SmashingGreen,
    background = SmashingBgLight,
    onBackground = SmashingTextPrimaryLight,
    surface = SmashingSurfaceLight,
    onSurface = SmashingTextPrimaryLight,
    surfaceVariant = SmashingSurfaceVariantLight,
    onSurfaceVariant = SmashingTextSecondaryLight,
    outline = SmashingBorderLight,
    outlineVariant = SmashingBorderLight,
    error = SmashingRed,
    onError = PureWhite,
    errorContainer = SmashingRedSoft,
    onErrorContainer = SmashingRed
)

private val SmashingDarkColorScheme = darkColorScheme(
    primary = SmashingAmber,
    onPrimary = SmashingAmberInk,
    primaryContainer = Color(0xFF3E3000),
    onPrimaryContainer = Color(0xFFFFECB3),
    secondary = SmashingGoldOnDark,
    onSecondary = SmashingAmberInk,
    secondaryContainer = SmashingSurfaceVariantDark,
    onSecondaryContainer = SmashingTextPrimaryDark,
    tertiary = SmashingGreenBright,
    onTertiary = SmashingAmberInk,
    tertiaryContainer = Color(0xFF143521),
    onTertiaryContainer = Color(0xFFBBF7D0),
    background = SmashingBgDark,
    onBackground = SmashingTextPrimaryDark,
    surface = SmashingSurfaceDark,
    onSurface = SmashingTextPrimaryDark,
    surfaceVariant = SmashingSurfaceVariantDark,
    onSurfaceVariant = SmashingTextSecondaryDark,
    outline = SmashingBorderDark,
    outlineVariant = SmashingBorderDark,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF4B1515),
    onErrorContainer = Color(0xFFFECACA)
)

val SmashingShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SmashingDarkColorScheme else SmashingLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = SmashingShapes,
        content = content
    )
}
