package com.dsdexdev.pllm.core.designsystem.theme

import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color

/**
 * PLLM Color Palette
 * Deep black surfaces with carefully controlled purple accents.
 * Dark mode is the default.
 */

// Primary Purple Accents
val Purple50 = Color(0xFFF3E8FF)
val Purple100 = Color(0xFFE9D5FF)
val Purple200 = Color(0xFFD8B4FE)
val Purple300 = Color(0xFFC084FC)
val Purple400 = Color(0xFFA855F7)
val Purple500 = Color(0xFF9333EA)  // Primary brand purple
val Purple600 = Color(0xFF7E22CE)
val Purple700 = Color(0xFF6B21A8)
val Purple800 = Color(0xFF581C87)
val Purple900 = Color(0xFF4C1D95)
val Purple950 = Color(0xFF2E1065)

// Surface Colors (Dark Mode Primary)
val SurfaceBlack = Color(0xFF0A0A0A)       // Deepest black
val SurfaceCharcoal = Color(0xFF121212)    // Main surface
val SurfaceElevated = Color(0xFF1A1A1A)    // Elevated surfaces
val SurfaceOverlay = Color(0xFF1E1E1E)     // Overlays, modals
val SurfaceCard = Color(0xFF161616)        // Cards
val SurfaceCardHover = Color(0xFF1C1C1C)   // Card hover state
val SurfaceBorder = Color(0xFF2A2A2A)      // Subtle borders
val SurfaceBorderFocus = Color(0xFF3A3A3A) // Focused borders

// Surface Colors (Light Mode)
val LightSurfaceWhite = Color(0xFFFFFFFF)
val LightSurfaceGray50 = Color(0xFFFAFAFA)
val LightSurfaceGray100 = Color(0xFFF5F5F5)
val LightSurfaceGray200 = Color(0xFFE5E5E5)
val LightSurfaceGray300 = Color(0xFFD4D4D4)

// Text Colors (Dark Mode)
val TextPrimary = Color(0xFFFFFFFF)        // Primary text
val TextSecondary = Color(0xFFB3B3B3)      // Secondary text
val TextTertiary = Color(0xFF808080)       // Tertiary text
val TextDisabled = Color(0xFF525252)       // Disabled text
val TextOnPurple = Color(0xFFFFFFFF)       // Text on purple backgrounds

// Text Colors (Light Mode)
val LightTextPrimary = Color(0xFF171717)
val LightTextSecondary = Color(0xFF525252)
val LightTextTertiary = Color(0xFF737373)
val LightTextDisabled = Color(0xFFA3A3A3)

// Status Colors
val SuccessGreen = Color(0xFF22C55E)
val SuccessGreenLight = Color(0xFF4ADE80)
val SuccessGreenDark = Color(0xFF16A34A)

val WarningOrange = Color(0xFFF59E0B)
val WarningOrangeLight = Color(0xFFFBBF24)
val WarningOrangeDark = Color(0xFFD97706)

val ErrorRed = Color(0xFFEF4444)
val ErrorRedLight = Color(0xFFF87171)
val ErrorRedDark = Color(0xFFDC2626)

val InfoBlue = Color(0xFF3B82F6)
val InfoBlueLight = Color(0xFF60A5FA)
val InfoBlueDark = Color(0xFF2563EB)

// Gradient Colors
val GradientPurpleStart = Purple600
val GradientPurpleEnd = Purple800
val GradientPurpleToBlueStart = Purple600
val GradientPurpleToBlueEnd = Color(0xFF4F46E5) // Indigo
val GradientSurfaceStart = SurfaceCharcoal
val GradientSurfaceEnd = SurfaceElevated

// Semantic Colors for Charts/Visualization
val ChartColors = listOf(
    Purple500,
    Color(0xFF06B6D4), // Cyan
    Color(0xFF22C55E), // Green
    Color(0xFFF59E0B), // Amber
    Color(0xFFEF4444), // Red
    Color(0xFF8B5CF6), // Violet
    Color(0xFFEC4899), // Pink
    Color(0xFF14B8A6), // Teal
)

// Glass Effect
val GlassBackground = Color(0x801A1A1A)  // 50% opacity
val GlassBorder = Color(0x33FFFFFF)      // 20% opacity
val GlassHighlight = Color(0x1AFFFFFF)   // 10% opacity

// Shadow
val ShadowColor = Color(0xFF000000)
val ShadowElevation1 = 2.dp
val ShadowElevation2 = 4.dp
val ShadowElevation3 = 8.dp
val ShadowElevation4 = 16.dp