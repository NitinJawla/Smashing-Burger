package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Frosted White & Glass Palette — High-contrast, airy daylight POS aesthetic

// Core Brand Amber Accents
val SmashingAmber = Color(0xFFFFC107)       // Vivid amber fill — pair with dark ink (#141820)
val SmashingAmberSoft = Color(0xFFFFF4CC)   // Soft sunlit amber glass tint
val SmashingAmberInk = Color(0xFF141820)    // Crisp deep ink on light & amber surfaces

// Frosted White & Glass Surfaces
val GlassBgBase = Color(0xFFF6F8FC)         // Cool pearl-white base behind glass layers
val GlassSurface = Color(0xDBFFFFFF)        // Primary frosted translucent white card (~86% white)
val GlassSurfaceStrong = Color(0xF5FFFFFF)  // High-opacity frosted glass for header/bars/nav (~96% white)
val GlassTrack = Color(0xCCEAF0F7)          // Translucent frosted track for segmented toggles & chips
val GlassBorder = Color(0xFFDCE4F0)         // Hairline cool-slate glass edge
val GlassBorderStrong = Color(0xFFEFF4FA)   // Specular white-tinted glass rim
val GlassHighlight = Color(0xFFFFFFFF)      // Pure white elevated glass pill fill

val GlassInkPrimary = Color(0xFF141820)     // Primary crisp slate-ink text (17+:1 contrast)
val GlassInkSecondary = Color(0xFF4F5969)   // Secondary readable slate text (6.5+:1 contrast)

// Subtle atmospheric pearl-white glass backdrop gradient
val GlassBackdropBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFFFFFFFF),
        Color(0xFFF2F6FC),
        Color(0xFFF8F9FC),
        Color(0xFFF0F4FA)
    )
)

// High-Contrast Semantic Status Colors
val SmashingGreen = Color(0xFF146C34)
val SmashingGreenSoft = Color(0xFFDDF7E6)

val SmashingRed = Color(0xFFB91C1C)
val SmashingRedSoft = Color(0xFFFEE2E2)

val SmashingOrange = Color(0xFFC2410C)
val SmashingOrangeSoft = Color(0xFFFFEDD5)

val SmashingBlue = Color(0xFF1E40AF)
val SmashingBlueSoft = Color(0xFFDBEAFE)

val SmashingPurple = Color(0xFF6D28D9)
val SmashingPurpleSoft = Color(0xFFEDE9FE)

val PureWhite = Color(0xFFFFFFFF)
