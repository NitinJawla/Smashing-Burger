package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Frosted White & Glass Palette — High-contrast, airy daylight POS aesthetic

// Core Brand Amber Accents
val SmashingAmber = Color(0xFFFFC107)       // Vivid amber fill — pair with dark ink (#141820)
val SmashingAmberSoft = Color(0xFFFFF4CC)   // Soft sunlit amber glass tint
val SmashingAmberInk = Color(0xFF141820)    // Crisp deep ink on light & amber surfaces

// Clean White & Soft-Glass Palette — Crisp, bright daylight POS aesthetic
val GlassBgBase = Color(0xFFFAFBFD)         // Ultra-light near-white canvas behind cards
val GlassSurface = Color(0xFFFFFFFF)        // Pure solid white card interior (no grey bleed)
val GlassSurfaceStrong = Color(0xFFFFFFFF)  // Pure white surface for header/bars/nav
val GlassTrack = Color(0xFFF3F5F8)          // Bright soft-white track for segmented toggles & chips
val GlassBorder = Color(0xFFF0F2F6)         // Whisper-light off-white edge instead of grey
val GlassBorderStrong = Color(0xFFF8F9FB)   // Nearly invisible white hairline rim
val GlassHighlight = Color(0xFFFFFFFF)      // Pure white elevated pill fill

val GlassInkPrimary = Color(0xFF141820)     // Primary crisp slate-ink text (17+:1 contrast)
val GlassInkSecondary = Color(0xFF4F5969)   // Secondary readable slate text (6.5+:1 contrast)

// Clean airy near-white backdrop gradient
val GlassBackdropBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFFFFFFFF),
        Color(0xFFFAFBFD),
        Color(0xFFFFFFFF),
        Color(0xFFF7F9FC)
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
