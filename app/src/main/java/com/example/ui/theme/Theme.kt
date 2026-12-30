package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FrostedGlassLightColorScheme = lightColorScheme(
    primary = GlassInkPrimary,
    onPrimary = PureWhite,
    primaryContainer = SmashingAmberSoft,
    onPrimaryContainer = SmashingAmberInk,
    secondary = SmashingAmber,
    onSecondary = SmashingAmberInk,
    secondaryContainer = GlassTrack,
    onSecondaryContainer = GlassInkPrimary,
    tertiary = SmashingGreen,
    onTertiary = PureWhite,
    tertiaryContainer = SmashingGreenSoft,
    onTertiaryContainer = SmashingGreen,
    background = GlassBgBase,
    onBackground = GlassInkPrimary,
    surface = GlassSurface,
    onSurface = GlassInkPrimary,
    surfaceVariant = GlassTrack,
    onSurfaceVariant = GlassInkSecondary,
    outline = GlassBorder,
    outlineVariant = GlassBorderStrong,
    error = SmashingRed,
    onError = PureWhite,
    errorContainer = SmashingRedSoft,
    onErrorContainer = SmashingRed
)

val SmashingShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FrostedGlassLightColorScheme,
        typography = Typography,
        shapes = SmashingShapes,
        content = content
    )
}
