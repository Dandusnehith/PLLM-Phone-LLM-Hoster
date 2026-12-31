package com.dsdexdev.pllm.core.designsystem.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp

/**
 * PLLM Typography System
 * Clean, technical typography optimized for developer interfaces.
 */

// Font Families
val FontFamilyMono = FontFamily.Monospace
val FontFamilySans = FontFamily.SansSerif
val FontFamilyDisplay = FontFamily.Serif

// Display Styles (Large headings)
val DisplayLarge = TextStyle(
    fontFamily = FontFamilyDisplay,
    fontWeight = FontWeight.Bold,
    fontSize = 57.sp,
    lineHeight = 64.sp,
    letterSpacing = -0.25.sp
)

val DisplayMedium = TextStyle(
    fontFamily = FontFamilyDisplay,
    fontWeight = FontWeight.Bold,
    fontSize = 45.sp,
    lineHeight = 52.sp
)

val DisplaySmall = TextStyle(
    fontFamily = FontFamilyDisplay,
    fontWeight = FontWeight.Bold,
    fontSize = 36.sp,
    lineHeight = 44.sp
)

// Headline Styles
val HeadlineLarge = TextStyle(
    fontFamily = FontFamilySans,
    fontWeight = FontWeight.Bold,
    fontSize = 32.sp,
    lineHeight = 40.sp
)

val HeadlineMedium = TextStyle(
    fontFamily = FontFamilySans,
    fontWeight = FontWeight.SemiBold,
    fontSize = 28.sp,
    lineHeight = 36.sp
)

val HeadlineSmall = TextStyle(
    fontFamily = FontFamilySans,
    fontWeight = FontWeight.SemiBold,
    fontSize = 24.sp,
    lineHeight = 32.sp
)

// Title Styles
val TitleLarge = TextStyle(
    fontFamily = FontFamilySans,
    fontWeight = FontWeight.Medium,
    fontSize = 22.sp,
    lineHeight = 28.sp
)

val TitleMedium = TextStyle(
    fontFamily = FontFamilySans,
    fontWeight = FontWeight.Medium,
    fontSize = 16.sp,
    lineHeight = 24.sp
)

val TitleSmall = TextStyle(
    fontFamily = FontFamilySans,
    fontWeight = FontWeight.Medium,
    fontSize = 14.sp,
    lineHeight = 20.sp
)

// Body Styles
val BodyLarge = TextStyle(
    fontFamily = FontFamilySans,
    fontWeight = FontWeight.Normal,
    fontSize = 16.sp,
    lineHeight = 24.sp
)

val BodyMedium = TextStyle(
    fontFamily = FontFamilySans,
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    lineHeight = 20.sp
)

val BodySmall = TextStyle(
    fontFamily = FontFamilySans,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 16.sp
)

// Label Styles
val LabelLarge = TextStyle(
    fontFamily = FontFamilySans,
    fontWeight = FontWeight.Medium,
    fontSize = 14.sp,
    lineHeight = 20.sp
)

val LabelMedium = TextStyle(
    fontFamily = FontFamilySans,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp
)

val LabelSmall = TextStyle(
    fontFamily = FontFamilySans,
    fontWeight = FontWeight.Medium,
    fontSize = 11.sp,
    lineHeight = 16.sp
)

// Code/Monospace Styles
val CodeLarge = TextStyle(
    fontFamily = FontFamilyMono,
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    lineHeight = 20.sp
)

val CodeMedium = TextStyle(
    fontFamily = FontFamilyMono,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 18.sp
)

val CodeSmall = TextStyle(
    fontFamily = FontFamilyMono,
    fontWeight = FontWeight.Normal,
    fontSize = 10.sp,
    lineHeight = 16.sp
)

// Specialized styles for PLLM
val MetricValue = TextStyle(
    fontFamily = FontFamilyMono,
    fontWeight = FontWeight.Bold,
    fontSize = 36.sp,
    lineHeight = 44.sp
)

val MetricLabel = TextStyle(
    fontFamily = FontFamilySans,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    color = TextSecondary
)

val StatusText = TextStyle(
    fontFamily = FontFamilySans,
    fontWeight = FontWeight.Medium,
    fontSize = 13.sp,
    lineHeight = 18.sp
)

val LogText = TextStyle(
    fontFamily = FontFamilyMono,
    fontWeight = FontWeight.Normal,
    fontSize = 11.sp,
    lineHeight = 16.sp
)

val ButtonText = TextStyle(
    fontFamily = FontFamilySans,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.1.sp
)

val CaptionText = TextStyle(
    fontFamily = FontFamilySans,
    fontWeight = FontWeight.Normal,
    fontSize = 11.sp,
    lineHeight = 16.sp,
    color = TextTertiary
)

val OverlineText = TextStyle(
    fontFamily = FontFamilySans,
    fontWeight = FontWeight.Medium,
    fontSize = 10.sp,
    lineHeight = 16.sp,
    letterSpacing = 1.5.sp,
    textTransform = TextTransform.UPPERCASE
)

// Helper for text transform
enum class TextTransform {
    NONE, UPPERCASE, LOWERCASE, CAPITALIZE
}